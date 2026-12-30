package com.nowone.cm.cache.impl;

import java.util.function.Function;

/**
 * {@link DefaultCmCache}의 {@code String} 특화 구현.
 *
 * <p>{@code cacheTime=0} 또는 {@code maxSize=0}을 전달하면 부모 클래스의 fallback 정책에 따라
 * 기본 만료 시간(60초)과 기본 사이즈(1000)가 적용된다.
 */
public class StringCmCache extends DefaultCmCache<String> {

    public StringCmCache() {
        super();
    }

    public StringCmCache(long cacheTime) {
        super(cacheTime);
    }

    public StringCmCache(long cacheTime, int maxSize) {
        super(cacheTime, maxSize);
    }

    public StringCmCache(long cacheTime, int maxSize, Function<String, String> loader) {
        super(cacheTime, maxSize, loader);
    }
}
