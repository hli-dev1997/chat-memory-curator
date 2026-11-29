package com.chatgpt.memory.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Kiro 本地代理网关大语言模型配置属性实体类
 * <p>
 * 映射配置文件中 prefix = "kiro" 的属性。Kiro Gateway 是本机运行的 OpenAI 兼容代理
 * （默认地址 http://127.0.0.1:8000/v1），将 Claude / Deepseek 等模型透传给调用方，
 * 与阿里云通义千问（{@link QwenProperties}）链路完全独立、互不影响。
 * </p>
 *
 * @author Antigravity
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "kiro")
public class KiroProperties {

    /**
     * Kiro Gateway 鉴权密钥（对应网关 .env 中的 PROXY_API_KEY，以 Bearer Token 形式携带）
     */
    private String apiKey;

    /**
     * Kiro Gateway OpenAI 兼容 API 的 Base URL，默认本机 http://127.0.0.1:8000/v1
     */
    private String baseUrl = "http://127.0.0.1:8000/v1";

    /**
     * 默认纯文本大语言模型名称，如 deepseek-v3.2
     */
    private String textModel = "deepseek-v3.2";

    /**
     * 默认多模态（图文）大语言模型名称，如 claude-haiku-4.5
     */
    private String multimodalModel = "claude-haiku-4.5";

    /**
     * 请求超时时间 (单位：秒)
     */
    private Integer timeoutSeconds;

    /**
     * 是否开启请求日志记录
     */
    private Boolean logRequests;

    /**
     * 是否开启响应日志记录
     */
    private Boolean logResponses;
}
