package com.chatgpt.memory.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 类说明 / Class Description:
 * 中文：一次会话附件全量扫描的缓存结果与统计信息。
 * English: In-memory result and statistics for one full session-attachment scan.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionFileScanResult {

    private String jobId;
    private String exportFilePath;
    private Integer sourceType;
    private Integer clientType;
    private List<SessionFileScanItem> items;
    private int sessionCount;
    private int totalReferences;
    private int uniqueAttachments;
    private int localFilesFound;
    private int localFilesMissing;
    private int localHttpSuccess;
    private int localHttpFailed;
    private LocalDateTime createdTime;
    private LocalDateTime expireTime;

    /** 兼容旧版客户端字段；新接口统一使用 uniqueAttachments。 */
    @Deprecated
    public int getUniqueImages() {
        return uniqueAttachments;
    }

    /** 兼容旧版客户端反序列化字段。 */
    @Deprecated
    public void setUniqueImages(final int uniqueImages) {
        this.uniqueAttachments = uniqueImages;
    }
}
