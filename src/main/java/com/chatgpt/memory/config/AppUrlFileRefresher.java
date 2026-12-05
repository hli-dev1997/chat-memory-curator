package com.chatgpt.memory.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 应用启动完成后自动刷新 {@code src/main/resources/app-urls.txt} 中的可访问页面地址，
 * 方便开发者随时查看最新端口和页面说明。
 *
 * @author Antigravity
 */
@Slf4j
@Component
public class AppUrlFileRefresher implements ApplicationListener<WebServerInitializedEvent> {

    /**
     * 输出地址清单文件的相对路径
     */
    private static final Path OUTPUT_FILE_PATH = Paths.get("src", "main", "resources", "app-urls.txt");

    /**
     * 静态页面目录相对路径
     */
    private static final Path STATIC_DIR_PATH = Paths.get("src", "main", "resources", "static");

    /**
     * HTML 文件后缀
     */
    private static final String HTML_EXTENSION = ".html";

    /**
     * 默认访问主机名
     */
    private static final String DEFAULT_HOST = "http://localhost:";

    /**
     * 根路径常量
     */
    private static final String SLASH = "/";

    /**
     * 提取 HTML title 标签内容的预编译正则
     */
    private static final Pattern TITLE_PATTERN =
            Pattern.compile("<title>(.*?)</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /**
     * 刷新时间格式化器
     */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 监听 Web 容器初始化完成事件，获取实际监听端口并刷新地址清单文件。
     *
     * @param event Web 容器初始化完成事件
     */
    @Override
    public void onApplicationEvent(final WebServerInitializedEvent event) {
        Path resourcesDir = OUTPUT_FILE_PATH.getParent();
        if (resourcesDir == null || !Files.isDirectory(resourcesDir)) {
            log.debug("Skip refreshing app-urls.txt because directory {} does not exist.", resourcesDir);
            return;
        }

        int port = event.getWebServer().getPort();
        if (port <= 0) {
            return;
        }

        Environment environment = event.getApplicationContext().getEnvironment();
        String contextPath = normalizeContextPath(environment.getProperty("server.servlet.context-path", ""));
        String baseUrl = DEFAULT_HOST + port + contextPath;
        String content = buildFileContent(baseUrl);

        try {
            Files.writeString(OUTPUT_FILE_PATH, content, StandardCharsets.UTF_8);
            log.info("Refreshed application access URLs in {}", OUTPUT_FILE_PATH.toAbsolutePath());
        } catch (IOException e) {
            log.warn("Failed to write application access URLs to {}", OUTPUT_FILE_PATH, e);
        }
    }

    /**
     * 构建写入文件的完整文本内容。
     *
     * @param baseUrl 基础访问前缀（含协议、主机、端口与 context-path）
     * @return 格式化后的地址清单文本
     */
    String buildFileContent(final String baseUrl) {
        StringBuilder sb = new StringBuilder(512);
        sb.append("# 项目启动后可访问页面地址清单（每次应用启动时自动刷新）").append(System.lineSeparator());
        sb.append("# 最后刷新时间: ").append(LocalDateTime.now().format(TIME_FORMATTER)).append(System.lineSeparator());
        sb.append(System.lineSeparator());

        List<Path> htmlFiles = listStaticHtmlFiles();
        for (Path htmlFile : htmlFiles) {
            String fileName = htmlFile.getFileName().toString();
            String description = extractTitle(htmlFile);
            sb.append("# ").append(description).append(System.lineSeparator());
            sb.append(baseUrl).append(SLASH).append(fileName).append(System.lineSeparator());
            sb.append(System.lineSeparator());
        }

        sb.append("# Knife4j 接口文档页面（Swagger 增强 UI）").append(System.lineSeparator());
        sb.append(baseUrl).append("/doc.html").append(System.lineSeparator());
        sb.append(System.lineSeparator());
        sb.append("# Swagger UI 原生接口文档页面").append(System.lineSeparator());
        sb.append(baseUrl).append("/swagger-ui/index.html").append(System.lineSeparator());

        return sb.toString();
    }

    /**
     * 扫描静态资源目录下的所有 HTML 页面文件并按文件名排序。
     *
     * @return 排序后的 HTML 文件路径列表
     */
    private List<Path> listStaticHtmlFiles() {
        List<Path> result = new ArrayList<>(8);
        if (!Files.isDirectory(STATIC_DIR_PATH)) {
            return result;
        }
        try (Stream<Path> stream = Files.list(STATIC_DIR_PATH)) {
            stream.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase().endsWith(HTML_EXTENSION))
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .forEach(result::add);
        } catch (IOException e) {
            log.warn("Failed to scan static HTML files under {}", STATIC_DIR_PATH, e);
        }
        return result;
    }

    /**
     * 从 HTML 文件中提取 {@code <title>} 作为页面说明，提取失败时回退为文件名。
     *
     * @param htmlFile HTML 文件路径
     * @return 页面说明文本
     */
    private String extractTitle(final Path htmlFile) {
        String fileName = htmlFile.getFileName().toString();
        try {
            String html = Files.readString(htmlFile, StandardCharsets.UTF_8);
            Matcher matcher = TITLE_PATTERN.matcher(html);
            if (matcher.find()) {
                String title = matcher.group(1).trim();
                if (!title.isEmpty()) {
                    return title;
                }
            }
        } catch (IOException e) {
            log.warn("Failed to read title from {}", htmlFile, e);
        }
        return "静态页面: " + fileName;
    }

    /**
     * 规范化 servlet context-path，确保非空时以 {@code /} 开头且不以 {@code /} 结尾。
     *
     * @param rawContextPath 原始配置值
     * @return 规范化后的 context-path
     */
    private String normalizeContextPath(final String rawContextPath) {
        if (rawContextPath == null) {
            return "";
        }
        String trimmed = rawContextPath.trim();
        if (trimmed.isEmpty() || SLASH.equals(trimmed)) {
            return "";
        }
        String normalized = trimmed.startsWith(SLASH) ? trimmed : SLASH + trimmed;
        if (normalized.endsWith(SLASH)) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
