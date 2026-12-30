package com.goalias.chat.chat.event;

import lombok.Getter;

/**
 * AI 回复落库后，调度会话增量摘要
 */
@Getter
public class SessionSummaryCompactEvent {

    private final Long sessionId;
    private final Long userId;

    public SessionSummaryCompactEvent(Long sessionId, Long userId) {
        this.sessionId = sessionId;
        this.userId = userId;
    }
}
