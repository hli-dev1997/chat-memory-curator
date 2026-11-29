package com.chatgpt.memory.controller;

import com.chatgpt.memory.mapper.ChatSessionMapper;
import com.chatgpt.memory.mapper.SessionKnowledgeDecisionMapper;
import com.chatgpt.memory.model.entity.ChatSessionDO;
import com.chatgpt.memory.model.entity.SessionKnowledgeDecisionDO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 类说明 / Class Description:
 * 中文：会话知识价值与分类判定 REST 控制器。
 * English: REST controller for session knowledge value & category decision.
 * <p>
 * 设计目的 / Design Purpose:
 * 中文：为"遍历会话 → 判定类别与价值 → 落库"流水线提供三个接口：
 *   1. 查询全部 session_id 列表与总数（遍历入口）
 *   2. 按 session_id 查询单个会话完整内容（含 session_json 全量消息）
 *   3. 插入/更新一条知识判定结果（幂等 upsert）
 * English: Three endpoints backing the traverse → judge → persist pipeline.
 * </p>
 *
 * @author Antigravity
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/knowledge-decision")
@RequiredArgsConstructor
@Tag(name = "KnowledgeDecisionController", description = "会话知识价值与分类判定控制器（列表 / 详情 / 判定入库）")
public class KnowledgeDecisionController {

    private final SessionKnowledgeDecisionMapper knowledgeDecisionMapper;
    private final ChatSessionMapper chatSessionMapper;

    /**
     * 查询 chat_session 全部 session_id 列表与总数（遍历流水线入口）。
     *
     * @return { total, sessionIds }
     */
    @GetMapping("/session-ids")
    @Operation(summary = "查询全部会话 session_id 列表与总数")
    public ResponseEntity<Map<String, Object>> listAllSessionIds() {
        final List<String> sessionIds = knowledgeDecisionMapper.selectAllChatSessionIds();
        final long total = sessionIds.size();
        log.info("[KnowledgeDecision] 查询全部 session_id 完成，总数={}", total);

        final Map<String, Object> body = new HashMap<>(4);
        body.put("total", total);
        body.put("sessionIds", sessionIds);
        return ResponseEntity.ok(body);
    }

    /**
     * 查询已判定的 session_id 列表（断点续跑进度账本：从全量中剔除这些即为待判）。
     *
     * @return { judgedTotal, judgedSessionIds }
     */
    @GetMapping("/judged-ids")
    @Operation(summary = "查询已判定 session_id 列表（断点续跑用）")
    public ResponseEntity<Map<String, Object>> listJudgedSessionIds() {
        final List<String> judged = knowledgeDecisionMapper.selectJudgedSessionIds();
        log.info("[KnowledgeDecision] 查询已判定 session_id 完成，已判定={}", judged.size());

        final Map<String, Object> body = new HashMap<>(4);
        body.put("judgedTotal", judged.size());
        body.put("judgedSessionIds", judged);
        return ResponseEntity.ok(body);
    }

    /**
     * 按 session_id 查询单个会话的完整内容（含 session_json 全量消息）。
     *
     * @param sessionId 会话片段 ID
     * @return ChatSessionDO 完整实体
     */
    @GetMapping("/session/{sessionId}")
    @Operation(summary = "按 session_id 查询会话完整内容")
    public ResponseEntity<ChatSessionDO> getSessionContent(
            @Parameter(description = "会话片段 ID", required = true)
            @PathVariable("sessionId") final String sessionId) {

        final ChatSessionDO session = chatSessionMapper.selectBySessionId(sessionId);
        if (session == null) {
            log.warn("[KnowledgeDecision] 会话不存在 sessionId={}", sessionId);
            return ResponseEntity.notFound().build();
        }
        log.info("[KnowledgeDecision] 读取会话完整内容 sessionId={} title={} 消息数={}",
                sessionId, session.getTitle(), session.getMessageCount());
        return ResponseEntity.ok(session);
    }

    /**
     * 插入/更新一条知识判定结果（命中 uk_session_id 唯一键则更新，幂等）。
     *
     * @param record 判定结果实体
     * @return 落库后的 { affectedRows, sessionId }
     */
    @PostMapping
    @Operation(summary = "插入/更新一条会话知识判定结果（幂等 upsert）")
    public ResponseEntity<Map<String, Object>> saveDecision(
            @RequestBody final SessionKnowledgeDecisionDO record) {

        if (record == null || record.getSessionId() == null || record.getSessionId().isBlank()) {
            log.warn("[KnowledgeDecision] 判定入库失败：sessionId 不能为空");
            return ResponseEntity.badRequest().body(Map.of("error", "sessionId 不能为空"));
        }

        // 兜底默认值：有效位默认 1，向量化状态默认 NONE，处理状态默认 DONE（判定完成即落 DONE）
        if (record.getStatus() == null) {
            record.setStatus(1);
        }
        if (record.getEmbeddingStatus() == null || record.getEmbeddingStatus().isBlank()) {
            record.setEmbeddingStatus("NONE");
        }
        if (record.getProcessStatus() == null || record.getProcessStatus().isBlank()) {
            record.setProcessStatus("DONE");
        }

        final int affected = knowledgeDecisionMapper.upsert(record);
        log.info("[KnowledgeDecision] 判定入库完成 sessionId={} category={} subCategory={} shouldStore={} valueScore={} affectedRows={}",
                record.getSessionId(), record.getCategory(), record.getSubCategory(),
                record.getShouldStore(), record.getValueScore(), affected);

        final Map<String, Object> body = new HashMap<>(4);
        body.put("affectedRows", affected);
        body.put("sessionId", record.getSessionId());
        return ResponseEntity.status(HttpStatus.OK).body(body);
    }
}
