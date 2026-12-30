package com.nowone.common.dto;

import com.nowone.cm.data.search.SearchParam;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Singular;
import lombok.ToString;

/**
 *  ajax param 및 response 정보
 */
public interface AjaxDTO {

    @Getter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Params {
        private String action;
        private String entityName;
        private String input;
        private SearchParam searchParam;

        @Singular("param")
        private Map<String, Object> params;

        public String getString(String name) {
            return getParam(name, String.class);
        }

        public Integer getInt(String name) {
            return getParam(name, Integer.class);
        }

        public Integer getInt(String name, int defaultValue) {
            Integer val = getInt(name);
            return (val != null) ? val : defaultValue;
        }

        public Long getLong(String name) {
            return getParam(name, Long.class);
        }

        public Long getLong(String name, long defaultValue) {
            Long val = getLong(name);
            return (val != null) ? val : defaultValue;
        }

        public Boolean getBool(String name) {
            Object val = params.get(name);
            if (val instanceof Boolean) return (Boolean) val;
            if (val instanceof String) return Boolean.parseBoolean((String) val);
            return false;
        }

        /**
         * 타입 안전한 파라미터 조회
         * @param name 파라미터 키
         * @param type 기대하는 클래스 타입 (e.g., String.class)
         */
        public <T> T getParam(String name, Class<T> type) {
            if (params == null || !params.containsKey(name)) {
                return null;
            }

            Object value = params.get(name);

            // 타입이 일치하는지 확인 후 캐스팅
            if (value != null && type.isInstance(value)) {
                return type.cast(value);
            }

            // 타입 불일치 시 "에러 처리 완료" 로직 또는 null 반환
            return null;
        }
    }

    @Getter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Result {

        private Map<String, Object> item;

        private List<Map<String, Object>> list;
    }
}
