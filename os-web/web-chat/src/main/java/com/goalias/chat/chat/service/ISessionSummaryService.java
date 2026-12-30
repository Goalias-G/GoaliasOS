package com.goalias.chat.chat.service;

import com.goalias.chat.domain.vo.SessionSummaryVo;

/**
 * 会话近窗外增量摘要（Redis）
 */
public interface ISessionSummaryService {

    /**
     * 读取摘要正文，无则返回 null
     */
    String getSummaryText(Long sessionId);

    /**
     * 读取摘要视图（只读展示）
     */
    SessionSummaryVo getSummary(Long sessionId);

    /**
     * 删除会话摘要缓存
     */
    void clearSummary(Long sessionId);

    /**
     * 批量删除
     */
    void clearSummaries(Iterable<Long> sessionIds);

    /**
     * 若近窗外未覆盖轮次达到阈值，则异步增量压缩
     */
    void scheduleIfNeeded(Long sessionId, Long userId);
}
