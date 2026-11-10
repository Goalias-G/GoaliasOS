package com.goalias.chat.chat.handler;

import cn.hutool.json.JSONUtil;
import com.goalias.chat.chat.factory.FunctionCallsFactory;
import com.goalias.chat.chat.support.TtlTokenContext;
import com.goalias.chat.chat.tools.ToolInvoker;
import com.goalias.chat.chat.tools.ToolMetadata;
import com.goalias.chat.chat.tools.ToolSource;
import com.goalias.common.core.exception.ServiceException;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 工具执行器
 * 负责根据 AI 的工具调用请求执行本地方法或外部 MCP 工具
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class FunctionCallExecutor {

    private final FunctionCallsFactory toolFactory;

    /**
     * 线程池，用于执行工具调用（支持超时控制）
     */
    private final ThreadPoolTaskExecutor threadPool;

    /**
     * 执行工具调用
     *
     * @param request 工具执行请求
     * @return 执行结果（JSON 字符串）
     */
    public String execute(ToolExecutionRequest request) {
        return execute(request, null);
    }

    /**
     * 执行工具调用（携带用户 token 上下文）
     *
     * @param request 工具执行请求
     * @param token   当前用户的 Sa-Token 值，用于在异步线程恢复登录上下文
     * @return 执行结果（JSON 字符串）
     */
    public String execute(ToolExecutionRequest request, String token) {
        long startTime = System.currentTimeMillis();
        String toolName = request.name();

        try {
            log.info("开始执行工具: {}, 参数: {}", toolName, request.arguments());

            ToolMetadata metadata = toolFactory.getToolMetadata(toolName);
            if (metadata == null) {
                String error = "工具未找到: " + toolName;
                log.warn(error);
                return buildErrorResult(error);
            }

            if (!metadata.isEnabled()) {
                String error = "工具已禁用: " + toolName;
                log.warn(error);
                return buildErrorResult(error);
            }

            Object result;
            if (metadata.getSource() == ToolSource.MCP || metadata.getInvoker() != null) {
                result = executeWithInvoker(metadata, request.arguments(), token);
            } else {
                Object[] args = parseArguments(request.arguments(), metadata);
                result = executeLocalWithTimeout(metadata, args, token);
            }

            long executionTime = System.currentTimeMillis() - startTime;
            log.info("工具执行成功: {}, 耗时: {}ms", toolName, executionTime);
            return buildSuccessResult(result);

        } catch (TimeoutException e) {
            long executionTime = System.currentTimeMillis() - startTime;
            String error = String.format("工具执行超时: %s, 超时时间: %dms", toolName, executionTime);
            log.error(error, e);
            return buildErrorResult(error);

        } catch (Exception e) {
            String error = String.format("工具执行失败: %s, 原因: %s", toolName, e.getMessage());
            log.error(error, e);
            return buildErrorResult(error);
        }
    }

    private Object executeWithInvoker(ToolMetadata metadata, String argumentsJson, String token) throws Exception {
        ToolInvoker invoker = metadata.getInvoker();
        if (invoker == null) {
            throw new ServiceException("MCP 工具缺少执行器: " + metadata.getName());
        }
        long timeout = metadata.getTimeout() <= 0 ? 30000L : metadata.getTimeout();

        CompletableFuture<Object> future = CompletableFuture.supplyAsync(() -> {
            boolean needClearTtl = false;
            if (token != null && !token.isEmpty()) {
                TtlTokenContext.setCurrentToken(token);
                needClearTtl = true;
            }
            try {
                return invoker.invoke(argumentsJson, token);
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage(), e);
            } finally {
                if (needClearTtl) {
                    TtlTokenContext.remove();
                }
            }
        }, threadPool);

        try {
            return future.get(timeout, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw e;
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            throw new ServiceException(cause.getMessage());
        }
    }

    private Object[] parseArguments(String argumentsJson, ToolMetadata metadata) {
        try {
            String[] parameterNames = metadata.getParameterNames() == null
                ? new String[0]
                : metadata.getParameterNames();
            if (argumentsJson == null || argumentsJson.trim().isEmpty() || "{}".equals(argumentsJson.trim())) {
                return new Object[parameterNames.length];
            }

            Map<String, Object> argsMap = JSONUtil.toBean(argumentsJson, Map.class);
            Class<?>[] parameterTypes = metadata.getParameterTypes() == null
                ? new Class<?>[0]
                : metadata.getParameterTypes();

            if (parameterTypes.length == 0) {
                return new Object[0];
            }

            Object[] args = new Object[parameterTypes.length];
            for (int i = 0; i < parameterTypes.length; i++) {
                String paramName = parameterNames[i];
                Object paramValue = argsMap.get(paramName);
                if (paramValue == null) {
                    args[i] = null;
                    continue;
                }
                args[i] = convertParameter(paramValue, parameterTypes[i]);
            }
            return args;
        } catch (Exception e) {
            String error = String.format("参数解析失败: %s, 参数: %s", metadata.getName(), argumentsJson);
            log.error(error, e);
            throw new RuntimeException(error, e);
        }
    }

    private Object convertParameter(Object value, Class<?> targetType) {
        if (targetType.isInstance(value)) {
            return value;
        }
        if (targetType == String.class) {
            return value.toString();
        }
        if (targetType == Integer.class || targetType == int.class) {
            if (value instanceof Number number) {
                return number.intValue();
            }
            return Integer.parseInt(value.toString());
        }
        if (targetType == Long.class || targetType == long.class) {
            if (value instanceof Number number) {
                return number.longValue();
            }
            return Long.parseLong(value.toString());
        }
        if (targetType == Double.class || targetType == double.class) {
            if (value instanceof Number number) {
                return number.doubleValue();
            }
            return Double.parseDouble(value.toString());
        }
        if (targetType == Float.class || targetType == float.class) {
            if (value instanceof Number number) {
                return number.floatValue();
            }
            return Float.parseFloat(value.toString());
        }
        if (targetType == Boolean.class || targetType == boolean.class) {
            if (value instanceof Boolean) {
                return value;
            }
            return Boolean.parseBoolean(value.toString());
        }
        String json = JSONUtil.toJsonStr(value);
        return JSONUtil.toBean(json, targetType);
    }

    private Object executeLocalWithTimeout(ToolMetadata metadata, Object[] args, String token) throws Exception {
        Method method = metadata.getMethod();
        Object instance = metadata.getInstance();
        long timeout = metadata.getTimeout();

        CompletableFuture<Object> future = CompletableFuture.supplyAsync(() -> {
            boolean needClearTtl = false;
            if (token != null && !token.isEmpty()) {
                TtlTokenContext.setCurrentToken(token);
                needClearTtl = true;
            }
            try {
                method.setAccessible(true);
                return method.invoke(instance, args);
            } catch (Exception e) {
                log.error("方法调用失败: {}", metadata.getName(), e);
                throw new RuntimeException("方法调用失败: " + e.getMessage(), e);
            } finally {
                if (needClearTtl) {
                    TtlTokenContext.remove();
                }
            }
        }, threadPool);

        try {
            return future.get(timeout, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw e;
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            throw new ServiceException(cause.getMessage());
        }
    }

    private String buildSuccessResult(Object result) {
        if (Objects.isNull(result)) {
            return "{\"success\": false, \"result\": \"执行失败\"}";
        }
        if (result instanceof String text) {
            return text;
        }
        Map<String, Object> resultMap = new HashMap<>();
        resultMap.put("success", true);
        resultMap.put("result", result);
        return JSONUtil.toJsonStr(resultMap);
    }

    private String buildErrorResult(String message) {
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("success", false);
        errorMap.put("error", message);
        errorMap.put("timestamp", System.currentTimeMillis());
        return JSONUtil.toJsonStr(errorMap);
    }
}
