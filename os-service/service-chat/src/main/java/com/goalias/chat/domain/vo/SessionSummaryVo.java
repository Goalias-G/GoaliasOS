package com.goalias.chat.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 会话增量摘要（Redis 只读视图）
 */
@Data
public class SessionSummaryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String summaryText;

    private Long coveredUntilMsgId;

    private Integer coveredRoundCount;

    private Long version;
}
