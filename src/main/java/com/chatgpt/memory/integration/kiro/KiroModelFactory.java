package com.chatgpt.memory.integration.kiro;

import com.chatgpt.memory.common.enums.KiroModelEnum;
import com.chatgpt.memory.config.KiroProperties;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kiro 本地代理网关模型客户端动态构建与缓存工厂
 * <p>
 * 统一根据 {@link KiroModelEnum} 获取或按需创建对应的 ChatLanguageModel 实例，
 * 共享 {@link KiroProperties} 配置的 baseUrl 与 apiKey（Bearer Token），
 * 指向本机 Kiro Gateway（OpenAI 兼容协议）。
 * </p>
 * <p>
 * 与通义千问 {@code QwenModelFactory} 并存、互不影响：Kiro Gateway 是"网关而非守门人"，
 * 模型是否真正可用由网关及上游服务判定，本工厂不做额度拦截。
 * </p>
 *
 * @author Antigravity
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KiroModelFactory {

    private static final int DEFAULT_TIMEOUT_SECONDS = 60;

    private final KiroProperties kiroProperties;
    private final Map<KiroModelEnum, ChatLanguageModel> modelCache = new ConcurrentHashMap<>();

    /**
     * 根据模型枚举获取或动态创建对应的 ChatLanguageModel 实例
     *
     * @param modelEnum 模型枚举项，不可为 null
     * @return ChatLanguageModel 实例
     */
    public ChatLanguageModel getModel(final KiroModelEnum modelEnum) {
        Objects.requireNonNull(modelEnum, "modelEnum 不能为 null");

        return modelCache.computeIfAbsent(modelEnum, enumKey -> {
            final String modelName = enumKey.getModelName();
            final int timeout = kiroProperties.getTimeoutSeconds() != null
                    ? kiroProperties.getTimeoutSeconds()
                    : DEFAULT_TIMEOUT_SECONDS;
            final boolean enableLogRequests = Boolean.TRUE.equals(kiroProperties.getLogRequests());
            final boolean enableLogResponses = Boolean.TRUE.equals(kiroProperties.getLogResponses());

            log.info("[KiroModelFactory] 动态构建 OpenAiChatModel 实例 | 模型: {}, 类型: {}, baseUrl: {}",
                    modelName, enumKey.getModelType(), kiroProperties.getBaseUrl());

            return OpenAiChatModel.builder()
                    .baseUrl(kiroProperties.getBaseUrl())
                    .apiKey(kiroProperties.getApiKey())
                    .modelName(modelName)
                    .timeout(Duration.ofSeconds(timeout))
                    .logRequests(enableLogRequests)
                    .logResponses(enableLogResponses)
                    .build();
        });
    }
}
