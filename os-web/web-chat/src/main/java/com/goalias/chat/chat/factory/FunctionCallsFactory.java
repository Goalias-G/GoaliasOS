package com.goalias.chat.chat.factory;

import com.goalias.chat.chat.tools.OsTool;
import com.goalias.chat.chat.tools.OsToolParam;
import com.goalias.chat.chat.tools.OsToolProvider;
import com.goalias.chat.chat.tools.ToolMetadata;
import com.goalias.chat.chat.tools.ToolSource;
import com.goalias.common.core.utils.SpringUtils;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.json.JsonArraySchema;
import dev.langchain4j.model.chat.request.json.JsonBooleanSchema;
import dev.langchain4j.model.chat.request.json.JsonNumberSchema;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.model.chat.request.json.JsonSchemaElement;
import dev.langchain4j.model.chat.request.json.JsonStringSchema;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 工具声明工厂
 * 负责扫描、注册和管理所有 AI 可调用的工具（本地 @OsTool + 外部 MCP）
 */
@Component
@Slf4j
public class FunctionCallsFactory {

    /**
     * 工具注册表：工具名称 -> 工具元数据
     */
    private final Map<String, ToolMetadata> toolRegistry = new ConcurrentHashMap<>();

    /**
     * 工具规范缓存：工具名称 -> ToolSpecification
     */
    private final Map<String, ToolSpecification> toolSpecificationMap = new ConcurrentHashMap<>();

    /**
     * 扫描并构建本地工具规范（MCP 工具由 McpClientRegistry 后续注册）
     */
    @Order(100)
    @EventListener(ApplicationReadyEvent.class)
    public void scanAndBuildTools() {
        clearLocalTools();

        Map<String, OsToolProvider> toolProviders = SpringUtils.getBeansOfType(OsToolProvider.class);
        for (OsToolProvider provider : toolProviders.values()) {
            try {
                Class<?> clazz = provider.getClass();
                for (Method method : clazz.getDeclaredMethods()) {
                    if (method.isAnnotationPresent(OsTool.class) && method.getAnnotation(OsTool.class).enable()) {
                        try {
                            ToolSpecification spec = buildToolSpec(method, provider);
                            log.debug("注册本地工具: {}", spec.name());
                        } catch (Exception e) {
                            log.error("构建工具规范失败: {}.{}", clazz.getName(), method.getName(), e);
                        }
                    }
                }
            } catch (Exception e) {
                log.error("扫描工具提供者 {} 的工具时发生错误", provider.getClass().getName(), e);
            }
        }

        log.info("本地工具扫描完成，providers={}, localToolCount={}", toolProviders.keySet(), countBySource(ToolSource.LOCAL));
    }

    /**
     * 构建单个本地工具的规范并注册
     */
    public ToolSpecification buildToolSpec(Method method, Object instance) {
        OsTool osTool = method.getAnnotation(OsTool.class);
        String toolName = osTool.name().isEmpty() ? method.getName() : osTool.name();

        ToolSpecification.Builder specBuilder = ToolSpecification.builder()
            .name(toolName)
            .description(osTool.description());

        // 构建参数 Schema
        JsonObjectSchema.Builder paramsBuilder = JsonObjectSchema.builder();
        List<String> requiredParams = new ArrayList<>();
        Parameter[] parameters = method.getParameters();
        String[] parameterNames = new String[parameters.length];

        for (int i = 0; i < parameters.length; i++) {
            Parameter param = parameters[i];
            OsToolParam toolParam = param.getAnnotation(OsToolParam.class);
            if (toolParam != null) {
                String paramName = toolParam.name();
                parameterNames[i] = paramName;

                // 解析参数类型（支持复杂类型）
                JsonSchemaElement schema = parseParameterType(param.getType(), toolParam.description());
                paramsBuilder.addProperty(paramName, schema);
                if (toolParam.required()) {
                    requiredParams.add(paramName);
                }
            }
        }

        ToolSpecification specification = specBuilder
            .parameters(paramsBuilder.required(requiredParams).build())
            .build();

        ToolMetadata metadata = ToolMetadata.builder()
            .name(toolName)
            .description(osTool.description())
            .method(method)
            .instance(instance)
            .parameterTypes(method.getParameterTypes())
            .parameterNames(parameterNames)
            .source(ToolSource.LOCAL)
            .enabled(true)
            .build();

        registerInternal(specification, metadata);
        return specification;
    }

    /**
     * 注册 / 覆盖 MCP 工具
     */
    public synchronized void registerMcpTool(ToolSpecification specification, ToolMetadata metadata) {
        if (specification == null || metadata == null || metadata.getName() == null) {
            return;
        }
        metadata.setSource(ToolSource.MCP);
        registerInternal(specification, metadata);
        log.debug("注册 MCP 工具: {}", metadata.getName());
    }

    /**
     * 按暴露名移除工具
     */
    public synchronized void unregisterTool(String toolName) {
        if (toolName == null) {
            return;
        }
        toolRegistry.remove(toolName);
        toolSpecificationMap.remove(toolName);
    }

    /**
     * 移除某个 MCP Server 下的全部工具
     */
    public synchronized void unregisterByServer(Long serverId) {
        if (serverId == null) {
            return;
        }
        List<String> toRemove = toolRegistry.values().stream()
            .filter(meta -> meta.getSource() == ToolSource.MCP && serverId.equals(meta.getServerId()))
            .map(ToolMetadata::getName)
            .toList();
        for (String name : toRemove) {
            toolRegistry.remove(name);
            toolSpecificationMap.remove(name);
        }
        if (!toRemove.isEmpty()) {
            log.info("已卸载 MCP Server({}) 工具 {} 个", serverId, toRemove.size());
        }
    }

    /**
     * 启用 / 禁用已注册工具（影响 getToolSpecifications）
     */
    public synchronized void setToolEnabled(String toolName, boolean enabled) {
        ToolMetadata metadata = toolRegistry.get(toolName);
        if (metadata != null) {
            metadata.setEnabled(enabled);
        }
    }

    /**
     * 返回当前启用中的工具规范（供模型挂载）
     */
    public List<ToolSpecification> getToolSpecifications() {
        List<ToolSpecification> result = new ArrayList<>();
        for (Map.Entry<String, ToolMetadata> entry : toolRegistry.entrySet()) {
            ToolMetadata metadata = entry.getValue();
            if (metadata != null && metadata.isEnabled()) {
                ToolSpecification spec = toolSpecificationMap.get(entry.getKey());
                if (spec != null) {
                    result.add(spec);
                }
            }
        }
        return result;
    }

    public ToolMetadata getToolMetadata(String toolName) {
        return toolRegistry.get(toolName);
    }

    public List<String> getAllToolNames() {
        return new ArrayList<>(toolRegistry.keySet());
    }

    public boolean isToolRegistered(String toolName) {
        return toolRegistry.containsKey(toolName);
    }

    public int getToolCount() {
        return toolRegistry.size();
    }

    private void registerInternal(ToolSpecification specification, ToolMetadata metadata) {
        toolRegistry.put(metadata.getName(), metadata);
        toolSpecificationMap.put(metadata.getName(), specification);
    }

    private void clearLocalTools() {
        List<String> localNames = toolRegistry.values().stream()
            .filter(meta -> meta.getSource() == ToolSource.LOCAL)
            .map(ToolMetadata::getName)
            .toList();
        for (String name : localNames) {
            toolRegistry.remove(name);
            toolSpecificationMap.remove(name);
        }
    }

    private long countBySource(ToolSource source) {
        return toolRegistry.values().stream().filter(meta -> meta.getSource() == source).count();
    }

    private JsonSchemaElement parseParameterType(Class<?> type, String description) {
        if (type == String.class) {
            return JsonStringSchema.builder().description(description).build();
        }
        if (type == Integer.class || type == int.class
            || type == Long.class || type == long.class
            || type == Double.class || type == double.class
            || type == Float.class || type == float.class) {
            return JsonNumberSchema.builder().description(description).build();
        }
        if (type == Boolean.class || type == boolean.class) {
            return JsonBooleanSchema.builder().description(description).build();
        }
        if (type.isArray()) {
            Class<?> componentType = type.getComponentType();
            JsonSchemaElement itemSchema = parseParameterType(componentType, "数组元素");
            return JsonArraySchema.builder()
                .description(description)
                .items(itemSchema)
                .build();
        }
        if (List.class.isAssignableFrom(type)) {
            return JsonArraySchema.builder()
                .description(description)
                .items(JsonStringSchema.builder().build())
                .build();
        }
        if (!type.isPrimitive() && !type.getName().startsWith("java.")) {
            return parsePojoType(type, description);
        }
        return JsonStringSchema.builder().description(description).build();
    }

    private JsonObjectSchema parsePojoType(Class<?> pojoType, String description) {
        JsonObjectSchema.Builder builder = JsonObjectSchema.builder()
            .description(description);
        Field[] fields = pojoType.getDeclaredFields();
        for (Field field : fields) {
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                continue;
            }
            builder.addProperty(field.getName(), parseParameterType(field.getType(), field.getName()));
        }
        return builder.build();
    }
}
