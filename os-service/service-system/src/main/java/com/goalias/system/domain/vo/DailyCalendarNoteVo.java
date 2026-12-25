package com.goalias.system.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 日历日笔记视图
 *
 * @author Goalias
 */
@Data
public class DailyCalendarNoteVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long userId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate noteDate;

    /** 心情表情 */
    private String moodEmoji;

    /** 今日一言 */
    private String note;

    private Date createTime;

    private Date updateTime;
}
