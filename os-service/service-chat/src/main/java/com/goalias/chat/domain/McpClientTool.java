package com.goalias.chat.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.goalias.common.web.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 外部 MCP Client 工具缓存 mcp_client_tool
 *
 * @author Goalias
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mcp_client_tool")
public class McpClientTool extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属 Server ID
     */
    private Long serverId;

    /**
     * MCP 原始工具名
     */
    private String remoteToolName;

    /**
     * 暴露给模型的工具名（含前缀）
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

    /**
     * 状态：0-停用 1-启用
     */
    private String status;

    /**
     * 逻辑删除标记（0-存在 1-删除）
     */
    @TableLogic
    @TableField(select = false)
    private Integer delFlag;

    private String remark;
}
