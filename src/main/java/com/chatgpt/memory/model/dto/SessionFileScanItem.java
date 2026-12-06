package com.chatgpt.memory.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 类说明 / Class Description:
 * 中文：单条会话附件扫描结果。
 * English: Scan result for one session attachment reference.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionFileScanItem {

    /** 原始导出文件顶层 conversation_id。 */
    private String conversationId;
    private Integer sourceType;
    private Integer clientType;
    /** 附件类型：0 图片，1 音频，2 视频，3 文档，4 其他。 */
    private Integer attachmentType;
    private String imageId;
    private String sourceImageUri;
    private String localFilePath;
    private String localHttpUrl;
    private boolean localFileExists;
    private boolean localHttpAccessible;
}
