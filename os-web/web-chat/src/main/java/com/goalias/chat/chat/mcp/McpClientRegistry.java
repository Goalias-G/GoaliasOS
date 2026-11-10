package com.goalias.chat.chat.mcp;

import cn.hutool.core.util.StrUtil;
import com.goalias.chat.chat.factory.FunctionCallsFactory;
import com.goalias.chat.chat.tools.ToolMetadata;
import com.goalias.chat.chat.tools.ToolSource;
import com.goalias.chat.constant.McpClientConstants;
import com.goalias.chat.domain.McpClientServer;
import com.goalias.chat.domain.McpClientTool;
import com.goalias.chat.domain.dto.McpToolSyncItem;
import com.goalias.chat.domain.vo.McpClientToolVo;
import com.goalias.chat.service.IMcpClientServerService;
import com.goalias.chat.service.IMcpClientToolService;
import com.goalias.common.core.exception.ServiceException;
import cn.hutool.json.JSONUtil;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.service.tool.ToolExecutionResult;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 外部 MCP Client 注册中心：管理连接生命周期，并将启用工具注入 Function Calling
 *
 * @author Goalias
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class McpClientRegistry {

    private final McpClientFactory mcpClientFactory;
    private final FunctionCallsFactory functionCallsFactory;
    private final IMcpClientServerService mcpClientServerService;
    private final IMcpClientToolService mcpClientToolService;

    /**
     * serverId -> 存活 Client
     */
    private final Map<Long, McpClient> clients = new ConcurrentHashMap<>();

    /**
     * serverId -> remoteToolName -> 原始 ToolSpecification
     */
    private final Map<Long, Map<String, ToolSpecification>> remoteToolCache = new ConcurrentHashMap<>();

    /**
     * 启动后加载启用中的 Server（在本地工具扫描之后）
     */
    @Order(200)
    @EventListener(ApplicationReadyEvent.class)
    public void loadEnabledServers() {
        List<McpClientServer> servers = mcpClientServerService.listEnabledServers();
        if (servers == null || servers.isEmpty()) {
            log.info("[MCP Client] 启动加载：无启用中的外部 MCP Server");
            return;
        }
        int success = 0;
        int failed = 0;
        for (McpClientServer server : servers) {
            try {
                connectAndSync(server.getId(), true);
                success++;
            } catch (Exception e) {
                failed++;
                log.error("[MCP Client] 启动加载失败 serverId={} code={}", server.getId(), server.getServerCode(), e);
                mcpClientServerService.markError(server.getId(), e.getMessage());
            }
        }
        log.info("[MCP Client] 启动加载完成，共 {} 条，成功 {}，失败 {}", servers.size(), success, failed);
    }

    /**
     * 启用 Server：连接并按 DB 启停状态注册工具
     */
    public synchronized void enableServer(Long serverId) {
        connectAndSync(serverId, true);
    }

    /**
     * 停用 Server：断开并卸载工具
     */
    public synchronized void disableServer(Long serverId) {
        disconnect(serverId);
        functionCallsFactory.unregisterByServer(serverId);
    }

    /**
     * 删除 Server：断开并清理运行时
     */
    public synchronized void removeServer(Long serverId) {
        disableServer(serverId);
    }

    /**
     * 同步远端工具到 DB，并刷新运行时注册
     *
     * @return 同步到的工具数量
     */
    public synchronized int syncTools(Long serverId) {
        return connectAndSync(serverId, true);
    }

    /**
     * 连通性探测（不落库），返回远端工具预览
     */
    public List<McpClientToolVo> testConnection(Long serverId) {
        McpClientServer server = requireServer(serverId);
        McpClient tempClient = null;
        try {
            tempClient = mcpClientFactory.create(server);
            List<ToolSpecification> tools = tempClient.listTools();
            List<McpClientToolVo> preview = new ArrayList<>();
            if (tools != null) {
                for (ToolSpecification tool : tools) {
                    McpClientToolVo vo = new McpClientToolVo();
                    vo.setServerId(serverId);
                    vo.setRemoteToolName(tool.name());
                    vo.setExposedName(buildExposedName(server.getServerCode(), tool.name()));
                    vo.setDescription(tool.description());
                    vo.setInputSchema(safeToJson(tool));
                    vo.setStatus(McpClientConstants.STATUS_ENABLED);
                    preview.add(vo);
                }
            }
            return preview;
        } catch (Exception e) {
            throw new ServiceException("MCP 连通性探测失败: " + e.getMessage());
        } finally {
            closeQuietly(tempClient);
        }
    }

    /**
     * 按工具启停刷新运行时挂载
     */
    public synchronized void refreshToolRuntime(Long toolId) {
        McpClientTool tool = mcpClientToolService.getById(toolId);
        if (tool == null) {
            throw new ServiceException("MCP 工具不存在");
        }
        McpClientServer server = requireServer(tool.getServerId());
        if (!McpClientConstants.STATUS_ENABLED.equals(server.getStatus())) {
            functionCallsFactory.unregisterTool(tool.getExposedName());
            return;
        }
        if (McpClientConstants.STATUS_ENABLED.equals(tool.getStatus())) {
            ensureClient(server);
            ToolSpecification remoteSpec = resolveRemoteSpec(server.getId(), tool.getRemoteToolName(), tool);
            registerEnabledTool(server, tool, remoteSpec);
        } else {
            functionCallsFactory.unregisterTool(tool.getExposedName());
        }
    }

    /**
     * 执行 MCP 工具（使用远端原始工具名）
     */
    public String executeTool(Long serverId, String remoteToolName, String argumentsJson) {
        McpClient client = clients.get(serverId);
        if (client == null) {
            McpClientServer server = requireServer(serverId);
            if (!McpClientConstants.STATUS_ENABLED.equals(server.getStatus())) {
                throw new ServiceException("MCP Server 未启用");
            }
            client = ensureClient(server);
        }
        ToolExecutionRequest request = ToolExecutionRequest.builder()
            .name(remoteToolName)
            .arguments(StrUtil.blankToDefault(argumentsJson, "{}"))
            .build();
        ToolExecutionResult result = client.executeTool(request);
        if (result == null) {
            return "{\"success\":false,\"error\":\"MCP 工具无返回\"}";
        }
        if (result.isError()) {
            return JSONUtil.toJsonStr(Map.of(
                "success", false,
                "error", StrUtil.blankToDefault(result.resultText(), "MCP tool error")
            ));
        }
        String text = result.resultText();
        return text == null ? "{\"success\":true,\"result\":null}" : text;
    }

    @PreDestroy
    public void destroy() {
        for (Long serverId : new ArrayList<>(clients.keySet())) {
            disconnect(serverId);
        }
    }

    private int connectAndSync(Long serverId, boolean persist) {
        McpClientServer server = requireServer(serverId);
        McpClient client = ensureClient(server);
        List<ToolSpecification> remoteTools;
        try {
            remoteTools = client.listTools();
        } catch (Exception e) {
            mcpClientServerService.markError(serverId, e.getMessage());
            throw new ServiceException("列出 MCP 工具失败: " + e.getMessage());
        }

        Map<String, ToolSpecification> remoteMap = new ConcurrentHashMap<>();
        List<McpToolSyncItem> syncItems = new ArrayList<>();
        if (remoteTools != null) {
            for (ToolSpecification tool : remoteTools) {
                if (tool == null || StrUtil.isBlank(tool.name())) {
                    continue;
                }
                remoteMap.put(tool.name(), tool);
                McpToolSyncItem item = new McpToolSyncItem();
                item.setRemoteToolName(tool.name());
                item.setExposedName(buildExposedName(server.getServerCode(), tool.name()));
                item.setDescription(tool.description());
                item.setInputSchema(safeToJson(tool));
                syncItems.add(item);
            }
        }
        remoteToolCache.put(serverId, remoteMap);

        if (persist) {
            mcpClientServerService.upsertToolsFromSync(serverId, syncItems);
        }

        functionCallsFactory.unregisterByServer(serverId);
        List<McpClientTool> enabledTools = mcpClientToolService.listEnabledByServerId(serverId);
        for (McpClientTool tool : enabledTools) {
            ToolSpecification remoteSpec = remoteMap.get(tool.getRemoteToolName());
            if (remoteSpec == null) {
                remoteSpec = resolveRemoteSpec(serverId, tool.getRemoteToolName(), tool);
            }
            registerEnabledTool(server, tool, remoteSpec);
        }
        return syncItems.size();
    }

    private McpClient ensureClient(McpClientServer server) {
        McpClient existing = clients.get(server.getId());
        if (existing != null) {
            return existing;
        }
        try {
            McpClient created = mcpClientFactory.create(server);
            clients.put(server.getId(), created);
            return created;
        } catch (Exception e) {
            mcpClientServerService.markError(server.getId(), e.getMessage());
            throw new ServiceException("连接 MCP Server 失败: " + e.getMessage());
        }
    }

    private void disconnect(Long serverId) {
        McpClient client = clients.remove(serverId);
        remoteToolCache.remove(serverId);
        closeQuietly(client);
    }

    private void registerEnabledTool(McpClientServer server, McpClientTool tool, ToolSpecification remoteSpec) {
        ToolSpecification exposedSpec = buildExposedSpecification(tool, remoteSpec);
        long timeout = server.getRequestTimeoutMs() == null
            ? McpClientConstants.DEFAULT_REQUEST_TIMEOUT_MS
            : server.getRequestTimeoutMs();

        ToolMetadata metadata = ToolMetadata.builder()
            .name(tool.getExposedName())
            .description(tool.getDescription())
            .source(ToolSource.MCP)
            .serverId(server.getId())
            .remoteToolName(tool.getRemoteToolName())
            .enabled(true)
            .timeout(timeout)
            .invoker((argumentsJson, token) -> executeTool(server.getId(), tool.getRemoteToolName(), argumentsJson))
            .build();
        functionCallsFactory.registerMcpTool(exposedSpec, metadata);
    }

    private ToolSpecification buildExposedSpecification(McpClientTool tool, ToolSpecification remoteSpec) {
        if (remoteSpec != null) {
            return remoteSpec.toBuilder()
                .name(tool.getExposedName())
                .description(StrUtil.blankToDefault(tool.getDescription(), remoteSpec.description()))
                .build();
        }
        if (StrUtil.isNotBlank(tool.getInputSchema())) {
            try {
                ToolSpecification fromJson = ToolSpecification.fromJson(tool.getInputSchema());
                return fromJson.toBuilder()
                    .name(tool.getExposedName())
                    .description(StrUtil.blankToDefault(tool.getDescription(), fromJson.description()))
                    .build();
            } catch (Exception e) {
                log.warn("解析缓存 ToolSpecification 失败 exposed={}", tool.getExposedName(), e);
            }
        }
        return ToolSpecification.builder()
            .name(tool.getExposedName())
            .description(StrUtil.blankToDefault(tool.getDescription(), tool.getRemoteToolName()))
            .build();
    }

    private ToolSpecification resolveRemoteSpec(Long serverId, String remoteToolName, McpClientTool tool) {
        Map<String, ToolSpecification> cache = remoteToolCache.get(serverId);
        if (cache != null && cache.containsKey(remoteToolName)) {
            return cache.get(remoteToolName);
        }
        if (StrUtil.isNotBlank(tool.getInputSchema())) {
            try {
                return ToolSpecification.fromJson(tool.getInputSchema());
            } catch (Exception ignore) {
                // fall through
            }
        }
        return null;
    }

    private McpClientServer requireServer(Long serverId) {
        McpClientServer server = mcpClientServerService.getById(serverId);
        if (server == null) {
            throw new ServiceException("MCP Server 不存在");
        }
        return server;
    }

    private static String buildExposedName(String serverCode, String remoteToolName) {
        return serverCode + "_" + remoteToolName;
    }

    private static String safeToJson(ToolSpecification tool) {
        try {
            return tool.toJson();
        } catch (Exception e) {
            return null;
        }
    }

    private static void closeQuietly(McpClient client) {
        if (client == null) {
            return;
        }
        try {
            client.close();
        } catch (Exception e) {
            log.warn("关闭 MCP Client 失败: {}", e.getMessage());
        }
    }
}
