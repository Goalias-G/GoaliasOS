package com.goalias.system.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 个人任务视图
 *
 * @author Goalias
 */
@Data
public class DailyTaskVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long userId;

    private String title;

    private String content;

    private String periodType;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodStart;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodEnd;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dueDate;

    private String status;

    private String taskType;

    private Integer sortOrder;

    private Integer remindMask;

    private Date lastRemindAt;

    private Date completeTime;

    private String remark;

    private Date createTime;

    private Date updateTime;

    /**
     * 派生：截止已过且仍为 pending/doing（尚未落库为 delayed 前的展示提示）
     */
    private Boolean overdue;
}
