package com.chatgpt.memory.model.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 类说明 / Class Description:
 * 中文：session_knowledge_decision 数据库表持久化实体 (Data Object)。
 * English: Data Object (DO) for the session_knowledge_decision table.
 * <p>
 * 设计目的 / Design Purpose:
 * 中文：延续本项目"决策过程 / 决策产物解耦"约定（对齐 session_boundary_pair）。
 * 以 chat_session.session_id 为最小判定单位（1:1），存储会话的【分类判定】与【知识价值多维评分】结果，
 * 并追踪向量库入库状态，支持 process_status 断点续跑。
 * English: Stores per-session category decision + multi-dimension knowledge value scoring,
 * tracks vector-store ingestion, 1:1 mapped to chat_session.session_id.
 * </p>
 * <p>
 * 字段 tags / valueDimensions 为 MySQL JSON 列，在 DO 中以 String 承载原始 JSON 文本，
 * 由上层服务用 Jackson 做对象 ↔ JSON 字符串转换，Mapper 直接写入 JSON 列。
 * </p>
 *
 * @author Antigravity
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "SessionKnowledgeDecisionDO", description = "会话知识价值与分类决策表持久化实体")
public class SessionKnowledgeDecisionDO {

    @Schema(description = "自增主键 ID", example = "1")
    private Long id;

    @Schema(description = "关联 chat_session.session_id（1:1，完整会话最小判定单位）",
            example = "693d9713-bda8-8322-be78-98dad7965585-s1")
    private String sessionId;

    @Schema(description = "所属原始对话 ID（便于按父对话聚合）", example = "693d9713-bda8-8322-be78-98dad7965585")
    private String parentConversationId;

    // ===================== ① 分类判定 =====================

    @Schema(description = "一级类别（对应 KnowledgeCategoryEnum）", example = "TECH")
    private String category;

    @Schema(description = "二级子类（对应 KnowledgeSubCategoryEnum）", example = "TECH_DATABASE")
    private String subCategory;

    @Schema(description = "细粒度标签数组 JSON 文本", example = "[\"mysql\",\"分页\",\"慢查询\"]")
    private String tags;

    @Schema(description = "类别判定置信度 0-100", example = "92")
    private Integer categoryConfidence;

    @Schema(description = "【判断原因1】判别会话类别的依据（一句话）",
            example = "通篇围绕 MySQL 大表分页与索引展开，属技术-数据库主题")
    private String categoryReason;

    // ===================== ② 知识价值判定 =====================

    @Schema(description = "是否值得入个人知识库（1是/0否）", example = "1")
    private Integer shouldStore;

    @Schema(description = "【判断分数】知识价值综合分 0-100（由各维度加权）", example = "86")
    private Integer valueScore;

    @Schema(description = "【价值多维明细】JSON：各维度 0-100 评分 + 一句话理由",
            example = "{\"reusability\":{\"score\":90,\"reason\":\"...\"},\"generality\":{\"score\":85,\"reason\":\"...\"},"
                    + "\"density\":{\"score\":80,\"reason\":\"...\"},\"durability\":{\"score\":88,\"reason\":\"...\"}}")
    private String valueDimensions;

    @Schema(description = "【判断原因2】是否有入库价值的一句话总结", example = "高复用的通用大表分页方案，长期有效")
    private String valueReason;

    // ===================== ③ 向量库落库追踪 =====================

    @Schema(description = "向量化状态（NONE / EMBEDDED / FAILED）", example = "NONE")
    private String embeddingStatus;

    @Schema(description = "向量库中该片段的 point id / 主键", example = "vec_000123")
    private String vectorId;

    // ===================== ④ 过程留痕 + 断点续跑 + 有效位 =====================

    @Schema(description = "做出判定的大模型名称", example = "qwen3.6-flash")
    private String judgeModel;

    @Schema(description = "处理状态（PENDING / DONE / NEED_MANUAL_REVIEW）", example = "DONE")
    private String processStatus;

    @Schema(description = "记录有效性标志（1 有效-默认 / 0 无效-逻辑删除）", example = "1")
    private Integer status;

    @Schema(description = "记录创建时间")
    private LocalDateTime createTime;

    @Schema(description = "记录更新时间")
    private LocalDateTime updateTime;
}
