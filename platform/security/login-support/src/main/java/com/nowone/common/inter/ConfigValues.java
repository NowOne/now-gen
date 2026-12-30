package com.nowone.common.inter;

import com.nowone.cm.util.TypeCastUtil;
import com.nowone.cm.util.json.JsonUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 솔루션은 원본 조회만 구현하고 회사·로그인 설정과 같은 변환 규칙을 사용할 수 있다. */
@FunctionalInterface
public interface ConfigValues {

    /** 현재 요청의 설정을 조회하고 값이 없으면 지정한 기본값을 반환한다. */
    String get(String key, String defaultValue);

    /** 설정이 없으면 null을 반환한다. */
    default String get(String key) {
        return get(key, null);
    }

    /** 정수로 변환할 수 없으면 0을 반환한다. */
    default int getInt(String key) {
        return getInt(key, 0);
    }

    /** 정수로 변환할 수 없으면 지정한 기본값을 반환한다. */
    default int getInt(String key, int defaultValue) {
        return TypeCastUtil.getInt(get(key), defaultValue);
    }

    /** 장정수로 변환할 수 없으면 0을 반환한다. */
    default long getLong(String key) {
        return getLong(key, 0L);
    }

    /** 장정수로 변환할 수 없으면 지정한 기본값을 반환한다. */
    default long getLong(String key, long defaultValue) {
        return TypeCastUtil.getLong(get(key), defaultValue);
    }

    /** 실수로 변환할 수 없으면 0을 반환한다. */
    default double getDouble(String key) {
        return getDouble(key, 0.0);
    }

    /** 실수로 변환할 수 없으면 지정한 기본값을 반환한다. */
    default double getDouble(String key, double defaultValue) {
        return TypeCastUtil.getDouble(get(key), defaultValue);
    }

    /** Y 또는 true인 설정만 참으로 본다. */
    default boolean getBoolean(String key) {
        return getBoolean(key, false);
    }

    /** 값이 없을 때만 기본값을 쓰고 그 외에는 Y 또는 true인지 확인한다. */
    default boolean getBoolean(String key, boolean defaultValue) {
        return TypeCastUtil.getBoolean(get(key), defaultValue);
    }

    /** 쉼표로 나누고 항목 양쪽의 공백을 제거한다. */
    default String[] getArrayString(String key) {
        return getArrayString(key, ",");
    }

    /** 문자 그대로의 구분자로 나누고 값이 없으면 빈 배열을 반환한다. */
    default String[] getArrayString(String key, String delim) {
        return getArrayString(key, delim, new String[0]);
    }

    /** 구분자는 정규식으로 해석하지 않으며 값이 없으면 지정한 배열을 반환한다. */
    default String[] getArrayString(String key, String delim, String[] defaultValue) {
        return TypeCastUtil.getArrayString(get(key), delim, defaultValue);
    }

    /** 쉼표로 나눈 목록을 반환한다. */
    default List<String> getListString(String key) {
        return getListString(key, ",");
    }

    /** 정규식 구분자로 나누고 값이 없으면 빈 목록을 반환한다. */
    default List<String> getListString(String key, String delim) {
        return getListString(key, delim, new ArrayList<>());
    }

    /** 정규식 구분자로 나누고 값이 없으면 지정한 목록을 반환한다. */
    default List<String> getListString(String key, String delim, List<String> defaultValue) {
        return TypeCastUtil.getListString(get(key), delim, defaultValue);
    }

    /** JSON 객체를 읽고 값이 없거나 해석에 실패하면 빈 맵을 반환한다. */
    default Map<String, String> getMap(String key) {
        return getMap(key, new HashMap<>());
    }

    /** JSON 객체를 읽고 값이 없거나 해석에 실패하면 지정한 맵을 반환한다. */
    default Map<String, String> getMap(String key, Map<String, String> defaultValue) {
        String value = get(key);
        if (value == null) {
            return defaultValue;
        }

        try {
            return JsonUtil.toStringMap(value);
        } catch (Exception e) {
            return defaultValue;
        }
    }
}
