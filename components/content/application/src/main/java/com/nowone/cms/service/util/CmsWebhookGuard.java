package com.nowone.cms.service.util;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.util.CmsWebhookSignature;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** 웹훅 입력·상태·전달 헤더의 순수 규칙. 저장과 외부 호출은 수행하지 않는다. */
public final class CmsWebhookGuard {

    private CmsWebhookGuard() {}

    /** 필수 표시명과 DBML 최대 길이를 검증한다. */
    public static void validateName(String name) {
        require(name, "webhookName");
        validateLength(name, CmsConst.Webhook.MAX_NAME_LENGTH, "webhookName");
    }

    /** 필수 URL의 길이와 HTTPS 스킴을 검증한다. 네트워크 조회는 하지 않는다. */
    public static void validateUrl(String url) {
        require(url, "webhookUrl");
        validateLength(url, CmsConst.Webhook.MAX_URL_LENGTH, "webhookUrl");
        try {
            URI uri = URI.create(url);
            if (!CmsConst.Webhook.SCHEME_HTTPS.equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
                throw new IllegalArgumentException("HTTPS endpoint required");
            }
        } catch (IllegalArgumentException exception) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"webhookUrl"});
        }
    }

    /** 선택적 secret의 길이만 검사하고 원문은 변경하거나 노출하지 않는다. */
    public static void validateSecret(String secret) {
        validateLength(secret, CmsConst.Webhook.MAX_SECRET_LENGTH, "webhookSecret");
    }

    /** 미지정 timeout은 기본값으로, 지정값은 허용 범위로 검증한다. */
    public static int normalizeTimeoutMs(Integer timeoutMs) {
        if (timeoutMs == null) {
            return CmsConst.Webhook.DEFAULT_TIMEOUT_MS;
        }
        if (timeoutMs < CmsConst.Webhook.MIN_TIMEOUT_MS || timeoutMs > CmsConst.Webhook.MAX_TIMEOUT_MS) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"timeoutMs"});
        }
        return timeoutMs;
    }

    /** 미지정 재시도 횟수는 기본값으로 정규화하며 음수는 거부한다. */
    public static int normalizeRetryCount(Integer retryCount) {
        if (retryCount == null) {
            return CmsConst.Webhook.DEFAULT_RETRY_COUNT;
        }
        if (retryCount < 0) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"retryCount"});
        }
        return retryCount;
    }

    /** CSV를 대문자 표준값으로 변환하고 입력 순서대로 중복을 제거한다. 빈 값은 전체 구독이다. */
    public static String normalizeEventTypes(String raw) {
        validateLength(raw, CmsConst.Webhook.MAX_EVENT_TYPES_LENGTH, "eventTypes");
        if (raw == null || raw.isBlank()) {
            return "";
        }
        Set<String> types = new LinkedHashSet<>();
        for (String part : raw.split(",", -1)) {
            String type = part.trim().toUpperCase(Locale.ROOT);
            if (!CmsConst.WebhookEventType.isValid(type)) {
                throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"eventTypes"});
            }
            types.add(type);
        }
        return String.join(",", types);
    }

    /** 상태 전이 맵에 없는 모든 전이를 거부한다. */
    public static void validateTransition(String from, String to) {
        if (!CmsConst.WebhookEventStatus.isAllowedTransition(from, to)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {from, to});
        }
    }

    /** 알려진 전달 상태인지 검사한다. */
    public static void validateStatus(String status) {
        if (!CmsConst.WebhookEventStatus.isValid(status)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {status});
        }
    }

    /** 응답 본문을 저장 한도까지 자른다. null은 그대로 유지한다. */
    public static String truncateResponseBody(String body) {
        return body == null || body.length() <= CmsConst.Webhook.MAX_RESPONSE_BODY_LENGTH
                ? body
                : body.substring(0, CmsConst.Webhook.MAX_RESPONSE_BODY_LENGTH);
    }

    /** 전달 시각과 이벤트 식별 헤더를 구성하며 secret이 있을 때만 HMAC 헤더를 포함한다. */
    public static Map<String, String> buildHeaders(String secret, String timestamp, String eventId, String body) {
        require(timestamp, "timestamp");
        require(eventId, "eventId");
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put(CmsConst.Webhook.HEADER_TIMESTAMP, timestamp);
        headers.put(CmsConst.Webhook.HEADER_EVENT_ID, eventId);
        headers.put(CmsConst.Webhook.HEADER_IDEMPOTENCY_KEY, eventId);
        String signature = CmsWebhookSignature.sign(secret, timestamp, body);
        if (signature != null) {
            headers.put(CmsConst.Webhook.HEADER_SIGNATURE, signature);
        }
        return Map.copyOf(headers);
    }

    /** 필수 문자열의 null과 공백 입력을 거부한다. */
    private static void require(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new CmException(CmErrorCode.REQUIRED_ERROR, new String[] {field});
        }
    }

    /** 선택 문자열의 DBML 길이 한도를 검사한다. */
    private static void validateLength(String value, int maximum, String field) {
        if (value != null && value.length() > maximum) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {field});
        }
    }
}
