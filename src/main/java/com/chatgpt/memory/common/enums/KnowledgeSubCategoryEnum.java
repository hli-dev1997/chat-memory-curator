package com.chatgpt.memory.common.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 个人知识库会话二级子类枚举
 * <p>
 * 挂在 {@link KnowledgeCategoryEnum} 一级大类之下，对会话做更细粒度的领域归类，
 * 写入 session_knowledge_decision.sub_category 字段。比 tags 更稳定（闭合枚举、可索引过滤），
 * 比一级 category 更精细。TECH 大类下拆得最细，契合 Java 程序员的高频主题。
 * </p>
 * <p>
 * 更零碎、更长尾的信息（如具体技术名 "mysql"、"spring-boot"）不进此枚举，由 tags 自由标签承载。
 * </p>
 *
 * @author Antigravity
 */
@Getter
public enum KnowledgeSubCategoryEnum {

    // ===================== TECH 技术知识（程序员最高频，拆最细） =====================
    TECH_LANGUAGE(KnowledgeCategoryEnum.TECH, "TECH_LANGUAGE", "编程语言", "语言语法、特性、语言层面最佳实践（Java/JS/Go 等）"),
    TECH_FRAMEWORK(KnowledgeCategoryEnum.TECH, "TECH_FRAMEWORK", "框架类库", "Spring/MyBatis/React 等框架与类库用法"),
    TECH_ARCHITECTURE(KnowledgeCategoryEnum.TECH, "TECH_ARCHITECTURE", "架构设计", "系统设计、分布式、微服务、设计模式、技术选型"),
    TECH_DATABASE(KnowledgeCategoryEnum.TECH, "TECH_DATABASE", "数据库", "MySQL/Redis/向量库，SQL、索引、调优、数据建模"),
    TECH_MIDDLEWARE(KnowledgeCategoryEnum.TECH, "TECH_MIDDLEWARE", "中间件运维", "MQ/网关/容器/K8s/部署运维/监控"),
    TECH_DEBUG(KnowledgeCategoryEnum.TECH, "TECH_DEBUG", "排错调优", "报错定位、性能调优、线上问题复盘（高复用价值）"),
    TECH_ALGORITHM(KnowledgeCategoryEnum.TECH, "TECH_ALGORITHM", "算法数据结构", "算法题、数据结构、复杂度分析"),
    TECH_AI(KnowledgeCategoryEnum.TECH, "TECH_AI", "AI/大模型", "LLM、RAG、Embedding、Prompt、向量检索"),
    TECH_TOOL(KnowledgeCategoryEnum.TECH, "TECH_TOOL", "工具效率", "Git/IDE/Shell/CLI 等开发工具与效率技巧"),

    // ===================== WORK 工作事务 =====================
    WORK_PROJECT(KnowledgeCategoryEnum.WORK, "WORK_PROJECT", "项目需求", "需求分析、项目推进、排期、方案评审"),
    WORK_PROCESS(KnowledgeCategoryEnum.WORK, "WORK_PROCESS", "流程规范", "研发规范、发布流程、协作约定"),
    WORK_COMMUNICATION(KnowledgeCategoryEnum.WORK, "WORK_COMMUNICATION", "职场沟通", "汇报、沟通、团队协作"),
    WORK_CAREER(KnowledgeCategoryEnum.WORK, "WORK_CAREER", "职业发展", "职业规划、面试、晋升、绩效"),

    // ===================== LEARNING 学习成长 =====================
    LEARNING_READING(KnowledgeCategoryEnum.LEARNING, "LEARNING_READING", "读书课程", "读书笔记、课程学习、知识梳理"),
    LEARNING_SKILL(KnowledgeCategoryEnum.LEARNING, "LEARNING_SKILL", "软技能", "英语、写作、表达、思维方法等非技术技能"),

    // ===================== LIFE 生活日常 =====================
    LIFE_HEALTH(KnowledgeCategoryEnum.LIFE, "LIFE_HEALTH", "健康养生", "身体健康、运动、饮食、作息"),
    LIFE_FINANCE(KnowledgeCategoryEnum.LIFE, "LIFE_FINANCE", "理财消费", "理财、投资、购物、消费决策"),
    LIFE_DAILY(KnowledgeCategoryEnum.LIFE, "LIFE_DAILY", "日常杂务", "出行、家务、证件办理等生活事务"),

    // ===================== EMOTION 情感人际 =====================
    EMOTION_SELF(KnowledgeCategoryEnum.EMOTION, "EMOTION_SELF", "情绪自我", "情绪记录、压力、自我觉察与复盘"),
    EMOTION_RELATION(KnowledgeCategoryEnum.EMOTION, "EMOTION_RELATION", "人际关系", "亲密关系、家庭、朋友、人际处理"),

    // ===================== IDEA 灵感创意 =====================
    IDEA_PRODUCT(KnowledgeCategoryEnum.IDEA, "IDEA_PRODUCT", "产品构思", "产品点子、功能设想、副业构思"),
    IDEA_CREATIVE(KnowledgeCategoryEnum.IDEA, "IDEA_CREATIVE", "创作灵感", "写作、内容、设计等创意灵感"),

    // ===================== OTHER 兜底 =====================
    OTHER_UNCATEGORIZED(KnowledgeCategoryEnum.OTHER, "OTHER_UNCATEGORIZED", "待归类", "无法归入已有子类的兜底项");

    /**
     * 所属一级大类
     */
    private final KnowledgeCategoryEnum parent;

    /**
     * 枚举编码，与数据库 sub_category 字段值保持一致
     */
    private final String code;

    /**
     * 中文名称（简短）
     */
    private final String name;

    /**
     * 中文描述说明
     */
    private final String description;

    KnowledgeSubCategoryEnum(KnowledgeCategoryEnum parent, String code, String name, String description) {
        this.parent = parent;
        this.code = code;
        this.name = name;
        this.description = description;
    }

    /**
     * 按编码查找子类，未命中返回兜底 {@link #OTHER_UNCATEGORIZED}。
     *
     * @param code 子类编码
     * @return 匹配的枚举，未命中返回兜底项
     */
    public static KnowledgeSubCategoryEnum fromCode(String code) {
        return Arrays.stream(values())
                .filter(e -> e.code.equalsIgnoreCase(code))
                .findFirst()
                .orElse(OTHER_UNCATEGORIZED);
    }

    /**
     * 列出某一级大类下的全部子类（用于构造 LLM 判类 prompt 的候选项清单）。
     *
     * @param parent 一级大类
     * @return 该大类下的子类列表
     */
    public static List<KnowledgeSubCategoryEnum> listByParent(KnowledgeCategoryEnum parent) {
        return Arrays.stream(values())
                .filter(e -> e.parent == parent)
                .collect(Collectors.toList());
    }
}
