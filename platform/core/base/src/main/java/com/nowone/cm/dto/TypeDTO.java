package com.nowone.cm.dto;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 타입별 데이타 요청
 * @param <T>
 */
public class TypeDTO<T> {

    private final Map<String, T> dataMap;

    public static class Builder<T> {
        private final Map<String, T> dataMap = new HashMap<>();

        public Builder() {}

        public Builder(Map<String, T> map) {
            if (map != null && map.size() > 0) {
                dataMap.putAll(map);
            }
        }

        public Builder<T> set(String key, T object) {
            if (key != null && object != null) {
                dataMap.put(key, object);
            }

            return this;
        }

        public Builder<T> remove(String key) {
            dataMap.remove(key);

            return this;
        }

        public TypeDTO<T> build() {
            return new TypeDTO<T>(this);
        }
    }

    protected TypeDTO(Builder<T> builder) {
        dataMap = immutableCopy(builder.dataMap);
    }

    protected TypeDTO(Map<String, T> map) {
        if (map == null) {
            map = Collections.emptyMap();
        }

        dataMap = immutableCopy(map);
    }

    public T get(String key) {
        return dataMap.get(key);
    }

    /**
     * 결과 Map을 복사하여 돌려준다.
     * @return
     */
    public Map<String, T> getDataMap() {
        return new HashMap<>(this.dataMap);
    }

    private static <T> Map<String, T> immutableCopy(Map<String, T> source) {
        return Collections.unmodifiableMap(new HashMap<>(source));
    }
}
