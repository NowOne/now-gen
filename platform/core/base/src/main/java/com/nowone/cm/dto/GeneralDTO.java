package com.nowone.cm.dto;

import com.nowone.cm.constant.YnNType;
import com.nowone.cm.util.TypeCastUtil;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 모든 데이타를 저장하는 DTO
 */
public class GeneralDTO {

    private final Map<String, Object> dataMap;

    public GeneralDTO(Map<String, Object> map) {
        if (map == null) {
            map = Map.of();
        }

        dataMap = immutableCopy(map);
    }

    public Object get(String key) {
        return dataMap.get(key);
    }

    /**
     * 결과 Map을 복사하여 돌려준다.
     * @return
     */
    public Map<String, Object> getDataMap() {
        return immutableCopy(dataMap);
    }

    public int getInt(String key) {
        return TypeCastUtil.getInt(dataMap.get(key));
    }

    public long getLong(String key) {
        return TypeCastUtil.getLong(dataMap.get(key));
    }

    public double getDouble(String key) {
        return TypeCastUtil.getDouble(dataMap.get(key));
    }

    public String getString(String key) {
        return TypeCastUtil.getString(dataMap.get(key));
    }

    public boolean isExist(String key) {
        return dataMap.containsKey(key);
    }

    public boolean isTrue(String key) {
        return TypeCastUtil.getBoolean(dataMap.get(key));
    }

    /**
     * 문자열 검사
     * @param source
     * @return
     */
    public boolean isValid(String source) {
        return source != null && !source.trim().isEmpty();
    }

    public boolean isBoolValue(String name) {
        String value = getString(name);
        return value != null && YnNType.Y.isEqual(value.trim());
    }

    private static Map<String, Object> immutableCopy(Map<String, Object> source) {
        return Collections.unmodifiableMap(new HashMap<>(source));
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(this.getClass().getSimpleName() + "{");
        if (this.dataMap != null && this.dataMap.size() > 0) {
            int index = 0;
            for (Map.Entry<String, Object> entry : dataMap.entrySet()) {
                if (index > 0) {
                    sb.append(", ");
                }
                sb.append(entry.getKey() + "='" + entry.getValue() + "'");

                index++;
            }
        }

        sb.append("}");

        return sb.toString();
    }
}
