package com.goalias.system.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 周期任务看板
 *
 * @author Goalias
 */
@Data
public class DailyTaskBoardVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String periodType;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodStart;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate periodEnd;

    private int total;

    private int pending;

    private int doing;

    private int done;

    private int cancelled;

    private int delayed;

    private List<DailyTaskVo> tasks = new ArrayList<>();
}
