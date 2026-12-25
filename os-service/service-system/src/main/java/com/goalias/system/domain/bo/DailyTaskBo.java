package com.goalias.system.domain.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.goalias.common.core.validate.AddGroup;
import com.goalias.common.core.validate.EditGroup;
import com.goalias.common.web.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDate;

/**
 * 个人任务业务对象
 *
 * @author Goalias
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DailyTaskBo extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    private Long userId;

    @NotBlank(message = "任务标题不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "任务标题不能超过 100 字")
    private String title;

    @Size(max = 500, message = "任务详情不能超过 500 字")
    private String content;

    @NotBlank(message = "周期类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private String periodType;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodStart;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodEnd;

    /**
     * 截止日期；新建时可空，服务端按周期窗口自动取 period_end
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dueDate;

    /**
     * 新建时周期锚点日期（可空，默认今天）；与 periodType 一起归一化窗口
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate anchorDate;

    /** 缺省 pending */
    private String status;

    /** null / first_time / habit */
    private String taskType;

    private Integer sortOrder;

    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;

    /** 查询：关键词 */
    private String keyword;

    /** 查询：截止日起 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate beginDueDate;

    /** 查询：截止日止 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDueDate;

    /** 查询：周期窗口相交起点 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate windowStart;

    /** 查询：周期窗口相交终点 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate windowEnd;
}
