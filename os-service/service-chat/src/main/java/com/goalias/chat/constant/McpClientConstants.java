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

    /**
     * 自动探测协议版本
     */
    public static final String PROTOCOL_AUTO = "auto";

    /**
     * MCP legacy 协议
     */
    public static final String PROTOCOL_2025_11_25 = "2025-11-25";

    /**
     * MCP modern 协议
     */
    public static final String PROTOCOL_2026_07_28 = "2026-07-28";

    /**
     * 默认协议：跳过探测，兼容本项目 web-mcp 与多数现网 Server
     */
    public static final String DEFAULT_PROTOCOL_VERSION = PROTOCOL_2025_11_25;

    public static final int DEFAULT_CONNECT_TIMEOUT_MS = 10_000;

    public static final int DEFAULT_REQUEST_TIMEOUT_MS = 30_000;

    /**
     * auto 模式下协议探测超时
     */
    public static final int PROTOCOL_DETECTION_TIMEOUT_MS = 3_000;
}
