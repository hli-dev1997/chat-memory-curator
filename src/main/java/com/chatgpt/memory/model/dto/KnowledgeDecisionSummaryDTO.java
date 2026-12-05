package com.chatgpt.memory.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识价值判定列表摘要数据传输对象（用于前端列表分页与筛选展示，不含大字段 session_json）。
 *
 * @author Antigravity
 */
@Data
@Schema(name = "KnowledgeDecisionSummaryDTO", description = "知识价值判定列表摘要 DTO")
public class KnowledgeDecisionSummaryDTO {

    /**
     * 判定记录主键 ID
     */
    @Schema(description = "判定记录主键 ID")
    private Long id;

    /**
     * 会话片段唯一标识
     */
    @Schema(description = "会话片段唯一标识")
    private String sessionId;

    /**
     * 所属原始对话 ID
     */
    @Schema(description = "所属原始对话 ID")
    private String parentConversationId;

    /**
     * 会话标题（来自 chat_session）
     */
    @Schema(description = "会话标题")
    private String title;

    /**
     * 数据源（CHATGPT / GEMINI 等）
     */
    @Schema(description = "数据源")
    private String source;

    /**
     * 终端平台（WEB / IDE 等）
     */
    @Schema(description = "终端平台")
    private String platform;

    /**
     * 会话消息条数
     */
    @Schema(description = "会话消息条数")
    private Integer messageCount;

    /**
     * 会话起始时间
     */
    @Schema(description = "会话起始时间")
    private LocalDateTime startTime;

    /**
     * 会话结束时间
     */
    @Schema(description = "会话结束时间")
    private LocalDateTime endTime;

    /**
     * 一级类别编码
     */
    @Schema(description = "一级类别编码")
    private String category;

    /**
     * 二级子类编码
     */
    @Schema(description = "二级子类编码")
    private String subCategory;

    /**
     * 细粒度标签数组 JSON 文本
     */
    @Schema(description = "细粒度标签数组 JSON 文本")
    private String tags;

    /**
     * 类别判定置信度 0-100
     */
    @Schema(description = "类别判定置信度 0-100")
    private Integer categoryConfidence;

    /**
     * 是否值得入个人知识库（1是/0否）
     */
    @Schema(description = "是否值得入个人知识库（1是/0否）")
    private Integer shouldStore;

    /**
     * 知识价值综合分 0-100
     */
    @Schema(description = "知识价值综合分 0-100")
    private Integer valueScore;

    /**
     * 向量化状态
     */
    @Schema(description = "向量化状态")
    private String embeddingStatus;

    /**
     * 判定大模型名称
     */
    @Schema(description = "判定大模型名称")
    private String judgeModel;

    /**
     * 处理状态
     */
    @Schema(description = "处理状态")
    private String processStatus;

    /**
     * 判定记录更新时间
     */
    @Schema(description = "判定记录更新时间")
    private LocalDateTime updateTime;
}
