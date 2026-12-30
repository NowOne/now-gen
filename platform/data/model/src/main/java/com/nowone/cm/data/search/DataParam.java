package com.nowone.cm.data.search;

import com.nowone.cm.dto.GeneralDTO;
import java.beans.ConstructorProperties;
import java.util.Map;

/**
 * 메소드를 호출 하는 공통 파라미터
 */
public class DataParam extends GeneralDTO {

    protected final String type;

    @ConstructorProperties({"type", "dataMap"})
    public DataParam(String type, Map<String, Object> map) {
        super(map);

        this.type = type;
    }

    /**
     * 메소드를 호출할 타입
     * @return
     */
    public String getType() {
        return type;
    }
}
