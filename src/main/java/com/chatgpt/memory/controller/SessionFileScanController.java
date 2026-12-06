package com.chatgpt.memory.controller;

import com.chatgpt.memory.model.dto.SessionFileScanResult;
import com.chatgpt.memory.common.cache.SessionFileScanCache;
import com.chatgpt.memory.service.SessionFileScanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.util.Map;

/**
 * 类说明 / Class Description:
 * 中文：会话附件扫描与正式映射入库 REST 接口。
 * English: REST endpoints for session-attachment scanning and persistence.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/session-attachments/scan")
@RequiredArgsConstructor
@Tag(name = "SessionFileScanController", description = "会话附件扫描、对比与入库接口")
public class SessionFileScanController {

    private final SessionFileScanService scanService;
    private final SessionFileScanCache scanCache;

    @Value("${chat.export-dir}")
    private String exportDirPath;

    /** 扫描导出文件并将结果暂存于进程内缓存，不修改正式附件表。 */
    @PostMapping
    @Operation(summary = "扫描导出文件中的全部附件")
    public ResponseEntity<SessionFileScanResult> scan(
            @RequestParam(value = "filePath", required = false) final String filePath) {
        final File exportFile = new File(filePath == null || filePath.isBlank()
                ? exportDirPath + File.separator + "chat.html" : filePath);
        return ResponseEntity.ok(scanService.scan(exportFile));
    }

    /** 按 jobId 对比正式表并写入新增附件映射，保留已有远程地址。 */
    @PostMapping("/{jobId}/persist")
    @Operation(summary = "将扫描结果对比并写入附件映射表")
    public ResponseEntity<Map<String, Object>> persist(@PathVariable final String jobId) {
        return ResponseEntity.ok(scanService.persist(jobId));
    }

    /** 查询尚未过期的扫描结果。 */
    @GetMapping("/{jobId}")
    @Operation(summary = "查询附件扫描结果")
    public ResponseEntity<SessionFileScanResult> get(@PathVariable final String jobId) {
        final SessionFileScanResult result = scanCache.get(jobId);
        return result == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(result);
    }
}
