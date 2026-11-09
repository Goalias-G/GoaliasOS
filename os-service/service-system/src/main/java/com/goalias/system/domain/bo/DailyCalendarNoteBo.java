package com.goalias.system.domain.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.goalias.common.core.validate.EditGroup;
import com.goalias.system.domain.vo.CalendarDayTaskVo;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * 日历日笔记业务对象
 *
 * @author Goalias
 */
@Data
public class DailyCalendarNoteBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    /** 笔记日期（保存时必填） */
    @NotNull(message = "日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate noteDate;

    /** 心情表情 */
    @Size(max = 16, message = "心情表情过长")
    private String moodEmoji;

    /** 今日一言 */
    @Size(max = 200, message = "今日一言不能超过 200 字")
    private String note;

    /** 当日任务列表 */
    private List<CalendarDayTaskVo> tasks;
}
