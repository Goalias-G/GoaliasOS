package com.goalias.chat.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 外部 MCP Client 工具视图对象
 *
 * @author Goalias
 */
@Data
public class McpClientToolVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long serverId;

    private String remoteToolName;

    private String exposedName;

    private String description;

    private String inputSchema;

    /**
     * 状态：0-停用 1-启用
     */
    private String status;

    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
}
