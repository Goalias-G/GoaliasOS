package com.goalias.chat.domain.bo;

import com.goalias.common.core.validate.AddGroup;
import com.goalias.common.core.validate.EditGroup;
import com.goalias.common.web.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 外部 MCP Client Server 业务对象
 *
 * @author Goalias
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class McpClientServerBo extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    @NotBlank(message = "Server 名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 64, message = "Server 名称长度不能超过64")
    private String serverName;

    @NotBlank(message = "Server 短码不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 32, message = "Server 短码长度不能超过32")
    @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_]*$", message = "Server 短码需以字母开头，仅含字母数字下划线",
        groups = {AddGroup.class, EditGroup.class})
    private String serverCode;

    @NotBlank(message = "Endpoint 不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 512, message = "Endpoint 长度不能超过512")
    private String endpointUrl;

    /**
     * 传输类型，默认 http_streamable
     */
    private String transportType;

    /**
     * MCP 协议版本：auto / 2025-11-25 / 2026-07-28，默认 2025-11-25
     */
    @Pattern(regexp = "^(auto|2025-11-25|2026-07-28)$",
        message = "protocolVersion 仅支持 auto、2025-11-25、2026-07-28")
    private String protocolVersion;

    @Size(max = 512, message = "apiKey 长度不能超过512")
    private String apiKey;

    @Size(max = 2000, message = "headersJson 长度不能超过2000")
    private String headersJson;

    @Pattern(regexp = "^[01]$", message = "状态仅支持 0 或 1")
    private String status;

    private Integer connectTimeoutMs;

    private Integer requestTimeoutMs;

    @Size(max = 500, message = "备注长度不能超过500")
    private String remark;
}
