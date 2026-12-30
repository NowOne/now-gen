/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.util;

import com.nowone.cm.constant.CmConst;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 객체를 각각의 형으로 변환한다.
 * - 하위호환 유지(공개 API/기본 동작 유지)
 * - 내부 구현 개선(중복 제거, Number 타입 지원 강화)
 */
public final class TypeCastUtil {

    private TypeCastUtil() {
        // util class
    }

    /* =====================================================
     * Number parsing (internal helpers)
     * ===================================================== */

    private static String toNonBlankTrimmedString(Object value) {
        if (value == null) return null;
        String s = (value instanceof String) ? (String) value : value.toString();
        if (s == null) return null;
        s = s.trim();
        return s.isEmpty() ? null : s;
    }

    private static int parseIntOrDefault(Object value, int defaultValue) {
        if (value == null) return defaultValue;

        if (value instanceof Integer) return (Integer) value;
        if (value instanceof Number) return ((Number) value).intValue();

        String s = toNonBlankTrimmedString(value);
        if (s == null) return defaultValue;

        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static long parseLongOrDefault(Object value, long defaultValue) {
        if (value == null) return defaultValue;

        if (value instanceof Long) return (Long) value;
        if (value instanceof Number) return ((Number) value).longValue();

        String s = toNonBlankTrimmedString(value);
        if (s == null) return defaultValue;

        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static double parseDoubleOrDefault(Object value, double defaultValue) {
        if (value == null) return defaultValue;

        if (value instanceof Double) return (Double) value;
        if (value instanceof Number) return ((Number) value).doubleValue();

        String s = toNonBlankTrimmedString(value);
        if (s == null) return defaultValue;

        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /* =====================================================
     * Public API (Backward compatible)
     * ===================================================== */

    public static int getInt(Object value) {
        return getInt(value, 0);
    }

    public static int getInt(Object value, int defaultValue) {
        return parseIntOrDefault(value, defaultValue);
    }

    public static long getLong(Object value) {
        return getLong(value, 0L);
    }

    public static long getLong(Object value, long defaultValue) {
        return parseLongOrDefault(value, defaultValue);
    }

    public static double getDouble(Object value) {
        return getDouble(value, 0.0);
    }

    public static double getDouble(Object value, double defaultValue) {
        return parseDoubleOrDefault(value, defaultValue);
    }

    public static String getString(Object value) {
        return getString(value, null);
    }

    public static String getString(Object value, String defaultValue) {
        if (value == null) return defaultValue;
        if (value instanceof String) return (String) value;
        return value.toString();
    }

    public static boolean getBoolean(Object value) {
        return getBoolean(value, false);
    }

    /**
     * 문자열 CmConst.YES, "true" : true  이외는 false;
     * (하위호환 유지: 기존과 동일한 규칙)
     */
    public static boolean getBoolean(Object value, boolean defaultValue) {
        if (value == null) return defaultValue;

        if (value instanceof Boolean) {
            return (Boolean) value;
        }

        String strValue = getString(value, null);
        if (strValue == null) return defaultValue;

        strValue = strValue.trim();
        return CmConst.YES.equalsIgnoreCase(strValue) || "true".equalsIgnoreCase(strValue);
    }

    public static String[] getArrayString(Object key) {
        return getArrayString(key, ",");
    }

    public static String[] getArrayString(Object key, String delim) {
        return getArrayString(key, delim, new String[0]);
    }

    public static String[] getArrayString(Object key, String delim, String[] defaultValue) {
        String value = getString(key);
        if (value == null || value.trim().isEmpty()) return defaultValue;

        String d = (delim == null || delim.isEmpty()) ? "," : delim;
        String[] parts = value.split(Pattern.quote(d));

        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
        }

        return parts;
    }

    public static List<String> getListString(Object key) {
        return getListString(key, ",");
    }

    public static List<String> getListString(Object key, String delim) {
        return getListString(key, delim, new ArrayList<String>());
    }

    public static List<String> getListString(Object key, String delim, List<String> defaultValue) {
        String value = getString(key);
        if (value == null || value.trim().isEmpty()) return defaultValue;

        // 하위호환 유지: split 정규식 동작
        String[] valueArr = value.split(delim);
        if (valueArr.length == 0) return defaultValue;

        List<String> list = new ArrayList<>(valueArr.length);
        for (String v : valueArr) {
            list.add(v == null ? "" : v.trim());
        }
        return list;
    }

    public static Map<String, Object> getMapObject(Map<String, String> map) {
        return map == null ? new HashMap<>() : new HashMap<>(map);
    }

    public static Map<String, String> getListStringToMap(String value) {
        return getListStringToMap(value, ",");
    }

    public static Map<String, String> getListStringToMap(String value, String listDelim) {
        return getListStringToMap(value, listDelim, "=");
    }

    public static Map<String, String> getListStringToMap(String value, String listDelim, String mapDelim) {
        List<String> list = getListString(value, listDelim);
        return getListStringToMap(list, mapDelim);
    }

    public static Map<String, String> getListStringToMap(List<String> list) {
        return getListStringToMap(list, "=");
    }

    public static Map<String, String> getListStringToMap(List<String> list, String delim) {
        if (list == null || list.isEmpty()) {
            return new HashMap<String, String>();
        }

        if (delim == null) {
            delim = "=";
        }

        Map<String, String> map = new HashMap<String, String>();
        for (String value : list) {
            if (value == null) continue;
            String[] valueArr = value.split(delim); // 하위호환 유지: 정규식 split
            if (valueArr.length == 2) {
                map.put(valueArr[0].trim(), valueArr[1].trim());
            }
        }
        return map;
    }
}
