-- ====================================================================================
-- 会话知识价值与分类决策表 DDL 脚本
-- 目标数据库: chat_memory_curator
-- 设计目的:
--   延续本项目"决策过程 / 决策产物解耦"的架构约定（对齐 session_boundary_pair）：
--   - chat_session           = 切分【产物】，一行 = 一个完整逻辑会话切片（session_id 唯一），不应被反复改写
--   - session_boundary_pair  = 切分【过程】（L1 向量 + L2 千问裁决）
--   - session_knowledge_decision = 知识【判定过程】（分类 + 价值评分 + 入库追踪）  ← 本表
--   以 chat_session.session_id 为最小判定单位，1:1 关联，不污染产物表，支持断点续跑。
-- 结合《阿里巴巴 Java 开发手册（黄山版）》规约设计：
--   - 表名小写单数、字段下划线风格；id / create_time / update_time 必备三字段
--   - 禁止外键，逻辑关联通过 session_id 在应用层维护
--   - 0-100 的分值采用 tinyint unsigned；是否标志位采用 tinyint unsigned（1是/0否）
-- category 取值对应 KnowledgeCategoryEnum；sub_category 取值对应 KnowledgeSubCategoryEnum
-- ====================================================================================

CREATE TABLE IF NOT EXISTS `session_knowledge_decision` (
  `id`                     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键 ID',
  `session_id`             VARCHAR(128) NOT NULL COMMENT '关联 chat_session.session_id（1:1，完整会话最小判定单位）',
  `parent_conversation_id` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '所属原始对话 ID（便于按父对话聚合）',

  -- ① 会话类别判定（对应 KnowledgeCategoryEnum / KnowledgeSubCategoryEnum）
  `category`               VARCHAR(32)  NOT NULL DEFAULT 'OTHER' COMMENT '一级类别（TECH/WORK/LEARNING/LIFE/EMOTION/IDEA/OTHER）',
  `sub_category`           VARCHAR(32)  DEFAULT NULL COMMENT '二级子类（如 TECH_DATABASE / WORK_PROJECT，见 KnowledgeSubCategoryEnum）',
  `tags`                   JSON         DEFAULT NULL COMMENT '细粒度标签数组（如 ["mysql","分页","慢查询"]）',
  `category_confidence`    TINYINT UNSIGNED DEFAULT NULL COMMENT '类别判定置信度 0-100',
  `category_reason`        VARCHAR(512) DEFAULT NULL COMMENT '【判断原因1】判别会话类别的依据（一句话）',

  -- ② 是否入知识库 + 知识价值判定
  `should_store`           TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否值得入个人知识库（1是/0否）',
  `value_score`            TINYINT UNSIGNED DEFAULT NULL COMMENT '【判断分数】知识价值综合分 0-100（由 value_dimensions 各维度加权得出）',
  `value_dimensions`       JSON         DEFAULT NULL COMMENT '【价值多维明细】各维度 0-100 评分 + 一句话理由，如 {"reusability":{"score":90,"reason":"..."},"generality":{...},"density":{...},"durability":{...}}；维度可扩展',
  `value_reason`           VARCHAR(512) DEFAULT NULL COMMENT '【判断原因2】是否有入库价值的一句话总结（综合各维度的结论）',

  -- ③ 向量库落库追踪
  `embedding_status`       VARCHAR(16)  NOT NULL DEFAULT 'NONE' COMMENT '向量化状态（NONE 未向量化 / EMBEDDED 已入向量库 / FAILED 失败）',
  `vector_id`              VARCHAR(128) DEFAULT NULL COMMENT '向量库中该片段的 point id / 主键',

  -- ④ 判定过程留痕 + 幂等断点续跑（对齐 session_boundary_pair.process_status）
  `judge_model`            VARCHAR(64)  DEFAULT NULL COMMENT '做出判定的大模型名称（如 qwen3.6-flash）',
  `process_status`         VARCHAR(32)  NOT NULL DEFAULT 'PENDING' COMMENT '处理状态（PENDING 待判定 / DONE 已完成 / NEED_MANUAL_REVIEW 需人工复核）',
  `status`                 TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '记录有效性标志（1 有效-默认 / 0 无效-逻辑删除）',
  `create_time`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间（阿里规约必备）',
  `update_time`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录更新时间（阿里规约必备）',

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_session_id` (`session_id`) COMMENT '一个完整会话切片一条判定记录',
  KEY `idx_parent_conv_id` (`parent_conversation_id`) COMMENT '按原始对话聚合',
  KEY `idx_category` (`category`) COMMENT '按类别过滤',
  KEY `idx_process_status` (`process_status`) COMMENT '断点续跑：只扫 PENDING',
  KEY `idx_store_score` (`should_store`, `value_score`) COMMENT '高价值待入库片段快速捞取'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='会话知识价值与分类决策表（分类 + 价值评分 + 入库追踪，1:1 关联 chat_session，支持断点续跑）';
