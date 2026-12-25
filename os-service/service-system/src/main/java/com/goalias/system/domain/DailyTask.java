package com.goalias.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.goalias.common.web.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDate;
import java.util.Date;

/**
 * 个人多周期任务表 daily_task
 *
 * @author Goalias
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("daily_task")
public class DailyTask extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String title;

    private String content;

    /** day / week / month / year */
    private String periodType;

    private LocalDate periodStart;

    private LocalDate periodEnd;

    private LocalDate dueDate;

    /** pending / doing / done / cancelled / delayed */
    private String status;

    /** null / first_time / habit */
    private String taskType;

    private Integer sortOrder;

    private Integer remindMask;

    private Date lastRemindAt;

    private Date completeTime;

    private String remark;
}
