package com.chatgpt.memory.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageBase64UtilTest {

    @Test
    void shouldReadImageFromConfiguredDirectory(@TempDir final Path tempDir) throws IOException {
        final byte[] pngHeader = new byte[] {
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        };
        Files.write(tempDir.resolve("file-test-sanitized.png"), pngHeader);

        final List<String> images = ImageBase64Util.extractBase64ImagesFromDirectory(
                tempDir.toString(), "![图片](/chat-assets/file-test)");

        assertEquals(1, images.size());
        assertTrue(images.get(0).startsWith("data:image/png;base64,"));
    }
}
