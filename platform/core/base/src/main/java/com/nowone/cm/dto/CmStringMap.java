package com.nowone.cm.dto;

import com.nowone.cm.util.TypeCastUtil;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 문자열 값을 타입별로 캐스팅하여 돌려준다.
 */
public class CmStringMap {

    private final Map<String, String> map;

    public CmStringMap(Map<String, String> map) {
        this.map = map == null ? Collections.emptyMap() : Collections.unmodifiableMap(new HashMap<>(map));
    }

    public String get(String name) {
        return get(name, null);
    }

    public String get(String name, String defaultValue) {
        String value = map.get(name);
        if (value != null) {
            return value;
        } else {
            return defaultValue;
        }
    }

    public int toInt(String name) {
        return toInt(name, 0);
    }

    public int toInt(String name, int defalutValue) {
        String value = map.get(name);
        return TypeCastUtil.getInt(value, defalutValue);
    }

    public long toLong(String name) {
        return toLong(name, 0L);
    }

    public long toLong(String name, long defalutValue) {
        String value = map.get(name);
        return TypeCastUtil.getLong(value, defalutValue);
    }

    public double toDouble(String name) {
        return toDouble(name, 0.0);
    }

    public double toDouble(String name, double defalutValue) {
        String value = map.get(name);
        return TypeCastUtil.getDouble(value, defalutValue);
    }

    public boolean toBoolean(String name) {
        return toBoolean(name, false);
    }

    public boolean toBoolean(String name, boolean defalutValue) {
        String value = map.get(name);
        return TypeCastUtil.getBoolean(value, defalutValue);
    }
}
