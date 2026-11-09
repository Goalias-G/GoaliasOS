package com.goalias.system.domain.vo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 日历日任务项
 *
 * @author Goalias
 */
@Data
public class CalendarDayTaskVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 前端生成的任务 id */
    @NotBlank(message = "任务 id 不能为空")
    private String id;

    /** 任务内容 */
    @NotBlank(message = "任务内容不能为空")
    @Size(max = 100, message = "任务内容不能超过 100 字")
    private String content;

    /**
     * 状态：pending 待办 / done 完成 / cancelled 取消
     */
    @NotBlank(message = "任务状态不能为空")
    private String status;
}
