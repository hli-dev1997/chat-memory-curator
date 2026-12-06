package com.chatgpt.memory.model.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "SessionFileDO", description = "会话附件地址映射实体")
public class SessionFileDO {

    private Long id;
    /** 原始导出文件顶层 conversation_id，不能填写四小时切分后的 session_id。 */
    private String conversationId;
    private Integer sourceType;
    private Integer clientType;
    /** 附件类型：0 图片，1 音频，2 视频，3 文档，4 其他。 */
    private Integer attachmentType;
    /** 通用附件 ID（新命名）；与兼容字段 imageId 语义一致。 */
    private String attachmentId;
    /** 兼容旧列名 image_id；业务含义为通用附件 ID。 */
    private String imageId;
    /** 兼容旧列名 source_image_uri；业务含义为通用附件原始地址。 */
    private String sourceImageUri;
    private String localFilePath;
    private String localHttpUrl;
    private String remoteHttpUrl;
    private Integer uploadStatus;
    private String lastError;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    /**
     * 对外统一暴露通用附件 ID；数据库仍读取兼容列 image_id。
     * @return 附件 ID
     */
    public String getAttachmentId() {
        return attachmentId != null && !attachmentId.isBlank() ? attachmentId : imageId;
    }

    /**
     * 接收通用附件 ID，并同步兼容旧字段，保证旧 Mapper/接口仍能写入。
     * @param attachmentId 附件 ID
     */
    public void setAttachmentId(final String attachmentId) {
        this.attachmentId = attachmentId;
        if (imageId == null || imageId.isBlank()) {
            this.imageId = attachmentId;
        }
    }
}
