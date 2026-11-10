package com.goalias.chat.constant;

/**
 * 外部 MCP Client 常量
 *
 * @author Goalias
 */
public final class McpClientConstants {

    private McpClientConstants() {
    }

    /**
     * 仅支持的传输类型
     */
    public static final String TRANSPORT_HTTP_STREAMABLE = "http_streamable";

    /**
     * 停用
     */
    public static final String STATUS_DISABLED = "0";

    /**
     * 启用
     */
    public static final String STATUS_ENABLED = "1";

    public static final int DEFAULT_CONNECT_TIMEOUT_MS = 10_000;

    public static final int DEFAULT_REQUEST_TIMEOUT_MS = 30_000;
}
