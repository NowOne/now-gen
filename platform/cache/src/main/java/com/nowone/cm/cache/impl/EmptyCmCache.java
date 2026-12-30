package com.nowone.cm.cache.impl;

import com.nowone.cm.cache.CmCache;
import java.util.Optional;

public class EmptyCmCache<T> implements CmCache<T> {

    private static final EmptyCmCache<?> INSTANCE = new EmptyCmCache<>();

    private EmptyCmCache() {}

    @SuppressWarnings("unchecked")
    public static <T> EmptyCmCache<T> getInstance() {
        return (EmptyCmCache<T>) INSTANCE;
    }

    @Override
    public void put(String key, T value) {
        // nothing to do
    }

    @Override
    public Optional<T> get(String key) {
        return Optional.empty();
    }

    @Override
    public void remove(String key) {
        // nothing to do
    }

    @Override
    public void clear() {
        // nothing to do
    }

    @Override
    public void cleanUp() {
        // nothing to do
    }
}
