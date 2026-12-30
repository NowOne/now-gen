package com.nowone.share.inter.impl;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.share.inter.ShareSolidCacheInterService;
import com.nowone.share.service.ShareSolidCacheService;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service("defaultShareSolidCacheInterService")
public class DefaultShareSolidCacheInterService implements ShareSolidCacheInterService {

    protected final ShareSolidCacheService service;

    public DefaultShareSolidCacheInterService(ShareSolidCacheService service) {
        this.service = service;
    }

    @Override
    public <T> Optional<T> get(String key, Class<T> clazz) {
        if (isInvalidKey(key) || clazz == null) return Optional.empty();

        final String value;
        try {
            value = service.getValueByKey(key);
        } catch (Exception e) {
            logFailure("read", e);
            return Optional.empty();
        }

        if (value == null) {
            log.debug("L2 cache miss");
            return Optional.empty();
        }

        // 3) deserialize + warm L1
        try {

            T parsed = (clazz == String.class) ? clazz.cast(value) : JsonUtil.stringToObject(value, clazz);

            return Optional.ofNullable(parsed);
        } catch (Exception e) {
            logFailure("deserialization", e);
            return Optional.empty();
        }
    }

    @Override
    public void put(String key, Object obj) {
        put(key, obj, null, null);
    }

    @Override
    public void put(String key, Object obj, Long solidTtlMillis) {
        put(key, obj, solidTtlMillis, null);
    }

    @Override
    public void put(String key, Object obj, Long solidTtlMillis, String group) {
        if (isInvalidKey(key) || obj == null) return;

        final String value;
        try {
            value = (obj instanceof String) ? (String) obj : JsonUtil.objectToString(obj);
        } catch (Exception e) {
            logFailure("serialization", e);

            throw new CmException(CmErrorCode.JSON_SYNTAX_ERROR, e);
        }

        try {
            solidTtlMillis = solidTtlMillis == null || solidTtlMillis <= 0L ? 0L : solidTtlMillis;

            service.saveValue(key, value, solidTtlMillis, group);
        } catch (Exception e) {
            logFailure("write", e);
        }
    }

    @Override
    public void evict(String key) {
        if (isInvalidKey(key)) return;

        try {
            service.removeByKey(key);
        } catch (Exception e) {
            logFailure("eviction", e);
        }
    }

    /** 예외 메시지와 원인에도 캐시 키나 값이 포함될 수 있어 작업명과 예외 타입만 기록한다. */
    private static void logFailure(String operation, Exception failure) {
        log.error(
                "L2 cache {} failed. exception={}",
                operation,
                failure.getClass().getName());
    }

    private boolean isInvalidKey(String key) {
        return key == null || key.isBlank();
    }

    @Override
    public void removeByGroup(String group) {
        service.removeByGroup(group);
    }
}
