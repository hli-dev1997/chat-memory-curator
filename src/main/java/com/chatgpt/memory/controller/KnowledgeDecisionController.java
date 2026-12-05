package com.chatgpt.memory.controller;

import com.chatgpt.memory.common.enums.KnowledgeCategoryEnum;
import com.chatgpt.memory.common.enums.KnowledgeSubCategoryEnum;
import com.chatgpt.memory.mapper.ChatSessionMapper;
import com.chatgpt.memory.mapper.SessionKnowledgeDecisionMapper;
import com.chatgpt.memory.model.dto.KnowledgeDecisionSummaryDTO;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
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

    private static final int DEFAULT_PAGE_SIZE = 30;
    private static final int MAX_PAGE_SIZE = 200;

    private final SessionKnowledgeDecisionMapper knowledgeDecisionMapper;
    private final ChatSessionMapper chatSessionMapper;

    /**
     * 分页条件查询知识价值判定摘要列表（供可视化工作台左侧列表使用）。
     *
     * @param category      一级类别编码（可选）
     * @param shouldStore   是否入库 1/0（可选）
     * @param processStatus 处理状态（可选）
     * @param keyword       标题或 sessionId 关键词（可选）
     * @param sortBy        排序方式（id_asc / score_desc / score_asc / time_desc）
     * @param page          页码（从 1 开始）
     * @param size          每页条数
     * @return { total, page, size, records }
     */
    @GetMapping("/records")
    @Operation(summary = "分页条件查询知识价值判定摘要列表")
    public ResponseEntity<Map<String, Object>> listDecisionRecords(
            @RequestParam(value = "category", required = false) final String category,
            @RequestParam(value = "shouldStore", required = false) final Integer shouldStore,
            @RequestParam(value = "processStatus", required = false) final String processStatus,
            @RequestParam(value = "keyword", required = false) final String keyword,
            @RequestParam(value = "sortBy", defaultValue = "id_asc") final String sortBy,
            @RequestParam(value = "page", defaultValue = "1") final int page,
            @RequestParam(value = "size", defaultValue = "30") final int size) {

        final int safePage = Math.max(1, page);
        final int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        final int offset = (safePage - 1) * safeSize;
        final String trimmedKeyword = keyword == null ? null : keyword.trim();

        final long total = knowledgeDecisionMapper.countDecisionPage(
                category, shouldStore, processStatus, trimmedKeyword);
        final List<KnowledgeDecisionSummaryDTO> records = total == 0
                ? Collections.emptyList()
                : knowledgeDecisionMapper.selectDecisionPage(
                        category, shouldStore, processStatus, trimmedKeyword, sortBy, offset, safeSize);

        final Map<String, Object> body = new HashMap<>(8);
        body.put("total", total);
        body.put("page", safePage);
        body.put("size", safeSize);
        body.put("records", records);
        return ResponseEntity.ok(body);
    }

    /**
     * 查询知识价值判定整体统计与枚举字典映射（供工作台顶部统计栏和筛选下拉框使用）。
     *
     * @return 统计指标与类别中英文映射
     */
    @GetMapping("/stats")
    @Operation(summary = "查询知识价值判定统计概览与枚举字典")
    public ResponseEntity<Map<String, Object>> getDecisionStats() {
        final long totalSessions = knowledgeDecisionMapper.countChatSession();
        final Map<String, Object> summary = knowledgeDecisionMapper.selectStatsSummary();
        final List<Map<String, Object>> categories = knowledgeDecisionMapper.selectCategoryStats();

        final Map<String, String> categoryLabels = new LinkedHashMap<>(16);
        for (KnowledgeCategoryEnum item : KnowledgeCategoryEnum.values()) {
            categoryLabels.put(item.getCode(), item.getName());
        }

        final Map<String, String> subCategoryLabels = new LinkedHashMap<>(32);
        for (KnowledgeSubCategoryEnum item : KnowledgeSubCategoryEnum.values()) {
            subCategoryLabels.put(item.getCode(), item.getName());
        }

        final Map<String, Object> body = new HashMap<>(16);
        body.put("totalSessions", totalSessions);
        if (summary != null) {
            body.putAll(summary);
        }
        body.put("categories", categories);
        body.put("categoryLabels", categoryLabels);
        body.put("subCategoryLabels", subCategoryLabels);
        return ResponseEntity.ok(body);
    }

    /**
     * 按 session_id 联合查询完整会话内容与知识价值判定详情（供左右分栏详情页使用）。
     *
     * @param sessionId 会话片段 ID
     * @return { session, decision }
     */
    @GetMapping("/detail/{sessionId}")
    @Operation(summary = "按 session_id 查询完整会话内容及知识价值判定详情")
    public ResponseEntity<Map<String, Object>> getSessionDecisionDetail(
            @Parameter(description = "会话片段 ID", required = true)
            @PathVariable("sessionId") final String sessionId) {

        final ChatSessionDO session = chatSessionMapper.selectBySessionId(sessionId);
        final SessionKnowledgeDecisionDO decision = knowledgeDecisionMapper.selectBySessionId(sessionId);
        if (session == null && decision == null) {
            return ResponseEntity.notFound().build();
        }

        final Map<String, Object> body = new HashMap<>(4);
        body.put("session", session);
        body.put("decision", decision);
        return ResponseEntity.ok(body);
    }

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
