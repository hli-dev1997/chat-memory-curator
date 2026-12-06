package com.chatgpt.memory.common.job;

import com.chatgpt.memory.model.dto.SessionFileScanResult;
import com.chatgpt.memory.service.ChatImportFacadeService;
import com.chatgpt.memory.service.SessionFileScanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.io.File;

/**
 * 类说明 / Class Description:
 * 中文：应用启动后按配置重新导入指定 ChatGPT 导出文件；仅当附件 Job 开关开启时，才在导入成功后串行执行附件扫描。
 * English: Re-imports the configured ChatGPT export after startup and runs the attachment scan after import only when enabled.
 *
 * <p>设计约束 / Design Constraint:</p>
 * <p>
 * 中文：导入任务开启时，{@link SessionFileStartupJob} 会主动跳过，避免导入与附件扫描并发读取旧数据。
 * English: When import-on-startup is enabled, {@link SessionFileStartupJob} skips itself to avoid concurrent attachment scanning of stale data.
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatImportStartupJob {

    private final ChatImportFacadeService importService;
    private final SessionFileScanService scanService;

    /** 是否在应用启动后自动重新导入配置目录下的 chat.html。 */
    @Value("${chat.import-on-startup.enabled:false}")
    private boolean enabled;

    /** 附件扫描及附件映射入库总开关，导入后扫描同样必须受此开关控制。 */
    @Value("${chat.attachment-scan.enabled:true}")
    private boolean attachmentScanEnabled;

    /** ChatGPT 导出文件所在目录，任务固定读取该目录下的 chat.html。 */
    @Value("${chat.export-dir}")
    private String exportDirPath;

    /** 导入记录所属用户。 */
    @Value("${chat.user-id:EMP001}")
    private String userId;

    /** 导入数据来源类型。 */
    @Value("${chat.source:CHATGPT}")
    private String source;

    /** 导入数据所属客户端平台。 */
    @Value("${chat.platform:WEB}")
    private String platform;

    /**
     * 启动后异步执行原始文件导入；导入完成后按附件 Job 开关决定是否扫描并写入附件映射。
     */
    @Async
    @EventListener(ApplicationReadyEvent.class)
    public void executeOnStartup() {
        if (!enabled) {
            log.info("[ChatImportStartupJob] 启动自动导入已关闭");
            return;
        }
        final File exportFile = new File(exportDirPath, "chat.html");
        if (!exportFile.isFile()) {
            log.error("[ChatImportStartupJob] 启动自动导入失败，导出文件不存在 | exportFile={}", exportFile.getAbsolutePath());
            return;
        }
        try {
            log.info("[ChatImportStartupJob] 启动自动导入任务 | exportFile={} userId={} source={} platform={}", exportFile.getAbsolutePath(), userId, source, platform);
            final int importedCount = importService.importHtmlToDatabase(exportFile, userId, source, platform);
            if (!attachmentScanEnabled) {
                log.info("[ChatImportStartupJob] 导入完成，附件扫描已关闭，跳过扫描及附件映射入库 | importedSessionCount={}", importedCount);
                return;
            }
            log.info("[ChatImportStartupJob] 导入完成，开始附件全量扫描 | importedSessionCount={}", importedCount);
            final SessionFileScanResult scanResult = scanService.scanConfiguredFile();
            scanService.persist(scanResult.getJobId());
            log.info("[ChatImportStartupJob] 导入后附件全量扫描完成 | jobId={} importedSessionCount={}", scanResult.getJobId(), importedCount);
        } catch (Exception e) {
            log.error("[ChatImportStartupJob] 启动自动导入或导入后附件扫描失败 | exportFile={}", exportFile.getAbsolutePath(), e);
        }
    }
}
