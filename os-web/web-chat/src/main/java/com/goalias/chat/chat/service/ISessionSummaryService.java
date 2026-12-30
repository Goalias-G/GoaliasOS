package com.goalias.chat.chat.service;

import com.goalias.chat.domain.vo.SessionSummaryVo;

/**
 * 会话近窗外增量摘要（Redis）
 */
public interface ISessionSummaryService {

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
     * 每满一批（10 轮）则增量压缩；由事件监听器异步调用
     */
    void scheduleIfNeeded(Long sessionId, Long userId);
}
