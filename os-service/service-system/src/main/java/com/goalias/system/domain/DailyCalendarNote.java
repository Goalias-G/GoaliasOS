package com.goalias.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.goalias.common.web.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDate;

/**
 * 日历日笔记表 daily_calendar_note
 *
 * @author Goalias
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("daily_calendar_note")
public class DailyCalendarNote extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 id */
    private Long userId;

    /** 笔记日期 */
    private LocalDate noteDate;

    /** 心情表情，如 😊 */
    private String moodEmoji;

    /** 今日一言 */
    private String note;

    /** 任务列表 JSON 字符串 */
    private String tasksJson;
}
