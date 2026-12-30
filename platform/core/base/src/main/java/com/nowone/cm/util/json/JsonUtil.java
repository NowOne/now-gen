package com.nowone.cm.util.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.google.gson.ToNumberPolicy;
import com.google.gson.reflect.TypeToken;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

/**
 * Json 유틸리티
 */
public class JsonUtil {

    // 싱글톤 인스턴스
    private static final JsonUtil INSTANCE = new JsonUtil();

    // 재사용 가능한 Type 토큰 상수화
    private static final Type MAP_STRING_TYPE = new TypeToken<Map<String, String>>() {}.getType();
    private static final Type MAP_STRING_ARRAY_TYPE = new TypeToken<Map<String, String[]>>() {}.getType();
    private static final Type MAP_OBJECT_TYPE = new TypeToken<Map<String, Object>>() {}.getType();
    private static final Type LIST_OBJECT_TYPE = new TypeToken<List<Object>>() {}.getType();
    private static final Type LIST_STRING_TYPE = new TypeToken<List<String>>() {}.getType();
    private static final Type LIST_INT_TYPE = new TypeToken<List<Integer>>() {}.getType();
    private static final Type LIST_LONG_TYPE = new TypeToken<List<Long>>() {}.getType();
    private static final Type LIST_DOUBLE_TYPE = new TypeToken<List<Double>>() {}.getType();
    private static final Type LIST_MAP_STRING_TYPE = new TypeToken<List<Map<String, String>>>() {}.getType();
    private static final Type LIST_MAP_OBJECT_TYPE = new TypeToken<List<Map<String, Object>>>() {}.getType();

    private final Gson gson;
    private final Gson prettyGson;

    private JsonUtil() {
        // 공통 설정을 위한 빌더 구성
        GsonBuilder commonBuilder = new GsonBuilder()
                .serializeNulls()
                .setNumberToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE)
                .setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE)
                .excludeFieldsWithModifiers(Modifier.STATIC, Modifier.TRANSIENT, Modifier.VOLATILE)
                .setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
                .disableHtmlEscaping();

        this.gson = commonBuilder.create();
        // 기본 설정 유지하며 Pretty Printing만 추가
        this.prettyGson = commonBuilder.setPrettyPrinting().create();
    }

    /**
     * 내부 공통 역직렬화 로직
     */
    private static <T> T fromJson(String value, Type type) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return INSTANCE.gson.fromJson(value, type);
        } catch (JsonSyntaxException e) {
            // 에러 처리 완료
            throw new CmException(CmErrorCode.JSON_SYNTAX_ERROR, e);
        }
    }

    // 공통 API

    public static <T> T stringToType(String value, Type typeOfT) {
        return fromJson(value, typeOfT);
    }

    public static <T> T stringToObject(String value, Class<T> type) {
        return fromJson(value, type);
    }

    public static String objectToString(Object value) {
        return objectToString(value, false);
    }

    public static String objectToString(Object value, boolean isPretty) {
        if (value == null) return null;
        return isPretty ? INSTANCE.prettyGson.toJson(value) : INSTANCE.gson.toJson(value);
    }

    // --- 편의 메서드 (Type-Safe) ---

    public static Map<String, String> toStringMap(String value) {
        return fromJson(value, MAP_STRING_TYPE);
    }

    public static Map<String, String[]> toStringArrayMap(String value) {
        return fromJson(value, MAP_STRING_ARRAY_TYPE);
    }

    public static Map<String, Object> toObjectMap(String value) {
        return fromJson(value, MAP_OBJECT_TYPE);
    }

    public static List<Map<String, String>> toListMapString(String value) {
        return fromJson(value, LIST_MAP_STRING_TYPE);
    }

    public static List<Map<String, Object>> toListMapObject(String value) {
        return fromJson(value, LIST_MAP_OBJECT_TYPE);
    }

    public static List<String> toStringList(String value) {
        return fromJson(value, LIST_STRING_TYPE);
    }

    public static List<Object> toObjectList(String value) {
        return fromJson(value, LIST_OBJECT_TYPE);
    }

    public static List<Integer> toIntList(String value) {
        return fromJson(value, LIST_INT_TYPE);
    }

    public static List<Long> toLongList(String value) {
        return fromJson(value, LIST_LONG_TYPE);
    }

    public static List<Double> toDoubleList(String value) {
        return fromJson(value, LIST_DOUBLE_TYPE);
    }
}
