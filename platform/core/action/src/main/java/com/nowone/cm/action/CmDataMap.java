package com.nowone.cm.action;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 액션 컨텍스트의 속성을 보관한다. 입력 맵의 구조만 방어적으로 복사해 수정할 수 없게 한다.
 * 값은 같은 객체를 유지하며 깊은 복사나 민감 값의 자동 소거를 수행하지 않는다.
 * 배열이나 컬렉션 같은 가변 값의 생명주기는 호출자가 관리한다.
 *
 * <p>{@link #get(String)}은 타입을 검사하지 않는다. {@link #get(String, Class)}는 명시한 타입을,
 * 기본값을 받는 {@code get}은 기본값의 런타임 타입을 사용한다. {@code getString}은 문자열 타입을 사용한다.
 */
public final class CmDataMap {

    private final Map<String, Object> attributes;

    private static final Map<String, Object> EMPTY = Collections.emptyMap();

    /**
     * 비어 있지 않은 입력 맵을 방어적으로 복사하고 {@link Collections#unmodifiableMap(Map)}으로 감싼다.
     * 값 객체는 복사하거나 소거하지 않는다. 입력이 {@code null}이거나 비어 있으면 빈 불변 맵을 사용한다.
     *
     * @param attributes 보관할 속성
     */
    public CmDataMap(Map<String, Object> attributes) {

        if (attributes == null || attributes.isEmpty()) {
            this.attributes = EMPTY;
        } else {
            this.attributes = Collections.unmodifiableMap(new HashMap<>(attributes));
        }
    }

    private CmDataMap(Builder builder) {
        this(builder.attributes);
    }

    /** 타입 검사 없이 저장된 객체를 그대로 반환한다. 키가 없거나 저장값이 {@code null}이면 {@code null}을 반환한다. */
    public Object get(String name) {
        return attributes.get(name);
    }

    /**
     * 저장된 문자열을 반환한다. 키가 없거나 저장값이 {@code null}이면 {@code null}을 반환한다.
     *
     * @throws CmException 저장값이 문자열이 아니면 {@link CmErrorCode#TYPE_MISMATCH}
     */
    public String getString(String name) {
        return get(name, String.class);
    }

    /**
     * 저장된 문자열을 반환한다. 키가 없거나 저장값이 {@code null}이면 기본값을 반환한다.
     * 저장값이 문자열이 아니어도 기본값이 {@code null}이 아니면 기본값을 반환한다.
     *
     * @throws CmException 저장값이 문자열이 아니고 기본값이 {@code null}이면 {@link CmErrorCode#TYPE_MISMATCH}
     */
    public String getString(String name, String defaultValue) {
        Object value = attributes.get(name);
        if (value instanceof String stringValue) {
            return stringValue;
        }
        if (value == null || defaultValue != null) {
            return defaultValue;
        }
        throw typeMismatch(name, String.class, value);
    }

    /**
     * 구조를 수정할 수 없는 내부 맵을 그대로 반환한다. 맵의 값은 복사하거나 소거하지 않으므로
     * 배열·컬렉션의 변경과 민감 값의 소거는 호출자가 관리한다.
     *
     * @return 내부 불변 맵
     */
    public Map<String, Object> getDataMap() {
        return attributes;
    }

    /**
     * 저장값이 기본값의 런타임 타입과 호환되면 저장값을 반환한다.
     * 키가 없거나 저장값이 {@code null}이거나 타입이 호환되지 않으면 기본값을 반환한다.
     * 값이 존재할 때는 {@code null} 기본값을 지원하지 않으므로, 기본값 없이 타입을 지정하려면
     * {@link #get(String, Class)}를 사용한다. 캐스트 없는 {@code get(name, null)}은
     * 이 메서드가 아닌 {@link #get(String, Class)}를 호출한다.
     *
     * @throws CmException 저장값이 {@code null}이 아닌데 기본값이 {@code null}이면 {@link CmErrorCode#NULL_ERROR}
     */
    @SuppressWarnings("unchecked")
    public <T> T get(String name, T defaultValue) {
        Object value = attributes.get(name);

        if (value == null) {
            return defaultValue;
        }

        if (defaultValue == null) {
            throw new CmException(
                    CmErrorCode.NULL_ERROR, "Null default value is not supported. Use get(name, Class). name=" + name);
        }

        if (defaultValue.getClass().isInstance(value)) {
            return (T) value;
        }

        return defaultValue;
    }

    /**
     * 명시한 타입과 호환되는 저장값을 반환한다. 키가 없거나 저장값이 {@code null}이면 {@code null}을 반환한다.
     * 캐스트 없는 {@code get(name, null)}도 이 오버로드를 선택하며, 키 존재 여부에 관계없이 거부된다.
     *
     * @throws CmException 타입이 {@code null}이면 {@link CmErrorCode#NULL_ERROR},
     *                     저장값이 명시한 타입과 호환되지 않으면 {@link CmErrorCode#TYPE_MISMATCH}
     */
    public <T> T get(String name, Class<T> clazz) {
        if (clazz == null) {
            throw new CmException(CmErrorCode.NULL_ERROR, "Class type must not be null. name=" + name);
        }

        Object value = attributes.get(name);

        if (value == null) {
            return null;
        }

        if (!clazz.isInstance(value)) {
            throw typeMismatch(name, clazz, value);
        }

        return clazz.cast(value);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(Map<String, Object> attributes) {
        return new Builder(attributes);
    }

    public static final class Builder {

        private final Map<String, Object> attributes = new HashMap<>();

        public Builder() {}

        public Builder(Map<String, Object> attributes) {
            this.attributes(attributes);
        }

        public Builder attributes(Map<String, Object> attributes) {

            if (attributes != null) {
                this.attributes.putAll(attributes);
            }

            return this;
        }

        public Builder attr(String name, Object value) {
            this.attributes.put(name, value);
            return this;
        }

        public CmDataMap build() {
            return new CmDataMap(this);
        }
    }

    /** 값이 없고 맵 구조를 수정할 수 없는 빈 컨텍스트를 생성한다. */
    public static CmDataMap of() {
        return new CmDataMap(EMPTY);
    }

    /**
     * 입력 맵의 구조만 방어적으로 복사한 컨텍스트를 생성한다. 값 객체는 복사하거나 소거하지 않는다.
     * 입력이 {@code null}이거나 비어 있으면 {@link #of()}와 같이 빈 컨텍스트를 생성한다.
     *
     * @param attributes 보관할 속성
     * @return 맵 구조를 수정할 수 없는 컨텍스트
     */
    public static CmDataMap of(Map<String, Object> attributes) {
        return new CmDataMap(attributes);
    }

    private static CmException typeMismatch(String name, Class<?> expectedType, Object value) {
        return new CmException(
                CmErrorCode.TYPE_MISMATCH,
                String.format(
                        "Attribute type mismatch. name=%s, expected=%s, actual=%s",
                        name, expectedType.getName(), value.getClass().getName()));
    }
}
