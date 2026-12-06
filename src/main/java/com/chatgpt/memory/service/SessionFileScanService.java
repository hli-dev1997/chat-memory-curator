package com.chatgpt.memory.service;

import com.chatgpt.memory.mapper.SessionFileMapper;
import com.chatgpt.memory.common.cache.SessionFileScanCache;
import com.chatgpt.memory.model.ChatConversation;
import com.chatgpt.memory.model.dto.SessionFileScanItem;
import com.chatgpt.memory.model.dto.SessionFileScanResult;
import com.chatgpt.memory.model.entity.SessionFileDO;
import com.chatgpt.memory.parser.ChatExportParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 类说明 / Class Description:
 * 中文：扫描 ChatGPT 导出文件中的全部附件引用，生成可入库的本地附件映射结果。
 * English: Scans all attachment references in an exported ChatGPT file and builds local mappings.
 *
 * <p>本服务只负责扫描和缓存，不直接覆盖正式表中的远程地址。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionFileScanService {

    private static final Pattern ATTACHMENT_PATTERN = Pattern.compile(
            "\\[([^]]*)]\\(/chat-assets/([^\\s)]+)\\)", Pattern.CASE_INSENSITIVE);
    private static final DateTimeFormatter JOB_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ChatExportParser chatExportParser;
    private final SessionFileMapper sessionImageMapper;
    private final SessionFileScanCache scanCache;
    @Value("${chat.export-dir}")
    private String exportDirPath;

    @Value("${server.port:520}")
    private int serverPort;

    @Value("${chat.attachment-scan.source-type:0}")
    private int sourceType;

    @Value("${chat.attachment-scan.client-type:0}")
    private int clientType;

    /** 扫描配置目录下默认 chat.html 文件。 */
    public SessionFileScanResult scanConfiguredFile() {
        return scan(new File(exportDirPath, "chat.html"));
    }

    /**
     * 扫描指定导出文件并缓存结果。
     *
     * @param exportFile ChatGPT 导出 HTML 文件
     * @return 扫描统计结果
     */
    public SessionFileScanResult scan(final File exportFile) {
        if (exportFile == null || !exportFile.isFile()) {
            throw new IllegalArgumentException("导出文件不存在: " + exportFile);
        }

        final String jobId = "file-scan-" + LocalDateTime.now().format(JOB_TIME_FORMATTER)
                + "-" + UUID.randomUUID().toString().substring(0, 8);
        log.info("[SessionFileScan] 开始扫描附件 | jobId={} sourceType={} clientType={} exportFile={}",
                jobId, sourceType, clientType, exportFile.getAbsolutePath());

        // 从导出原始 conversation 直接提取附件，归属键始终使用顶层 conversation_id。
        final List<ChatConversation> conversations;
        try {
            conversations = chatExportParser.parseHtmlFile(exportFile);
        } catch (Exception e) {
            log.error("[SessionFileScan] 解析导出文件失败 | jobId={} exportFile={}",
                    jobId, exportFile.getAbsolutePath(), e);
            throw new IllegalStateException("解析导出文件失败: " + exportFile.getAbsolutePath(), e);
        }
        final Map<String, List<Path>> fileIndex = buildFileIndex(new File(exportDirPath).toPath());
        final Map<String, SessionFileScanItem> uniqueItems = new HashMap<>();
        int totalReferences = 0;

        int conversationCount = 0;
        for (final ChatConversation conversation : conversations) {
            final String conversationId = conversation.getConversationId();
            if (conversationId == null || conversationId.isBlank()) continue;
            conversationCount++;
            if (conversation.getMessages() == null) continue;
            for (final var message : conversation.getMessages()) {
                final Matcher matcher = ATTACHMENT_PATTERN.matcher(message.getContent() == null ? "" : message.getContent());
                while (matcher.find()) {
                totalReferences++;
                final String attachmentLabel = matcher.group(1);
                final String imageId = matcher.group(2);
                final SessionFileScanItem item = buildItem(conversationId, imageId, attachmentLabel, fileIndex);
                // 去重键只使用业务唯一字段，不使用展示标签，避免同一附件因标签变化重复入缓存。
                final String key = buildKey(item.getConversationId(), item.getSourceType(), item.getImageId());
                uniqueItems.putIfAbsent(key, item);
                }
            }
        }

        final List<SessionFileScanItem> items = new ArrayList<>(uniqueItems.values());
        final int localFilesFound = (int) items.stream().filter(SessionFileScanItem::isLocalFileExists).count();
        final int localHttpSuccess = (int) items.stream().filter(SessionFileScanItem::isLocalHttpAccessible).count();
        final SessionFileScanResult result = SessionFileScanResult.builder()
                .jobId(jobId)
                .exportFilePath(exportFile.getAbsolutePath())
                .sourceType(sourceType)
                .clientType(clientType)
                .items(items)
                .sessionCount(conversationCount)
                .totalReferences(totalReferences)
                .uniqueAttachments(items.size())
                .localFilesFound(localFilesFound)
                .localFilesMissing(items.size() - localFilesFound)
                .localHttpSuccess(localHttpSuccess)
                .localHttpFailed(items.size() - localHttpSuccess)
                .createdTime(LocalDateTime.now())
                .expireTime(LocalDateTime.now().plusMinutes(30))
                .build();
        scanCache.put(result);

        log.info("[SessionFileScan] 扫描完成 | jobId={} sessionCount={} totalReferences={} uniqueAttachments={} "
                        + "localFilesFound={} localFilesMissing={} localHttpSuccess={} localHttpFailed={}",
                result.getJobId(), result.getSessionCount(), result.getTotalReferences(), result.getUniqueAttachments(),
                result.getLocalFilesFound(), result.getLocalFilesMissing(), result.getLocalHttpSuccess(),
                result.getLocalHttpFailed());
        return result;
    }

    /**
     * 将缓存扫描结果与正式表对比并写入新增/本地字段。
     * 远程地址、上传状态和错误信息由 Mapper 显式保留。
     */
    public Map<String, Object> persist(final String jobId) {
        final SessionFileScanResult result = scanCache.get(jobId);
        if (result == null) {
            throw new IllegalArgumentException("扫描结果不存在或已过期: " + jobId);
        }
        final List<SessionFileDO> existing = sessionImageMapper.selectAllActive();
        final Set<String> existingKeys = new HashSet<>();
        int remotePreserved = 0;
        for (final SessionFileDO item : existing) {
            existingKeys.add(buildKey(item.getConversationId(), item.getSourceType(), item.getImageId()));
            if (item.getRemoteHttpUrl() != null && !item.getRemoteHttpUrl().isBlank()) {
                remotePreserved++;
            }
        }

        int inserted = 0;
        int skipped = 0;
        int localUpdated = 0;
        for (final SessionFileScanItem item : result.getItems()) {
            final String key = buildKey(item.getConversationId(), item.getSourceType(), item.getImageId());
            if (existingKeys.contains(key)) {
                skipped++;
                localUpdated += sessionImageMapper.upsertLocalMetadata(toEntity(item));
            } else {
                inserted += sessionImageMapper.upsertLocalMetadata(toEntity(item));
                existingKeys.add(key);
            }
        }

        log.info("[SessionFilePersist] 附件映射写入完成 | jobId={} existingCount={} newCount={} skippedCount={} "
                        + "localUpdatedCount={} remotePreservedCount={}",
                jobId, existing.size(), inserted, skipped, localUpdated, remotePreserved);
        return Map.of("jobId", jobId, "newCount", inserted, "skippedCount", skipped,
                "localUpdatedCount", localUpdated, "remotePreservedCount", remotePreserved);
    }

    private SessionFileScanItem buildItem(final String conversationId, final String imageId,
                                           final String attachmentLabel,
                                           final Map<String, List<Path>> fileIndex) {
        Path file = fileIndex.getOrDefault(imageId, List.of()).stream().findFirst().orElse(null);
        if (file == null) {
            file = fileIndex.getOrDefault("__ALL_FILES__", List.of()).stream()
                    .filter(path -> path.getFileName().toString().regionMatches(
                            true, 0, imageId, 0, imageId.length()))
                    .sorted(Comparator.comparing(Path::toString))
                    .findFirst()
                    .orElse(null);
        }
        final String localFilePath = file == null ? null : file.toAbsolutePath().toString();
        final String localHttpUrl = "http://localhost:" + serverPort + "/chat-assets/" + imageId;
        return SessionFileScanItem.builder()
                .conversationId(conversationId)
                .sourceType(sourceType)
                .clientType(clientType)
                .attachmentType(toAttachmentType(attachmentLabel, file))
                .imageId(imageId)
                .sourceImageUri("/chat-assets/" + imageId)
                .localFilePath(localFilePath)
                .localHttpUrl(localHttpUrl)
                .localFileExists(file != null)
                .localHttpAccessible(file != null && checkHttp(localHttpUrl))
                .build();
    }

    /** 根据解析器标签和本地文件扩展名映射为 TINYINT 附件类型。 */
    private int toAttachmentType(final String label, final Path file) {
        final String value = label == null ? "" : label.toLowerCase();
        if (value.contains("图片") || value.contains("image")) return 0;
        if (value.contains("音频") || value.contains("audio")) return 1;
        if (value.contains("视频") || value.contains("video")) return 2;
        if (value.contains("文档") || value.contains("document")) return 3;
        if (file != null) {
            final String name = file.getFileName().toString().toLowerCase();
            if (name.matches(".*\\.(png|jpe?g|webp|gif|bmp|svg|tiff?)$")) return 0;
            if (name.matches(".*\\.(wav|mp3|m4a|aac|flac|ogg)$")) return 1;
            if (name.matches(".*\\.(mp4|mov|avi|mkv|webm)$")) return 2;
            if (name.matches(".*\\.(pdf|docx?|xlsx?|pptx?|txt|md|yaml|yml|html)$")) return 3;
        }
        return 4;
    }

    private Map<String, List<Path>> buildFileIndex(final Path root) {
        final Map<String, List<Path>> index = new HashMap<>();
        final List<Path> allFiles = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(root)) {
            stream.filter(Files::isRegularFile).forEach(path -> {
                allFiles.add(path);
                final String name = path.getFileName().toString();
                index.computeIfAbsent(name, ignored -> new ArrayList<>()).add(path);
                final int suffixIndex = name.indexOf("-sanitized.");
                if (suffixIndex > 0) {
                    index.computeIfAbsent(name.substring(0, suffixIndex), ignored -> new ArrayList<>()).add(path);
                }
            });
        } catch (Exception e) {
            log.error("[SessionFileScan] 构建本地附件索引失败 | root={}", root, e);
        }
        index.values().forEach(paths -> paths.sort(Comparator.comparing(Path::toString)));
        index.put("__ALL_FILES__", allFiles);
        return index;
    }

    private boolean checkHttp(final String url) {
        try {
            final HttpURLConnection connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
            connection.setRequestMethod("HEAD");
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(3000);
            final int code = connection.getResponseCode();
            return code >= 200 && code < 400;
        } catch (Exception e) {
            log.debug("[SessionFileScan] 本地 HTTP 地址不可访问 | url={}", url, e);
            return false;
        }
    }

    private SessionFileDO toEntity(final SessionFileScanItem item) {
        return SessionFileDO.builder()
                .conversationId(item.getConversationId())
                .sourceType(item.getSourceType())
                .clientType(item.getClientType())
                .attachmentType(item.getAttachmentType())
                .imageId(item.getImageId())
                .sourceImageUri(item.getSourceImageUri())
                .localFilePath(item.getLocalFilePath())
                .localHttpUrl(item.getLocalHttpUrl())
                .build();
    }

    private String buildKey(final String conversationId, final Integer source, final String imageId) {
        // 附件类型是可修正属性，不能参与业务唯一键，否则类型变化会产生重复行。
        return conversationId + "|" + source + "|" + imageId;
    }
}
