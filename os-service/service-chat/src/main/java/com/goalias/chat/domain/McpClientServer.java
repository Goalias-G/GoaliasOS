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
import java.util.Date;

/**
 * 外部 MCP Client Server 配置 mcp_client_server
 *
 * @author Goalias
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("mcp_client_server")
public class McpClientServer extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * Server 展示名
     */
    private String serverName;

    /**
     * 唯一短码（工具名前缀）
     */
    private String serverCode;

    /**
     * Streamable HTTP POST 地址
     */
    private String endpointUrl;

    /**
     * 传输类型（仅支持 http_streamable）
     */
    private String transportType;

    /**
     * MCP 协议版本：auto / 2025-11-25 / 2026-07-28
     */
    private String protocolVersion;

    /**
     * 可选密钥（Authorization Bearer）
     */
    private String apiKey;

    /**
     * 可选自定义 Header（JSON 对象）
     */
    private String headersJson;

    /**
     * 状态：0-停用 1-启用
     */
    private String status;

    /**
     * 连接超时（毫秒）
     */
    private Integer connectTimeoutMs;

    /**
     * 请求超时（毫秒）
     */
    private Integer requestTimeoutMs;

    /**
     * 最近工具同步时间
     */
    private Date lastSyncTime;

    /**
     * 最近错误信息
     */
    private String lastError;

    /**
     * 逻辑删除标记（0-存在 1-删除）
     */
    @TableLogic
    @TableField(select = false)
    private Integer delFlag;

    private String remark;
}
