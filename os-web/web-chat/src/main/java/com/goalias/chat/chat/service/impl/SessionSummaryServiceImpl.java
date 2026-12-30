package com.goalias.chat.chat.service.impl;

import com.goalias.chat.chat.factory.ChatServiceFactory;
import com.goalias.chat.chat.service.IChatService;
import com.goalias.chat.chat.service.ISessionSummaryService;
import com.goalias.chat.domain.ChatMessage;
import com.goalias.chat.domain.ChatModel;
import com.goalias.chat.domain.PromptTemplate;
import com.goalias.chat.domain.vo.SessionSummaryVo;
import com.goalias.chat.enums.PromptTemplateEnum;
import com.goalias.chat.service.IChatMessageService;
import com.goalias.chat.service.IChatModelService;
import com.goalias.chat.service.IPromptTemplateService;
import com.goalias.common.chat.entity.chat.Message;
import com.goalias.common.chat.request.ChatRequest;
import com.goalias.common.core.utils.MapstructUtils;
import com.goalias.common.core.utils.StringUtils;
import com.goalias.common.redis.constant.CacheNames;
import com.goalias.common.redis.service.RedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 会话增量摘要：每满 10 轮压缩一次；组 prompt 时原文窗口 = coveredUntil 之后的未压缩消息。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionSummaryServiceImpl implements ISessionSummaryService {

    /** 每满多少轮触发一次压缩（第 10 / 20 / 30 … 轮） */
    public static final int COMPACT_BATCH_ROUNDS = 10;

    private static final String FIELD_SUMMARY_TEXT = "summaryText";
    private static final String FIELD_COVERED_UNTIL = "coveredUntilMsgId";
    private static final String FIELD_COVERED_ROUNDS = "coveredRoundCount";
    private static final String FIELD_VERSION = "version";
    private static final long LOCK_TTL_SECONDS = 120L;

    private final RedisService redisService;
    private final IChatMessageService chatMessageService;
    private final IChatModelService chatModelService;
    private final IPromptTemplateService promptTemplateService;
    private final ChatServiceFactory chatServiceFactory;

    @Override
    public SessionSummaryVo getSummary(Long sessionId) {
        if (sessionId == null) {
            return null;
        }
        Map<String, Object> map = redisService.hmGet(summaryKey(sessionId));
        if (map == null || map.isEmpty()) {
            return null;
        }
        return MapstructUtils.convert(map, SessionSummaryVo.class);
    }

    @Override
    public void clearSummary(Long sessionId) {
        if (sessionId == null) {
            return;
        }
        redisService.del(summaryKey(sessionId));
        redisService.del(lockKey(sessionId));
    }

    @Override
    public void clearSummaries(Iterable<Long> sessionIds) {
        if (sessionIds == null) {
            return;
        }
        for (Long sessionId : sessionIds) {
            clearSummary(sessionId);
        }
    }

    @Override
    public void scheduleIfNeeded(Long sessionId, Long userId) {
        try {
            compactIfNeeded(sessionId);
        } catch (Exception e) {
            log.error("会话摘要调度失败, sessionId={}, userId={}", sessionId, userId, e);
        }
    }

    private void compactIfNeeded(Long sessionId) {
        long totalRounds = chatMessageService.countCompletedRounds(sessionId);
        SessionSummaryVo current = getSummary(sessionId);
        int coveredRounds = current != null && current.getCoveredRoundCount() != null
                ? current.getCoveredRoundCount()
                : 0;

        // 每满 10 轮压缩：covered=0 → 第 10 轮；covered=10 → 第 20 轮（增量）
        if (totalRounds < coveredRounds + COMPACT_BATCH_ROUNDS) {
            log.debug("会话摘要跳过(未满一批), sessionId={}, totalRounds={}, coveredRounds={}, batch={}",
                    sessionId, totalRounds, coveredRounds, COMPACT_BATCH_ROUNDS);
            return;
        }

        Long lockCount = redisService.incrExpire(lockKey(sessionId), LOCK_TTL_SECONDS);
        if (lockCount == null || lockCount != 1L) {
            log.info("会话摘要压缩跳过（锁占用）, sessionId={}, lockCount={}", sessionId, lockCount);
            return;
        }

        try {
            // 锁内重检
            current = getSummary(sessionId);
            coveredRounds = current != null && current.getCoveredRoundCount() != null
                    ? current.getCoveredRoundCount()
                    : 0;
            totalRounds = chatMessageService.countCompletedRounds(sessionId);
            if (totalRounds < coveredRounds + COMPACT_BATCH_ROUNDS) {
                log.debug("会话摘要跳过(锁内重检未满一批), sessionId={}, totalRounds={}, coveredRounds={}",
                        sessionId, totalRounds, coveredRounds);
                return;
            }

            Long coveredUntil = current != null ? current.getCoveredUntilMsgId() : null;
            List<ChatMessage> batch = takeNextCompactBatch(sessionId, coveredUntil);
            if (batch.isEmpty()) {
                log.warn("会话摘要跳过(下一批消息为空), sessionId={}, coveredUntil={}", sessionId, coveredUntil);
                return;
            }

            log.debug("会话摘要开始压缩, sessionId={}, totalRounds={}, coveredRounds={}, batchMsgs={}",
                    sessionId, totalRounds, coveredRounds, batch.size());

            String oldSummary = current != null ? current.getSummaryText() : "";
            String transcript = batch.stream()
                    .map(msg -> msg.getRole() + ": " + Objects.toString(msg.getContent(), ""))
                    .collect(Collectors.joining("\n"));

            String newSummary = invokeSummaryModel(
                    StringUtils.isEmpty(oldSummary) ? "（无）" : oldSummary,
                    transcript);
            if (StringUtils.isEmpty(newSummary)) {
                log.warn("会话摘要模型返回空, sessionId={}", sessionId);
                return;
            }

            Long lastBatchId = batch.get(batch.size() - 1).getId();
            long version = current != null && current.getVersion() != null ? current.getVersion() + 1 : 1L;
            int nextCoveredRounds = coveredRounds + COMPACT_BATCH_ROUNDS;

            Map<String, Object> payload = new HashMap<>(4);
            payload.put(FIELD_SUMMARY_TEXT, newSummary.trim());
            payload.put(FIELD_COVERED_UNTIL, lastBatchId);
            payload.put(FIELD_COVERED_ROUNDS, nextCoveredRounds);
            payload.put(FIELD_VERSION, version);
            redisService.hmSet(summaryKey(sessionId), payload);

            log.info("会话摘要已更新, sessionId={}, coveredRounds={}, untilMsgId={}, batchMsgs={}",
                    sessionId, nextCoveredRounds, lastBatchId, batch.size());
        } finally {
            redisService.del(lockKey(sessionId));
        }
    }

    /**
     * 从 coveredUntil 之后按时间正序取下一批待压缩消息（恰好 COMPACT_BATCH_ROUNDS 个 assistant）。
     */
    private List<ChatMessage> takeNextCompactBatch(Long sessionId, Long coveredUntil) {
        List<ChatMessage> after = chatMessageService.listAfterMsgId(sessionId, coveredUntil);
        if (after.isEmpty()) {
            return List.of();
        }
        List<ChatMessage> batch = new ArrayList<>();
        int assistants = 0;
        for (ChatMessage message : after) {
            batch.add(message);
            if ("assistant".equalsIgnoreCase(message.getRole())) {
                assistants++;
                if (assistants >= COMPACT_BATCH_ROUNDS) {
                    break;
                }
            }
        }
        if (assistants < COMPACT_BATCH_ROUNDS) {
            log.warn("会话摘要下一批不足 {} 轮 assistant, sessionId={}, got={}",
                    COMPACT_BATCH_ROUNDS, sessionId, assistants);
            return List.of();
        }
        return batch;
    }

    private String invokeSummaryModel(String oldSummary, String transcript) {
        PromptTemplate template = promptTemplateService.queryByCategory(
                PromptTemplateEnum.SESSION_SUMMARY.getDesc());
        String templateContent = template != null && StringUtils.isNotEmpty(template.getTemplateContent())
                ? template.getTemplateContent()
                : "旧摘要：\n%s\n\n新增对话：\n%s\n\n请输出更新后的会话摘要：";

        ChatModel model = chatModelService.selectModelByCategoryWithHighestPriority("chat");
        if (model == null) {
            throw new IllegalStateException("未找到 chat 分类模型，无法生成会话摘要");
        }

        ChatRequest request = new ChatRequest();
        request.setIsJsonResponse(false);
        request.setAutoSelectModel(false);
        request.setModel(model.getModelName());
        Message userMessage = Message.builder()
                .role(Message.Role.USER)
                .content(templateContent.formatted(oldSummary, transcript))
                .build();
        request.setMessages(List.of(userMessage));

        IChatService chatService = chatServiceFactory.getOriginalService(model.getProviderName());
        return chatService.simpleChat(request);
    }

    private static String summaryKey(Long sessionId) {
        return CacheNames.CHAT_SESSION_SUMMARY + sessionId;
    }

    private static String lockKey(Long sessionId) {
        return CacheNames.CHAT_SESSION_SUMMARY_LOCK + sessionId;
    }
}
