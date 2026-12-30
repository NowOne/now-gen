package com.nowone.cm.cache;

import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * 문자열 key 기반 범용 캐시 인터페이스.
 *
 * <p><strong>Null 처리 계약:</strong>
 * <ul>
 *   <li>{@link #put(String, Object)} — {@code key} 또는 {@code value}가 {@code null}이면
 *       구현체는 조용히 폐기하거나 예외를 던질 수 있다(구현체 정책에 따름).</li>
 *   <li>{@link #get(String)} — {@code key}가 {@code null}이면 {@link Optional#empty()}를 반환한다.</li>
 *   <li>{@link #remove(String)} — {@code key}가 {@code null}이면 no-op.</li>
 * </ul>
 *
 * <p>구현체는 위 계약을 따르되, 보다 엄격한 검증을 원하는 경우 {@link IllegalArgumentException}을 던져도 된다.
 *
 * @param <T> 캐시 값 타입
 */
public interface CmCache<T> {

    /**
     * 키-값을 저장한다.
     *
     * @param key   캐시 키
     * @param value 저장할 값
     */
    void put(String key, T value);

    /**
     * 키에 해당하는 값을 반환한다.
     *
     * @param key 캐시 키
     * @return 값이 없거나 만료되었으면 {@link Optional#empty()}
     */
    Optional<T> get(String key);

    /**
     * 키에 해당하는 값을 제거한다.
     */
    void remove(String key);

    /** 모든 항목을 제거한다. */
    void clear();

    /** 캐시 구현체별 정리 작업을 수행한다(Caffeine의 maintenance 등). */
    void cleanUp();

    /**
     * 캐시에 저장된 키 집합을 반환한다.
     * 분산 캐시 등 키 열거가 불가능한 구현체는 빈 집합을 반환할 수 있다.
     *
     * @return 캐시 키 집합
     */
    default Set<String> keys() {
        return Collections.emptySet();
    }

    /**
     * 주어진 접두사로 시작하는 키를 모두 제거한다.
     * 기본 구현은 {@link #keys()}를 이용하여 일치하는 키를 하나씩 제거한다.
     *
     * @param prefix 접두사(비어 있으면 아무것도 제거하지 않는다)
     */
    default void removeByPrefix(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return;
        }

        keys().stream().filter(key -> key != null && key.startsWith(prefix)).forEach(this::remove);
    }

    /**
     * 캐시에 값이 없을 때 {@code loader}를 호출해 채운다(Read-Through).
     *
     * <p>구현체는 동일 키에 대한 동시 호출을 <strong>single-flight</strong>하는 것을 권장한다.
     * Caffeine 기반 구현체는 내부 {@code get(key, mappingFunction)}을 활용하여
     * 동시 loader 호출을 자동으로 단일화한다. 기본 구현은 single-flight 없이
     * {@code get → loader → put} 순서로 동작하므로, 동시 호출이 많은 경로에서는
     * 구현체 측 최적화를 기대하라.
     *
     * <p>loader가 {@link Optional#empty()}를 반환하면 음의 캐싱(negative caching)은
     * 하지 않는다 — 다음 호출에서 loader가 재실행된다.
     *
     * @param key    캐시 키
     * @param loader 값을 로드하는 함수. null을 반환하지 말 것(부재는 Optional.empty).
     * @return 캐시된 값 또는 loader가 반환한 값 (없으면 Optional.empty())
     */
    default Optional<T> getOrLoad(String key, Function<String, Optional<T>> loader) {
        Optional<T> cached = get(key);
        if (cached.isPresent()) {
            return cached;
        }
        Optional<T> loaded = loader.apply(key);
        loaded.ifPresent(value -> put(key, value));
        return loaded;
    }
}
