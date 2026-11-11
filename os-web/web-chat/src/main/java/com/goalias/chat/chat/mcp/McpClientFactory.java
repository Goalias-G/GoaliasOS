package com.goalias.chat.chat.mcp;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.goalias.chat.constant.McpClientConstants;
import com.goalias.chat.domain.McpClientServer;
import com.goalias.common.core.exception.ServiceException;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.McpTransport;
import dev.langchain4j.mcp.client.transport.http.StreamableHttpMcpTransport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * 基于配置构建 Streamable HTTP MCP Client
 *
 * @author Goalias
 */
@Slf4j
@Component
public class McpClientFactory {

    /**
     * 创建并初始化 MCP Client（构造即完成 initialize）
     */
    public McpClient create(McpClientServer server) {
        if (server == null) {
            throw new ServiceException("MCP Server 配置为空");
        }
        if (!McpClientConstants.TRANSPORT_HTTP_STREAMABLE.equals(server.getTransportType())) {
            throw new ServiceException("仅支持 http_streamable 类型的 MCP Server");
        }
        if (StrUtil.isBlank(server.getEndpointUrl())) {
            throw new ServiceException("Endpoint 不能为空");
        }

        int connectTimeout = server.getConnectTimeoutMs() == null
            ? McpClientConstants.DEFAULT_CONNECT_TIMEOUT_MS
            : server.getConnectTimeoutMs();
        int requestTimeout = server.getRequestTimeoutMs() == null
            ? McpClientConstants.DEFAULT_REQUEST_TIMEOUT_MS
            : server.getRequestTimeoutMs();
        String protocolVersion = StrUtil.blankToDefault(
            server.getProtocolVersion(), McpClientConstants.DEFAULT_PROTOCOL_VERSION);

        Map<String, String> headers = buildHeaders(server);
        McpTransport transport = StreamableHttpMcpTransport.builder()
            .url(server.getEndpointUrl().trim())
            .customHeaders(headers)
            .timeout(Duration.ofMillis(connectTimeout))
            .logRequests(false)
            .logResponses(false)
            .build();

        String key = StrUtil.blankToDefault(server.getServerCode(), "mcp-" + server.getId());
        DefaultMcpClient.Builder builder = DefaultMcpClient.builder()
            .key(key)
            .clientName("GoaliasOS")
            .clientVersion("1.0.0")
            .transport(transport)
            .toolExecutionTimeout(Duration.ofMillis(requestTimeout))
            .cacheToolList(true)
            .autoHealthCheck(false);

        if (McpClientConstants.PROTOCOL_AUTO.equalsIgnoreCase(protocolVersion)) {
            // auto：短探测 + 总超时覆盖「探测 + 回退 initialize」
            int initializationTimeout = Math.max(
                connectTimeout,
                McpClientConstants.PROTOCOL_DETECTION_TIMEOUT_MS + connectTimeout);
            builder.protocolDetectionTimeout(Duration.ofMillis(McpClientConstants.PROTOCOL_DETECTION_TIMEOUT_MS))
                .initializationTimeout(Duration.ofMillis(initializationTimeout));
            log.info("[MCP Client] serverCode={} protocol=auto detectionTimeout={}ms initTimeout={}ms",
                key, McpClientConstants.PROTOCOL_DETECTION_TIMEOUT_MS, initializationTimeout);
        } else {
            // 显式协议：跳过探测，握手稳定且快
            builder.protocolVersion(protocolVersion)
                .initializationTimeout(Duration.ofMillis(connectTimeout));
            log.info("[MCP Client] serverCode={} protocol={}", key, protocolVersion);
        }

        return builder.build();
    }

    private Map<String, String> buildHeaders(McpClientServer server) {
        Map<String, String> headers = new HashMap<>();
        if (StrUtil.isNotBlank(server.getHeadersJson())) {
            try {
                JSONObject obj = JSONUtil.parseObj(server.getHeadersJson());
                for (String key : obj.keySet()) {
                    Object value = obj.get(key);
                    if (value != null) {
                        headers.put(key, String.valueOf(value));
                    }
                }
            } catch (Exception e) {
                throw new ServiceException("headersJson 解析失败: " + e.getMessage());
            }
        }
        if (StrUtil.isNotBlank(server.getApiKey()) && !headers.containsKey("Authorization")) {
            headers.put("Authorization", "Bearer " + server.getApiKey().trim());
        }
        return headers;
    }
}
