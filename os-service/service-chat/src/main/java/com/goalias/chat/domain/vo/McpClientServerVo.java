package com.goalias.chat.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.goalias.common.web.annotation.Sensitive;
import com.goalias.common.web.core.SensitiveStrategy;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 外部 MCP Client Server 视图对象
 *
 * @author Goalias
 */
@Data
public class McpClientServerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private String serverName;

    private String serverCode;

    private String endpointUrl;

    private String transportType;

    /**
     * MCP 协议版本：auto / 2025-11-25 / 2026-07-28
     */
    private String protocolVersion;

    @Sensitive(strategy = SensitiveStrategy.SKY)
    private String apiKey;

    private String headersJson;

    /**
     * 状态：0-停用 1-启用
     */
    private String status;

    private Integer connectTimeoutMs;

    private Integer requestTimeoutMs;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastSyncTime;

    private String lastError;

    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
}
