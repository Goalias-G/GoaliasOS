package com.goalias.system.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 当日涉及任务总览（日/周/月/年分层）
 *
 * @author Goalias
 */
@Data
public class DailyTaskOverviewVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;

    private int total;

    private int pending;

    private int doing;

    private int done;

    private int cancelled;

    private int delayed;

    /** 按 day → week → month → year 分层 */
    private List<DailyTaskBoardVo> groups = new ArrayList<>();
}
