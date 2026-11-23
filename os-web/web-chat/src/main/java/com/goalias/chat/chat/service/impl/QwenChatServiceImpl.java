package com.goalias.chat.chat.service.impl;

import com.goalias.chat.chat.enums.EnableSearchType;
import com.goalias.chat.chat.factory.FunctionCallsFactory;
import com.goalias.chat.chat.handler.FunctionCallExecutor;
import com.goalias.chat.domain.ChatModel;
import com.goalias.chat.enums.ChatModeType;
import com.goalias.chat.service.IChatModelService;
import com.goalias.common.chat.request.ChatRequest;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

/**
 * 阿里通义千问（OpenAI 兼容协议）
 */
@Service
@Slf4j
public class QwenChatServiceImpl extends OpenAiCompatibleStreamingProvider {

    private final Environment environment;

    public QwenChatServiceImpl(IChatModelService chatModelService,
                               FunctionCallExecutor toolExecutor,
                               FunctionCallsFactory toolFactory,
                               Environment environment) {
        super(chatModelService, toolExecutor, toolFactory);
        this.environment = environment;
    }

    @Override
    protected StreamingChatModel buildStreamingModel(ChatModel chatModel, ChatRequest chatRequest) {
        boolean enableSearch = Objects.equals(chatModel.getEnableSearch(), EnableSearchType.YES.getCode())
                && Boolean.TRUE.equals(chatRequest.getEnableSearch());
        Map<String, Object> enableSearchMap = Map.of(
                "enable_search", true,
                "enable_thinking", true,
                "search_options", Map.of("forced_search", true)
        );

        return OpenAiStreamingChatModel.builder()
                .baseUrl(chatModel.getApiHost())
                .apiKey(chatModel.getApiKey())
                .modelName(chatModel.getModelName())
                .temperature(chatRequest.getTemperature())
                .topP(chatRequest.getTopP())
                .customParameters(enableSearch ? enableSearchMap : null)
                .returnThinking(true)
                .timeout(Duration.ofMinutes(2))
                .logRequests(environment.matchesProfiles("dev"))
                .logResponses(environment.matchesProfiles("dev"))
                .build();
    }

    @Override
    protected ChatResponse invokeSyncChat(ChatModel chatModel, ChatRequest chatRequest) {
        OpenAiChatModel model = OpenAiChatModel.builder()
                .baseUrl(chatModel.getApiHost())
                .apiKey(chatModel.getApiKey())
                .modelName(chatModel.getModelName())
                .temperature(chatRequest.getTemperature())
                .topP(chatRequest.getTopP())
                .responseFormat(Boolean.TRUE.equals(chatRequest.getIsJsonResponse())
                        ? ResponseFormat.JSON
                        : ResponseFormat.TEXT)
                .timeout(Duration.ofMinutes(5))
                .build();
        return model.chat(toLangChainRequest(chatRequest).build());
    }

    @Override
    public String getProviderName() {
        return ChatModeType.QIANWEN.getCode();
    }
}
