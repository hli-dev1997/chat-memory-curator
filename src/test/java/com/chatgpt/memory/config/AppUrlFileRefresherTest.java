package com.chatgpt.memory.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link AppUrlFileRefresher} 单元测试
 *
 * @author Antigravity
 */
class AppUrlFileRefresherTest {

    /**
     * 验证生成的可访问页面地址清单包含静态页面标题注释与接口文档地址
     */
    @Test
    void buildFileContentShouldIncludeStaticPagesAndApiDocs() {
        AppUrlFileRefresher refresher = new AppUrlFileRefresher();
        String content = refresher.buildFileContent("http://localhost:520");

        assertTrue(content.contains("# L2 大模型精排裁决审计工作台 - 护眼视角"));
        assertTrue(content.contains("http://localhost:520/l2-audit-visualizer.html"));
        assertTrue(content.contains("# ChatGPT 记忆切分 BGE 向量全量单流连续极速复核工作台"));
        assertTrue(content.contains("http://localhost:520/segmentation-visualizer.html"));
        assertTrue(content.contains("http://localhost:520/doc.html"));
        assertTrue(content.contains("http://localhost:520/swagger-ui/index.html"));
    }
}
