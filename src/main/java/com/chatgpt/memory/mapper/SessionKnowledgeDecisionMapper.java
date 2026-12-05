package com.chatgpt.memory.mapper;

import com.chatgpt.memory.model.dto.KnowledgeDecisionSummaryDTO;
import com.chatgpt.memory.model.entity.SessionKnowledgeDecisionDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 类说明 / Class Description:
 * 中文：session_knowledge_decision 数据库表 MyBatis 映射 Mapper 接口。
 * English: MyBatis Mapper interface for session_knowledge_decision table.
 * <p>
 * 设计目的 / Design Purpose:
 * 中文：提供会话知识判定结果的插入/更新（ON DUPLICATE KEY UPDATE 幂等）、按 sessionId 查询、
 * 全部 session_id 列表查询与计数，支撑遍历判定流水线与断点续跑。
 * English: Provide idempotent upsert, query-by-sessionId, session-id listing and counting.
 * </p>
 *
 * @author Antigravity
 */
@Mapper
public interface SessionKnowledgeDecisionMapper {

    /**
     * 插入或更新单条判定记录（命中 uk_session_id 唯一键则更新，保证遍历重跑幂等）
     *
     * @param record 判定结果实体
     * @return 影响行数
     */
    int upsert(SessionKnowledgeDecisionDO record);

    /**
     * 根据 sessionId 查询判定记录（判断是否已处理，支撑断点续跑）
     *
     * @param sessionId 会话片段 ID
     * @return 判定实体，不存在返回 null
     */
    SessionKnowledgeDecisionDO selectBySessionId(@Param("sessionId") String sessionId);

    /**
     * 查询 chat_session 全部 session_id 列表（按 id 升序，供遍历流水线使用）
     *
     * @return session_id 列表
     */
    List<String> selectAllChatSessionIds();

    /**
     * 查询本表已判定的全部 session_id（作为断点续跑的进度账本）
     *
     * @return 已判定 session_id 列表
     */
    List<String> selectJudgedSessionIds();

    /**
     * chat_session 会话总数
     *
     * @return 总条数
     */
    long countChatSession();

    /**
     * 本判定表记录总数
     *
     * @return 总条数
     */
    long count();

    /**
     * 分页条件查询知识判定列表摘要（关联 chat_session 获取标题与消息数）
     *
     * @param category      一级类别编码（可选）
     * @param shouldStore   是否入库 1/0（可选）
     * @param processStatus 处理状态（可选）
     * @param keyword       标题或 sessionId 关键词（可选）
     * @param sortBy        排序字段（score_desc / score_asc / time_desc / id_asc）
     * @param offset        分页偏移量
     * @param limit         每页条数
     * @return 判定摘要列表
     */
    List<KnowledgeDecisionSummaryDTO> selectDecisionPage(
            @Param("category") String category,
            @Param("shouldStore") Integer shouldStore,
            @Param("processStatus") String processStatus,
            @Param("keyword") String keyword,
            @Param("sortBy") String sortBy,
            @Param("offset") int offset,
            @Param("limit") int limit);

    /**
     * 统计符合条件的判定记录总数
     *
     * @param category      一级类别编码（可选）
     * @param shouldStore   是否入库 1/0（可选）
     * @param processStatus 处理状态（可选）
     * @param keyword       标题或 sessionId 关键词（可选）
     * @return 总记录数
     */
    long countDecisionPage(
            @Param("category") String category,
            @Param("shouldStore") Integer shouldStore,
            @Param("processStatus") String processStatus,
            @Param("keyword") String keyword);

    /**
     * 查询知识判定总体统计信息（有效记录数、建议入库数、不入库数、平均分）
     *
     * @return 统计指标 Map
     */
    Map<String, Object> selectStatsSummary();

    /**
     * 查询各一级类别的数量分布
     *
     * @return 类别统计列表
     */
    List<Map<String, Object>> selectCategoryStats();
}
