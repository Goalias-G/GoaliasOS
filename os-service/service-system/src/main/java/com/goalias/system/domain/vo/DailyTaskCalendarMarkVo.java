package com.goalias.system.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 日历日任务角标计数（仅 day 周期）
 *
 * @author Goalias
 */
@Data
public class DailyTaskCalendarMarkVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;

    private int pending;

    private int doing;

    private int done;

    private int delayed;

    private int cancelled;
}
