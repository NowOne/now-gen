package com.nowone.cm.cache;

/**
 * 만료(expire) 또는 그룹(group) 기능을 추가로 제공하는 캐시 인터페이스.
 *
 * <p>단순 키-값 캐시인 {@link CmCache}에 TTL/그룹 메타데이터를 결합한 형태이며,
 * Redis, Memcached 등 그룹·만료 기능을 가진 분산 캐시 구현체에 대응한다.
 *
 * @param <T> 캐시 값 타입
 */
public interface CmSolidCache<T> extends CmCache<T> {

    /**
     * 만료 시간을 지정하여 저장한다.
     *
     * @param key     캐시 키 (null 불가)
     * @param value   저장할 값 (null 불가)
     * @param seconds 만료 시간(초). {@code 0} 이하이면 구현체의 기본 만료 시간을 적용한다.
     */
    void put(String key, T value, long seconds);

    /**
     * 그룹 메타데이터를 지정하여 저장한다. 같은 그룹의 키는 일괄 무효화(group invalidate)에 사용된다.
     *
     * @param key   캐시 키 (null 불가)
     * @param value 저장할 값 (null 불가)
     * @param group 그룹 식별자 (null 또는 빈 문자열이면 그룹 미지정으로 처리한다)
     */
    void put(String key, T value, String group);

    /**
     * 만료 시간과 그룹을 함께 지정하여 저장한다.
     *
     * @param key     캐시 키 (null 불가)
     * @param value   저장할 값 (null 불가)
     * @param seconds 만료 시간(초). {@code 0} 이하이면 구현체의 기본 만료 시간을 적용한다.
     * @param group   그룹 식별자 (null 또는 빈 문자열이면 그룹 미지정으로 처리한다)
     */
    void put(String key, T value, long seconds, String group);
}
