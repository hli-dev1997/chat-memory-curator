package com.chatgpt.memory.common.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 个人知识库会话一级类别枚举
 * <p>
 * 以 chat_session 表的一行（一个 session_id 对应的完整逻辑会话切片）为最小判定单位，
 * 对会话内容做顶层领域归类，写入 session_knowledge_decision.category 字段。
 * </p>
 * <p>
 * 设计原则：顶层大类保持"少、正交、闭合"，细粒度靠 {@link KnowledgeSubCategoryEnum}
 * 二级子类与 tags 自由标签承载，便于向量库检索时做 category 精确过滤。
 * <ul>
 *   <li>TECH：技术知识（程序员最大头，二级子类拆得最细）</li>
 *   <li>WORK：工作事务</li>
 *   <li>LEARNING：学习成长</li>
 *   <li>LIFE：生活日常</li>
 *   <li>EMOTION：情感人际</li>
 *   <li>IDEA：灵感创意</li>
 *   <li>OTHER：其他 / 待归类（兜底，定期人工回捞）</li>
 * </ul>
 * </p>
 *
 * @author Antigravity
 */
@Getter
public enum KnowledgeCategoryEnum {

    /**
     * 技术知识：编程语言、框架、架构、数据库、中间件、排错、算法、工具链
     */
    TECH("TECH", "技术知识", "编程/框架/架构/排错/中间件/算法/工具链，程序员最高频"),

    /**
     * 工作事务：项目推进、需求、流程规范、职场沟通、职业规划
     */
    WORK("WORK", "工作事务", "项目、需求、流程规范、职场沟通、职业发展"),

    /**
     * 学习成长：系统性学习、读书/课程笔记、非技术技能
     */
    LEARNING("LEARNING", "学习成长", "系统性学习、读书课程笔记、英语/表达等软技能"),

    /**
     * 生活日常：健康、理财、购物、出行、饮食
     */
    LIFE("LIFE", "生活日常", "健康、理财、购物、出行、饮食、家务"),

    /**
     * 情感人际：情绪记录、亲密关系、人际沟通、自我觉察
     */
    EMOTION("EMOTION", "情感人际", "情绪记录、亲密关系、人际沟通、自我觉察"),

    /**
     * 灵感创意：想法、点子、创作、副业构思
     */
    IDEA("IDEA", "灵感创意", "想法、点子、创作、副业与产品构思"),

    /**
     * 其他 / 待归类：无法归入上述大类的兜底项
     */
    OTHER("OTHER", "其他/待归类", "兜底项，定期人工回捞再归类");

    /**
     * 枚举编码，与数据库 category 字段值保持一致
     */
    private final String code;

    /**
     * 中文名称（简短）
     */
    private final String name;

    /**
     * 中文描述说明（判类时可作为 LLM prompt 的类别释义）
     */
    private final String description;

    KnowledgeCategoryEnum(String code, String name, String description) {
        this.code = code;
        this.name = name;
        this.description = description;
    }

    /**
     * 按编码查找枚举，未命中返回 OTHER 兜底（LLM 可能返回越界值，避免入库报错）。
     *
     * @param code 类别编码
     * @return 匹配的枚举，未命中返回 {@link #OTHER}
     */
    public static KnowledgeCategoryEnum fromCode(String code) {
        return Arrays.stream(values())
                .filter(e -> e.code.equalsIgnoreCase(code))
                .findFirst()
                .orElse(OTHER);
    }
}
