package com.nowone.cm.sns.service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.Getter;

/**
 * 인증 결과의 문자열 필드와 JSON 스냅샷을 제공한다.
 *
 * <p>Map/List는 중첩 깊이까지 복사하여 읽기 전용으로 반환한다. null Map과 null 원소는 보존한다.
 * Map 키는 문자열만 허용하며 값은 Map/List, String, Boolean, 기본 숫자 래퍼,
 * BigInteger, BigDecimal 및 null만 지원한다. 그 밖의 객체와 순환 참조는
 * IllegalArgumentException으로 거부한다.
 */
@Getter
public class SnsUserInfo {

    private final String alkSite;

    private final Map<String, Object> tokenInfo;

    private final String subject;

    private final String email;

    private final String name;

    private final Map<String, Object> infoMap;

    public SnsUserInfo(String alkSite, Map<String, Object> tokenInfo, String subject) {
        this(alkSite, tokenInfo, subject, null);
    }

    public SnsUserInfo(String alkSite, Map<String, Object> tokenInfo, String subject, String email) {
        this(alkSite, tokenInfo, subject, email, null);
    }

    public SnsUserInfo(String alkSite, Map<String, Object> tokenInfo, String subject, String email, String name) {
        this(alkSite, tokenInfo, subject, email, name, null);
    }

    public SnsUserInfo(
            String alkSite,
            Map<String, Object> tokenInfo,
            String subject,
            String email,
            String name,
            Map<String, Object> infoMap) {
        this.alkSite = alkSite;
        this.tokenInfo = copyJsonMap(tokenInfo);
        this.subject = subject;
        this.email = email;
        this.name = name;
        this.infoMap = copyJsonMap(infoMap);
    }

    private static Map<String, Object> copyJsonMap(Map<String, Object> source) {
        if (source == null) {
            return null;
        }
        Set<Object> recursionStack = Collections.newSetFromMap(new IdentityHashMap<>());
        return copyJsonMap(source, recursionStack);
    }

    private static Map<String, Object> copyJsonMap(Map<?, ?> source, Set<Object> recursionStack) {
        if (!recursionStack.add(source)) {
            throw new IllegalArgumentException("JSON Map/List에 순환 참조가 있습니다.");
        }
        try {
            Map<String, Object> copy = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : source.entrySet()) {
                if (!(entry.getKey() instanceof String key)) {
                    throw new IllegalArgumentException("JSON Map의 키는 문자열이어야 합니다.");
                }
                copy.put(key, copyJsonValue(entry.getValue(), recursionStack));
            }
            return Collections.unmodifiableMap(copy);
        } finally {
            // 현재 경로만 추적하므로 형제 경로에서 같은 객체를 재사용하는 DAG는 허용한다.
            recursionStack.remove(source);
        }
    }

    private static Object copyJsonValue(Object value, Set<Object> recursionStack) {
        if (value == null || isImmutableJsonScalar(value)) {
            return value;
        }
        if (value instanceof Map<?, ?> map) {
            return copyJsonMap(map, recursionStack);
        }
        if (value instanceof List<?> list) {
            if (!recursionStack.add(list)) {
                throw new IllegalArgumentException("JSON Map/List에 순환 참조가 있습니다.");
            }
            try {
                List<Object> copy = new ArrayList<>(list.size());
                for (Object element : list) {
                    copy.add(copyJsonValue(element, recursionStack));
                }
                return Collections.unmodifiableList(copy);
            } finally {
                recursionStack.remove(list);
            }
        }
        throw new IllegalArgumentException("지원하지 않는 JSON 값 타입입니다.");
    }

    private static boolean isImmutableJsonScalar(Object value) {
        // Number 전체나 확장 가능한 큰 수 타입의 임의 하위 클래스를 허용하지 않는다.
        Class<?> valueType = value.getClass();
        return valueType == String.class
                || valueType == Boolean.class
                || valueType == Byte.class
                || valueType == Short.class
                || valueType == Integer.class
                || valueType == Long.class
                || valueType == Float.class
                || valueType == Double.class
                || valueType == BigInteger.class
                || valueType == BigDecimal.class;
    }
}
