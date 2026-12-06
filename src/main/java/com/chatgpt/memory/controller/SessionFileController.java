package com.chatgpt.memory.controller;

import com.chatgpt.memory.mapper.SessionFileMapper;
import com.chatgpt.memory.model.entity.SessionFileDO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/session-attachments")
@RequiredArgsConstructor
@Tag(name = "SessionFileController", description = "会话附件地址映射接口")
public class SessionFileController {

    private final SessionFileMapper sessionImageMapper;

    @PostMapping
    @Operation(summary = "登记或更新会话附件地址")
    public ResponseEntity<Map<String, Object>> upsert(@RequestBody final SessionFileDO record) {
        if (record != null && isBlank(record.getImageId()) && !isBlank(record.getAttachmentId())) {
            record.setImageId(record.getAttachmentId());
        }
        if (record == null || isBlank(record.getConversationId()) || isBlank(record.getImageId())) {
            return ResponseEntity.badRequest().body(Map.of("error", "conversationId 和 attachmentId(imageId) 不能为空"));
        }
        if (isBlank(record.getAttachmentId())) {
            record.setAttachmentId(record.getImageId());
        }
        if (record.getSourceType() == null) {
            record.setSourceType(0);
        }
        if (record.getClientType() == null) {
            record.setClientType(0);
        }
        if (record.getAttachmentType() == null) {
            record.setAttachmentType(0);
        }
        if (record.getUploadStatus() == null) {
            record.setUploadStatus(0);
        }
        if (record.getStatus() == null) {
            record.setStatus(1);
        }
        final int affectedRows = sessionImageMapper.upsert(record);
        return ResponseEntity.ok(Map.of(
                "affectedRows", affectedRows,
                "conversationId", record.getConversationId(),
                "attachmentType", record.getAttachmentType(),
                "attachmentId", record.getImageId()));
    }

    @GetMapping("/conversation/{conversationId}")
    @Operation(summary = "按原始导出 conversation_id 查询有效附件")
    public ResponseEntity<List<SessionFileDO>> listByConversationId(@PathVariable final String conversationId) {
        if (isBlank(conversationId)) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(sessionImageMapper.selectByConversationId(conversationId));
    }

    private static boolean isBlank(final String value) {
        return value == null || value.isBlank();
    }
}
