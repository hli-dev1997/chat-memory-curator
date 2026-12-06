package com.chatgpt.memory.common.job;

import com.chatgpt.memory.model.dto.SessionFileScanResult;
import com.chatgpt.memory.service.ChatImportFacadeService;
import com.chatgpt.memory.service.SessionFileScanService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.nio.file.Files;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StartupImportAndFileJobTest {

    @Test
    void importStartupJobShouldImportThenScanAndPersistInOrder() throws Exception {
        final ChatImportFacadeService importService = mock(ChatImportFacadeService.class);
        final SessionFileScanService scanService = mock(SessionFileScanService.class);
        final SessionFileScanResult result = SessionFileScanResult.builder().jobId("scan-1").build();
        when(scanService.scanConfiguredFile()).thenReturn(result);

        final File exportFile = Files.createTempDirectory("chat-import-job-test")
                .resolve("chat.html").toFile();
        org.junit.jupiter.api.Assertions.assertTrue(exportFile.createNewFile());

        final ChatImportStartupJob job = new ChatImportStartupJob(importService, scanService);
        ReflectionTestUtils.setField(job, "enabled", true);
        ReflectionTestUtils.setField(job, "attachmentScanEnabled", true);
        ReflectionTestUtils.setField(job, "exportDirPath", exportFile.getParent());
        ReflectionTestUtils.setField(job, "userId", "EMP001");
        ReflectionTestUtils.setField(job, "source", "CHATGPT");
        ReflectionTestUtils.setField(job, "platform", "WEB");

        job.executeOnStartup();

        verify(importService).importHtmlToDatabase(
                eq(exportFile), eq("EMP001"), eq("CHATGPT"), eq("WEB"));
        verify(scanService).scanConfiguredFile();
        verify(scanService).persist("scan-1");
    }

    @Test
    void imageStartupJobShouldSkipWhenImportStartupIsEnabled() {
        final SessionFileScanService scanService = mock(SessionFileScanService.class);
        final SessionFileStartupJob job = new SessionFileStartupJob(scanService);
        ReflectionTestUtils.setField(job, "enabled", true);
        ReflectionTestUtils.setField(job, "importStartupEnabled", true);

        job.executeOnStartup();

        verifyNoInteractions(scanService);
    }

    @Test
    void importStartupJobShouldNotScanWhenImageScanIsDisabled() throws Exception {
        final ChatImportFacadeService importService = mock(ChatImportFacadeService.class);
        final SessionFileScanService scanService = mock(SessionFileScanService.class);
        final File exportFile = Files.createTempDirectory("chat-import-no-image-test")
                .resolve("chat.html").toFile();
        org.junit.jupiter.api.Assertions.assertTrue(exportFile.createNewFile());

        final ChatImportStartupJob job = new ChatImportStartupJob(importService, scanService);
        ReflectionTestUtils.setField(job, "enabled", true);
        ReflectionTestUtils.setField(job, "attachmentScanEnabled", false);
        ReflectionTestUtils.setField(job, "exportDirPath", exportFile.getParent());
        ReflectionTestUtils.setField(job, "userId", "EMP001");
        ReflectionTestUtils.setField(job, "source", "CHATGPT");
        ReflectionTestUtils.setField(job, "platform", "WEB");

        job.executeOnStartup();

        verify(importService).importHtmlToDatabase(
                eq(exportFile), eq("EMP001"), eq("CHATGPT"), eq("WEB"));
        verifyNoInteractions(scanService);
    }
}
