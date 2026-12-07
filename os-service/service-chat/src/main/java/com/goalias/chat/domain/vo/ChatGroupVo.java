package com.goalias.chat.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 会话分组视图对象 chat_group
 *
 * @author Goalias
 */
@Data
public class ChatGroupVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    private Long id;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 分组名称
     */
    private String name;

    /**
     * 创建时间
     */
    private Date createTime;

}
