package com.chatgpt.memory.common.job;

import com.chatgpt.memory.service.SessionFileScanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 类说明 / Class Description:
 * 中文：应用启动后按附件 Job 开关执行会话附件全量扫描与幂等入库任务。
 * English: Runs the full session-attachment scan and idempotent persistence job after startup when enabled.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SessionFileStartupJob {

    private final SessionFileScanService scanService;

    /** 是否在应用启动后执行独立的附件全量扫描任务。 */
    @Value("${chat.attachment-scan.enabled:true}")
    private boolean enabled;

    /** 启动自动导入开启时由 ChatImportStartupJob 串行触发扫描，本任务必须跳过。 */
    @Value("${chat.import-on-startup.enabled:false}")
    private boolean importStartupEnabled;

    /**
     * 启动后异步执行，避免阻塞 Web 服务启动。
     * 扫描任务只补充本地字段，不覆盖 remote_http_url 和 upload_status。
     */
    @Async
    @EventListener(ApplicationReadyEvent.class)
    public void executeOnStartup() {
        if (!enabled) {
            log.info("[SessionFileStartupJob] 启动附件扫描已关闭");
            return;
        }
        if (importStartupEnabled) {
            log.info("[SessionFileStartupJob] 检测到启动自动导入已开启，本任务跳过；导入成功后由 ChatImportStartupJob 串行触发附件扫描");
            return;
        }
        try {
            log.info("[SessionFileStartupJob] 启动附件全量扫描任务");
            final var result = scanService.scanConfiguredFile();
            scanService.persist(result.getJobId());
            log.info("[SessionFileStartupJob] 启动附件全量扫描任务完成 | jobId={}", result.getJobId());
        } catch (Exception e) {
            log.error("[SessionFileStartupJob] 启动附件全量扫描任务失败", e);
        }
    }
}
