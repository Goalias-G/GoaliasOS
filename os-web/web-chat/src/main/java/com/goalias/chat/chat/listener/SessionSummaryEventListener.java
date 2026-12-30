package com.goalias.chat.chat.listener;

import com.goalias.chat.chat.event.SessionSummaryCompactEvent;
import com.goalias.chat.chat.service.ISessionSummaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 监听 AI 回复落库后的摘要压缩事件。
 * 仅在此监听器 @Async；Service.scheduleIfNeeded 同步执行压缩判断。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SessionSummaryEventListener {

    private final ISessionSummaryService sessionSummaryService;

    @Async
    @EventListener
    public void onAssistantSaved(SessionSummaryCompactEvent event) {
        if (event == null || event.getSessionId() == null) {
            return;
        }
        log.debug("SessionSummaryEventListener->调度摘要, sessionId={}, userId={}",
                event.getSessionId(), event.getUserId());
        sessionSummaryService.scheduleIfNeeded(event.getSessionId(), event.getUserId());
    }
}
