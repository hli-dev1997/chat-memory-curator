package com.chatgpt.memory.common.enums;

import lombok.Getter;

/**
 * Kiro 本地代理网关大语言模型配置枚举
 * <p>
 * 收录本机 Kiro Gateway（http://127.0.0.1:8000，OpenAI 兼容协议）当前可用的模型名称。
 * Kiro Gateway 本身会把这些模型名透传给上游 Kiro/AWS 服务，具体是否可用以网关
 * {@code /v1/models} 接口实际返回为准；此处仅收录网关配置
 * （kiro-gateway/kiro/config.py 中的 FALLBACK_MODELS / HIDDEN_MODELS / MODEL_ALIASES）
 * 已确认存在的模型名，新增模型时请先用该接口核实名称。
 * </p>
 * <p>
 * 与通义千问链路（{@link LlmModelEnum}）完全独立，互不影响、互不混用。
 * </p>
 *
 * @author Antigravity
 */
@Getter
public enum KiroModelEnum {

    // #region 纯文本大语言模型
    DEEPSEEK_V3_2("deepseek-v3.2", ModelTypeEnum.TEXT, "deepseek-v3.2（轻量文本模型，默认纯文本模型）"),
    GLM_5("glm-5", ModelTypeEnum.TEXT, "glm-5"),
    QWEN3_CODER_NEXT("qwen3-coder-next", ModelTypeEnum.TEXT, "qwen3-coder-next"),
    MINIMAX_M2_5("minimax-m2.5", ModelTypeEnum.TEXT, "minimax-m2.5"),
    // #endregion

    // #region 图文多模态大语言模型（Claude 系列原生支持图片理解，无需单独的 omni 模型）
    CLAUDE_HAIKU_4_5("claude-haiku-4.5", ModelTypeEnum.MULTIMODAL, "claude-haiku-4.5（默认多模态模型）"),
    CLAUDE_SONNET_4_5("claude-sonnet-4.5", ModelTypeEnum.MULTIMODAL, "claude-sonnet-4.5"),
    CLAUDE_OPUS_5_5("claude-opus-5-5", ModelTypeEnum.MULTIMODAL, "claude-opus-5-5");
    // #endregion

    private final String modelName;
    private final ModelTypeEnum modelType;
    private final String description;

    KiroModelEnum(final String modelName, final ModelTypeEnum modelType, final String description) {
        this.modelName = modelName;
        this.modelType = modelType;
        this.description = description;
    }

    /**
     * 根据模型类型与模型名称字符串精准解析模型枚举项，解析失败时返回兜底默认枚举
     *
     * @param modelName 待解析的模型名称或枚举 Key 字符串
     * @param type      模型类型 (TEXT / MULTIMODAL)，可为 null
     * @param fallback  兜底模型枚举项
     * @return 对应的模型枚举项或 fallback 兜底项
     */
    public static KiroModelEnum fromModelName(final String modelName, final ModelTypeEnum type, final KiroModelEnum fallback) {
        if (modelName == null || modelName.isBlank()) {
            return fallback;
        }
        final String trimmed = modelName.trim();
        for (final KiroModelEnum item : values()) {
            if ((type == null || item.getModelType() == type) &&
                (item.name().equalsIgnoreCase(trimmed) || item.getModelName().equalsIgnoreCase(trimmed))) {
                return item;
            }
        }
        return fallback;
    }

    /**
     * 根据模型名称字符串解析模型枚举项，解析失败时返回兜底默认枚举
     *
     * @param modelName 待解析的模型名称或枚举 Key 字符串
     * @param fallback  兜底模型枚举项
     * @return 对应的模型枚举项或 fallback 兜底项
     */
    public static KiroModelEnum fromModelName(final String modelName, final KiroModelEnum fallback) {
        return fromModelName(modelName, null, fallback);
    }
}
