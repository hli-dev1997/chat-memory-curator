package com.chatgpt.memory.controller;

import com.chatgpt.memory.mapper.SessionImageMapper;
import com.chatgpt.memory.model.entity.SessionImageDO;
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
@RequestMapping("/api/v1/session-images")
@RequiredArgsConstructor
@Tag(name = "SessionImageController", description = "会话图片地址映射接口")
public class SessionImageController {

    private final SessionImageMapper sessionImageMapper;

    @PostMapping
    @Operation(summary = "登记或更新会话图片地址")
    public ResponseEntity<Map<String, Object>> upsert(@RequestBody final SessionImageDO record) {
        if (record == null || isBlank(record.getSessionId()) || isBlank(record.getImageId())) {
            return ResponseEntity.badRequest().body(Map.of("error", "sessionId 和 imageId 不能为空"));
        }
        if (record.getSourceType() == null) {
            record.setSourceType(0);
        }
        if (record.getClientType() == null) {
            record.setClientType(0);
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
                "sessionId", record.getSessionId(),
                "imageId", record.getImageId()));
    }

    @GetMapping("/session/{sessionId}")
    @Operation(summary = "查询会话关联的有效图片")
    public ResponseEntity<List<SessionImageDO>> listBySessionId(@PathVariable final String sessionId) {
        if (isBlank(sessionId)) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(sessionImageMapper.selectBySessionId(sessionId));
    }

    private static boolean isBlank(final String value) {
        return value == null || value.isBlank();
    }
}
