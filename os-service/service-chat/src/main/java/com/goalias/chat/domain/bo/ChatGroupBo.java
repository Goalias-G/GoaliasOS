package com.goalias.chat.domain.bo;

import com.goalias.common.core.validate.AddGroup;
import com.goalias.common.core.validate.EditGroup;
import com.goalias.common.web.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 会话分组业务对象 chat_group
 *
 * @author Goalias
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ChatGroupBo extends BaseEntity {

    /**
     * 主键
     */
    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 分组名称
     */
    @NotBlank(message = "分组名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 50, message = "分组名称不能超过50个字符", groups = {AddGroup.class, EditGroup.class})
    private String name;

}
