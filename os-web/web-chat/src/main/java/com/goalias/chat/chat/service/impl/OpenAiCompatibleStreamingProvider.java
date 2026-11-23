package com.goalias.chat.chat.service.impl;

import com.goalias.chat.chat.factory.FunctionCallsFactory;
import com.goalias.chat.chat.handler.FunctionCallExecutor;
import com.goalias.chat.chat.handler.FunctionCallResponseHandler;
import com.goalias.chat.chat.service.IChatService;
import com.goalias.chat.chat.support.ChatServiceHelper;
import com.goalias.chat.domain.ChatModel;
import com.goalias.chat.service.IChatModelService;
import com.goalias.common.chat.request.ChatRequest;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 流式 / 同步对话 Provider 公共骨架。
 * <p>
 * 统一：查模型配置 → 构建模型 → 挂载工具 → FunctionCall 处理 / Token 统计。
 * 子类只负责供应商差异（SDK、超时、联网搜索、thinking、响应格式等）。
 */
@Slf4j
public abstract class OpenAiCompatibleStreamingProvider implements IChatService {

    protected final IChatModelService chatModelService;
    protected final FunctionCallExecutor toolExecutor;
    protected final FunctionCallsFactory toolFactory;

    protected OpenAiCompatibleStreamingProvider(IChatModelService chatModelService,
                                                FunctionCallExecutor toolExecutor,
                                                FunctionCallsFactory toolFactory) {
        this.chatModelService = chatModelService;
        this.toolExecutor = toolExecutor;
        this.toolFactory = toolFactory;
    }

    @Override
    public final SseEmitter chat(ChatRequest chatRequest, SseEmitter emitter) {
        ChatModel chatModel = chatModelService.selectModelByName(chatRequest.getModel());
        StreamingChatModel model = buildStreamingModel(chatModel, chatRequest);

        dev.langchain4j.model.chat.request.ChatRequest request = toLangChainRequest(chatRequest)
                .toolSpecifications(toolFactory.getToolSpecifications())
                .build();

        try {
            model.chat(request, new FunctionCallResponseHandler(
                    emitter,
                    chatRequest,
                    model,
                    toolExecutor
            ));
        } catch (Exception e) {
            log.error("{} Streaming Chat 请求失败：{}", getProviderName(), e.getMessage());
            ChatServiceHelper.onStreamError(emitter, e.getMessage());
        }
        return emitter;
    }

    @Override
    public final String simpleChat(ChatRequest chatRequest) {
        ChatModel chatModel = chatModelService.selectModelByName(chatRequest.getModel());
        ChatResponse response = invokeSyncChat(chatModel, chatRequest);
        log.debug("{} Simple Chat 请求成功：{}", getProviderName(), response);
        ChatServiceHelper.recordTokenUsage(response);
        return response.aiMessage().text();
    }

    /**
     * 构建流式模型（供应商差异点）
     */
    protected abstract StreamingChatModel buildStreamingModel(ChatModel chatModel, ChatRequest chatRequest);

    /**
     * 执行同步对话（供应商差异点：SDK 与 responseFormat 等）
     */
    protected abstract ChatResponse invokeSyncChat(ChatModel chatModel, ChatRequest chatRequest);
}
