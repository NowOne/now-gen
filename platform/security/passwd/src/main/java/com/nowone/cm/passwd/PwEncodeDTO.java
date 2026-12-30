package com.nowone.cm.passwd;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class PwEncodeDTO {

    // 변경 불가능
    private final String key;

    // 변경 불가능
    private Map<String, Object> params;

    public PwEncodeDTO(String key) {
        this(key, null);
    }

    public PwEncodeDTO(String key, Map<String, Object> params) {
        this.key = key;

        this.params =
                (params == null || params.isEmpty()) ? Map.of() : Collections.unmodifiableMap(new HashMap<>(params));
    }

    public String getKey() {
        return key;
    }

    public Object getValue(String name) {
        return params.get(name);
    }

    public Map<String, Object> getParams() {
        return params;
    }
}
