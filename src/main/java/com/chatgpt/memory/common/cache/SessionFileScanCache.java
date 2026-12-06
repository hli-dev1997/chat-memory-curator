package com.chatgpt.memory.common.cache;

import com.chatgpt.memory.model.dto.SessionFileScanResult;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 类说明 / Class Description:
 * 中文：会话附件扫描结果的进程内短期缓存。
 * English: Short-lived in-process cache for session-attachment scan results.
 *
 * <p>扫描缓存不是正式业务数据；正式映射必须写入 t_session_attachment。</p>
 */
@Component
public class SessionFileScanCache {

    private final ConcurrentHashMap<String, SessionFileScanResult> cache = new ConcurrentHashMap<>();

    public void put(final SessionFileScanResult result) {
        cache.put(result.getJobId(), result);
    }

    public SessionFileScanResult get(final String jobId) {
        final SessionFileScanResult result = cache.get(jobId);
        if (result == null) {
            return null;
        }
        if (LocalDateTime.now().isAfter(result.getExpireTime())) {
            cache.remove(jobId);
            return null;
        }
        return result;
    }

    public void remove(final String jobId) {
        cache.remove(jobId);
    }
}
