package com.nowone.cm.dto;

/**
 * key와 value를 저장하는 DTO
 * @param <T>
 */
public class KeyValueDTO<T> {
    private String key;
    private T value;

    public KeyValueDTO() {}

    public KeyValueDTO(String key, T value) {
        this.key = key;
        this.value = value;
    }

    public String getKey() {
        return key;
    }

    public T getValue() {
        return value;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public void setValue(T value) {
        this.value = value;
    }
}
