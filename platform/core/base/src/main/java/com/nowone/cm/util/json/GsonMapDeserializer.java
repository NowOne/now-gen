/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.util.json;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

/**
 * Map<Stirng, Object> 타입일 경운 Object 값이 integer( Long)라도 Gson 항상 Double 반환한다.
 * 그래서 integer(Long)일 경우 integer(Long)으로 반환 하도록 수정
 * @author nowone
 *
 */
public class GsonMapDeserializer implements JsonDeserializer<Map<String, Object>> {
    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
            throws JsonParseException {
        return (Map<String, Object>) read(json);
    }

    private Object processJsonArray(JsonElement in) {
        // JsonArray인 경우
        List<Object> list = new ArrayList<Object>();
        JsonArray arr = in.getAsJsonArray();
        for (JsonElement anArr : arr) {
            // JsonPrimitive 나올 떄까지 for문
            list.add(read(anArr));
        }
        return list;
    }

    private Object processJsonObject(JsonElement in) {
        Map<String, Object> map = new HashMap<String, Object>();
        JsonObject obj = in.getAsJsonObject();
        Set<Entry<String, JsonElement>> entitySet = obj.entrySet();

        for (Map.Entry<String, JsonElement> entry : entitySet) {
            // JsonPrimitive 나올 떄까지 for문
            map.put(entry.getKey(), read(entry.getValue()));
        }
        return map;
    }

    private Object processNumber(JsonPrimitive prim) {
        Number num = prim.getAsNumber();
        // Math.ceil 소수점을 올림한다.
        if (Math.ceil(num.doubleValue()) == num.longValue()) {
            // 소수점 버림, Int형으로.

            // 숫자에 . 있는지 검사하여 없으면 long으로 (속도 조금 느림)
            String str = prim.getAsString();
            if (str.indexOf('.') == -1) {
                return num.longValue();
            }

            return num.doubleValue();
        } else {
            // 소수점 안버림, Double 형으로
            return num.doubleValue();
        }
    }

    public Object read(JsonElement in) {
        if (in.isJsonArray()) {
            // JsonArray인 경우
            return processJsonArray(in);
        } else if (in.isJsonObject()) {
            return processJsonObject(in);
        } else if (in.isJsonPrimitive()) {
            JsonPrimitive prim = in.getAsJsonPrimitive();
            if (prim.isBoolean()) {
                // true , fales 형으로
                return prim.getAsBoolean();
            } else if (prim.isString()) {
                // String으로
                return prim.getAsString();
            } else if (prim.isNumber()) {
                return processNumber(prim);
            }
        }

        return null;
    }
}
