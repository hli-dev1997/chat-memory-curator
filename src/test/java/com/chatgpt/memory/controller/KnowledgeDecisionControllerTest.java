package com.chatgpt.memory.controller;

import com.chatgpt.memory.mapper.ChatSessionMapper;
import com.chatgpt.memory.mapper.SessionKnowledgeDecisionMapper;
import com.chatgpt.memory.model.dto.KnowledgeDecisionSummaryDTO;
import com.chatgpt.memory.model.entity.ChatSessionDO;
import com.chatgpt.memory.model.entity.SessionKnowledgeDecisionDO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link KnowledgeDecisionController} 单元测试
 *
 * @author Antigravity
 */
class KnowledgeDecisionControllerTest {

    /**
     * 验证分页查询接口返回总条数与列表
     */
    @Test
    void listDecisionRecordsShouldReturnPagedResult() {
        SessionKnowledgeDecisionMapper decisionMapper = mock(SessionKnowledgeDecisionMapper.class);
        ChatSessionMapper sessionMapper = mock(ChatSessionMapper.class);

        KnowledgeDecisionSummaryDTO summary = new KnowledgeDecisionSummaryDTO();
        summary.setSessionId("s-1");
        summary.setTitle("测试会话");
        summary.setValueScore(88);

        when(decisionMapper.countDecisionPage("TECH", 1, "DONE", "测试")).thenReturn(1L);
        when(decisionMapper.selectDecisionPage("TECH", 1, "DONE", "测试", "score_desc", 0, 30))
                .thenReturn(List.of(summary));

        KnowledgeDecisionController controller = new KnowledgeDecisionController(decisionMapper, sessionMapper);
        ResponseEntity<Map<String, Object>> response = controller.listDecisionRecords(
                "TECH", 1, "DONE", "测试", "score_desc", 1, 30);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().get("total"));
        assertEquals(1, ((List<?>) response.getBody().get("records")).size());
    }

    /**
     * 验证统计接口返回总会话数与枚举字典映射
     */
    @Test
    void getDecisionStatsShouldReturnStatsAndLabels() {
        SessionKnowledgeDecisionMapper decisionMapper = mock(SessionKnowledgeDecisionMapper.class);
        ChatSessionMapper sessionMapper = mock(ChatSessionMapper.class);

        when(decisionMapper.countChatSession()).thenReturn(100L);
        when(decisionMapper.selectStatsSummary()).thenReturn(Map.of("judgedCount", 50L, "storeCount", 20L));
        when(decisionMapper.selectCategoryStats()).thenReturn(Collections.emptyList());

        KnowledgeDecisionController controller = new KnowledgeDecisionController(decisionMapper, sessionMapper);
        ResponseEntity<Map<String, Object>> response = controller.getDecisionStats();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(100L, response.getBody().get("totalSessions"));
        assertEquals(50L, response.getBody().get("judgedCount"));
        assertNotNull(response.getBody().get("categoryLabels"));
        assertNotNull(response.getBody().get("subCategoryLabels"));
    }

    /**
     * 验证详情接口联合返回完整会话与判定详情
     */
    @Test
    void getSessionDecisionDetailShouldReturnSessionAndDecision() {
        SessionKnowledgeDecisionMapper decisionMapper = mock(SessionKnowledgeDecisionMapper.class);
        ChatSessionMapper sessionMapper = mock(ChatSessionMapper.class);

        ChatSessionDO session = new ChatSessionDO();
        session.setSessionId("s-1");
        SessionKnowledgeDecisionDO decision = new SessionKnowledgeDecisionDO();
        decision.setSessionId("s-1");
        decision.setValueScore(90);

        when(sessionMapper.selectBySessionId("s-1")).thenReturn(session);
        when(decisionMapper.selectBySessionId("s-1")).thenReturn(decision);

        KnowledgeDecisionController controller = new KnowledgeDecisionController(decisionMapper, sessionMapper);
        ResponseEntity<Map<String, Object>> response = controller.getSessionDecisionDetail("s-1");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(session, response.getBody().get("session"));
        assertEquals(decision, response.getBody().get("decision"));
    }
}
