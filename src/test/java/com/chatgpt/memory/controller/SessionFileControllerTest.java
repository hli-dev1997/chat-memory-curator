package com.chatgpt.memory.controller;

import com.chatgpt.memory.mapper.SessionFileMapper;
import com.chatgpt.memory.model.entity.SessionFileDO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SessionFileControllerTest {

    @Test
    void upsertShouldRejectMissingConversationIdOrImageId() {
        final SessionFileMapper mapper = mock(SessionFileMapper.class);
        final SessionFileController controller = new SessionFileController(mapper);

        final ResponseEntity<Map<String, Object>> response = controller.upsert(
                SessionFileDO.builder().conversationId("conv-1").build());

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(mapper, org.mockito.Mockito.never()).upsert(any(SessionFileDO.class));
    }

    @Test
    void upsertShouldFillDefaultsAndDelegateIdempotentRecord() {
        final SessionFileMapper mapper = mock(SessionFileMapper.class);
        when(mapper.upsert(any(SessionFileDO.class))).thenReturn(1);
        final SessionFileController controller = new SessionFileController(mapper);

        final SessionFileDO record = SessionFileDO.builder()
                .conversationId("conv-1")
                .imageId("file-1")
                .build();

        final ResponseEntity<Map<String, Object>> response = controller.upsert(record);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(0, record.getSourceType());
        assertEquals(0, record.getClientType());
        assertEquals(0, record.getAttachmentType());
        assertEquals(0, record.getUploadStatus());
        assertEquals(1, record.getStatus());
        verify(mapper).upsert(record);
    }

    @Test
    void listByConversationIdShouldReturnActiveImages() {
        final SessionFileMapper mapper = mock(SessionFileMapper.class);
        final List<SessionFileDO> images = List.of(SessionFileDO.builder()
                .conversationId("conv-1")
                .imageId("file-1")
                .localHttpUrl("http://localhost:520/chat-assets/file-1")
                .build());
        when(mapper.selectByConversationId("conv-1")).thenReturn(images);
        final SessionFileController controller = new SessionFileController(mapper);

        final ResponseEntity<List<SessionFileDO>> response = controller.listByConversationId("conv-1");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(images, response.getBody());
        verify(mapper).selectByConversationId("conv-1");
    }
}
