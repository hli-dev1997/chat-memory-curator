-- =====================================================================
-- 会话附件映射表（最终表结构）
-- =====================================================================
-- 用途：统一登记 ChatGPT/Claude/Gemini 等平台导出内容中的全部附件
--       （图片、音频、视频、文档、其他），并维护
--       「本地磁盘文件 → 本地 HTTP 地址 → 远程对象存储地址」三级地址映射。
--
-- 归属键（关键约定）：
--   conversation_id 必须是原始导出文件的【顶层 conversation_id】，
--   严禁写入四小时切分后的 session_id（形如 xxx-s1、xxx-s2）。
--   与 chat_session 表的关联关系：
--       t_session_attachment.conversation_id = chat_session.parent_conversation_id
--
-- 幂等与去重：
--   唯一键 uk_conversation_source_attachment(conversation_id, source_type, image_id)
--   保证「同一会话 + 同一来源 + 同一附件」只存在一行；
--   重复导入 / 重复扫描使用 ON DUPLICATE KEY UPDATE 只更新本地字段，
--   不覆盖 remote_http_url / upload_status / last_error（远程上传结果保留）。
--
-- 枚举说明：
--   source_type     来源类型：0 CHATGPT，1 CLAUDE，2 GEMINI，3 KIMI
--   client_type     使用渠道：0 WEB网页，1 IDE_AGENT，2 APP，3 API
--   attachment_type 附件类型：0 图片，1 音频，2 视频，3 文档，4 其他
--   upload_status   上传状态：0 仅本地，1 上传中，2 已上传，3 失败
--   status          数据状态：1 有效，0 无效（逻辑删除，保留审计，不物理删除）
-- =====================================================================

CREATE TABLE IF NOT EXISTS `t_session_attachment` (
    `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键 ID（自增）',
    `conversation_id` VARCHAR(128) NOT NULL COMMENT '原始导出文件顶层 conversation_id，不受会话切分影响；禁止填写切分后的 session_id',
    `source_type` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '来源类型：0 CHATGPT，1 CLAUDE，2 GEMINI，3 KIMI',
    `client_type` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '使用渠道：0 WEB网页，1 IDE_AGENT，2 APP，3 API',
    `attachment_type` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '附件类型：0 图片，1 音频，2 视频，3 文档，4 其他',
    `image_id` VARCHAR(255) NOT NULL COMMENT '来源平台附件 ID，如 file_xxx（兼容旧列名 image_id，业务含义为通用附件 ID）',
    `source_image_uri` VARCHAR(1024) NULL COMMENT '导出数据中的原始附件地址，如 sediment://file_xxx（兼容旧列名，业务含义为通用附件原始地址）',
    `local_file_path` VARCHAR(1024) NULL COMMENT '本机磁盘绝对路径；文档/源码等导出包未下载的附件可为 NULL',
    `local_http_url` VARCHAR(1024) NULL COMMENT '当前项目运行后提供的本地 HTTP 附件访问地址，如 http://localhost:520/chat-assets/file_xxx',
    `remote_http_url` VARCHAR(1024) NULL COMMENT '远程对象存储提供的 HTTP/HTTPS 附件地址（如腾讯云 COS）；未上传时为 NULL',
    `upload_status` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '上传状态：0 仅本地，1 上传中，2 已上传，3 失败',
    `last_error` VARCHAR(2000) NULL COMMENT '最近一次上传失败原因；上传成功时置 NULL',
    `status` TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '数据状态：1 有效，0 无效（逻辑删除，保留审计）',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（首次写入自动填充）',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间（每次变更自动刷新）',
    PRIMARY KEY (`id`),
    -- 业务唯一键：同一会话 + 同一来源 + 同一附件仅保留一行，附件类型变化不产生重复行
    UNIQUE KEY `uk_conversation_source_attachment` (`conversation_id`, `source_type`, `image_id`),
    -- 按顶层会话查询其全部附件（配合 selectByConversationId）
    KEY `idx_conversation_id` (`conversation_id`),
    -- 按附件类型筛选（图片/音频/视频/文档/其他）
    KEY `idx_attachment_type` (`attachment_type`),
    -- 按上传状态筛选（配合远程上传回写）
    KEY `idx_upload_status` (`upload_status`),
    CONSTRAINT `ck_t_session_attachment_source_type` CHECK (`source_type` IN (0, 1, 2, 3)),
    CONSTRAINT `ck_t_session_attachment_client_type` CHECK (`client_type` IN (0, 1, 2, 3)),
    CONSTRAINT `ck_t_session_attachment_type` CHECK (`attachment_type` IN (0, 1, 2, 3, 4)),
    CONSTRAINT `ck_t_session_attachment_upload_status` CHECK (`upload_status` IN (0, 1, 2, 3))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='会话附件本地文件与远程 HTTP 地址映射表';
