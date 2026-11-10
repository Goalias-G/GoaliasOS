package com.goalias.chat.domain.bo;

import com.goalias.common.core.validate.EditGroup;
import com.goalias.common.web.domain.BaseEntity;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 外部 MCP Client 工具业务对象
 *
 * @author Goalias
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class McpClientToolBo extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    private Long serverId;

    private String remoteToolName;

    private String exposedName;

    private String description;

    @Pattern(regexp = "^[01]$", message = "状态仅支持 0 或 1")
    private String status;
}
