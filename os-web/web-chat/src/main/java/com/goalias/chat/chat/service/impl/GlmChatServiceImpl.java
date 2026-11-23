package com.goalias.chat.chat.service.impl;

import com.goalias.chat.chat.factory.FunctionCallsFactory;
import com.goalias.chat.chat.handler.FunctionCallExecutor;
import com.goalias.chat.domain.ChatModel;
import com.goalias.chat.enums.ChatModeType;
import com.goalias.chat.service.IChatModelService;
import com.goalias.common.chat.request.ChatRequest;
import dev.langchain4j.community.model.zhipu.ZhipuAiChatModel;
import dev.langchain4j.community.model.zhipu.ZhipuAiStreamingChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.response.ChatResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 智谱 GLM（复用公共流式骨架；模型构建仍使用 Zhipu SDK）
 */
@Service
@Slf4j
public class GlmChatServiceImpl extends OpenAiCompatibleStreamingProvider {

    public GlmChatServiceImpl(IChatModelService chatModelService,
                              FunctionCallExecutor toolExecutor,
                              FunctionCallsFactory toolFactory) {
        super(chatModelService, toolExecutor, toolFactory);
    }

    @Override
    protected StreamingChatModel buildStreamingModel(ChatModel chatModel, ChatRequest chatRequest) {
        return ZhipuAiStreamingChatModel.builder()
                .apiKey(chatModel.getApiKey())
                .model(chatModel.getModelName())
                .temperature(chatRequest.getTemperature())
                .topP(chatRequest.getTopP())
                .connectTimeout(Duration.ofSeconds(30))
                .readTimeout(Duration.ofSeconds(2))
                .build();
    }

    @Override
    protected ChatResponse invokeSyncChat(ChatModel chatModel, ChatRequest chatRequest) {
        ZhipuAiChatModel model = ZhipuAiChatModel.builder()
                .apiKey(chatModel.getApiKey())
                .model(chatModel.getModelName())
                .temperature(chatRequest.getTemperature())
                .topP(chatRequest.getTopP())
                .connectTimeout(Duration.ofSeconds(30))
                .readTimeout(Duration.ofSeconds(5))
                .build();

        return model.chat(toLangChainRequest(chatRequest)
                .responseFormat(Boolean.TRUE.equals(chatRequest.getIsJsonResponse())
                        ? ResponseFormat.JSON
                        : ResponseFormat.TEXT)
                .build());
    }

    @Override
    public String getProviderName() {
        return ChatModeType.GLM.getCode();
    }
}
