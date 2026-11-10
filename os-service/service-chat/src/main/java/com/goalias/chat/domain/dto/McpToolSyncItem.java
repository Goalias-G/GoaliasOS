package com.goalias.chat.domain.dto;

import lombok.Data;

/**
 * MCP 工具同步条目（由运行时 listTools 转换后传入持久化层）
 *
 * @author Goalias
 */
@Data
public class McpToolSyncItem {

    /**
     * MCP 原始工具名
     */
    private String remoteToolName;

    /**
     * 暴露给模型的工具名
     */
    private String exposedName;

    /**
     * 工具描述
     */
    private String description;

    /**
     * 输入 JSON Schema 原文
     */
    private String inputSchema;
}
