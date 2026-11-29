package com.chatgpt.memory.mapper;

import com.chatgpt.memory.model.entity.SessionKnowledgeDecisionDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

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
}
