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
@Schema(name = "SessionImageDO", description = "会话图片地址映射实体")
public class SessionImageDO {

    private Long id;
    private String sessionId;
    private Integer sourceType;
    private Integer clientType;
    private String imageId;
    private String sourceImageUri;
    private String localFilePath;
    private String localHttpUrl;
    private String remoteHttpUrl;
    private Integer uploadStatus;
    private String lastError;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
