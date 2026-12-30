package com.nowone.common.dto;

import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.json.JsonUtil;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;

public class AjaxGqlDTO {

    /**
     * 호출 파라미터
     */
    @Getter
    public static class Param implements Serializable {
        private static final long serialVersionUID = 1L;

        private String operationName;
        private String query;
        private Map<String, Object> variables;

        public String getOperationName() {
            return operationName;
        }

        public String getQuery() {
            return query;
        }

        public SearchParam getSearchParam() {
            Object obj = getVariable("searchParam");

            if (obj == null) {
                return null;
            }

            String searchParamStr = JsonUtil.objectToString(obj);

            return JsonUtil.stringToObject(searchParamStr, SearchParam.class);
        }

        public <T> T getInput(Class<T> type) {

            return getInput("input", type);
        }

        public <T> T getInput(String key, Class<T> type) {
            Object obj = getVariable(key);

            if (obj == null) {
                return null;
            }

            String inputStr = JsonUtil.objectToString(obj);

            return JsonUtil.stringToObject(inputStr, type);
        }

        public Object getVariable(String key) {
            return variables.get(key);
        }

        public String getString(String key) {
            return (String) variables.get(key);
        }

        @SuppressWarnings("unchecked")
        public Map<String, Object> getMap(String key) {
            Object obj = getVariable(key);

            if (obj == null) {
                return new HashMap<>();
            }

            if (obj instanceof Map<?, ?>) {
                return (Map<String, Object>) obj;
            }

            return new HashMap<>();
        }
    }

    /**
     * Data
     */
    @Getter
    public static class Result implements Serializable {
        private static final long serialVersionUID = 1L;

        private Map<String, Object> data = new HashMap<>();

        public Result() {}

        /**
         * 아이템 하나
         * @param item
         */
        public Result(Object item) {
            data.put("item", item);
        }

        /**
         * 결과 data 자체를 바꾸는 생성자
         * @param data
         * @param isData
         */
        public Result(Map<String, Object> data, boolean isData) {

            if (isData) {
                this.data = data;
            } else {
                this.data.put("item", data);
            }
        }

        /**
         * 결과 list 만
         * @param list
         */
        public Result(List<?> list) {
            data.put("list", list);
        }

        /**
         * list와 페이징 정보도 같이
         * @param list
         * @param totalCount
         * @param size
         * @param page
         */
        public Result(List<?> list, long totalCount, int size, int page) {

            Map<String, Object> result = new HashMap<>();
            data.put("result", result);

            result.put("list", list);
            result.put("totalCount", totalCount);
            result.put("size", size);
            result.put("page", page);
        }

        public Object getData(String key) {
            return data.get(key);
        }

        public void setData(String key, Object value) {
            data.put(key, value);
        }
    }

    /**
     * 에러 결과
     */
    @Getter
    public static class ErrorResult extends Result {
        private static final long serialVersionUID = 1L;

        private List<Map<String, Object>> errors = new ArrayList<>();

        public ErrorResult(CmException ex) {
            this(ex, ex.getMessage());
        }

        public ErrorResult(CmException ex, String message) {
            Map<String, Object> error = new HashMap<>();

            error.put("message", message);

            error.put("extensions", getExtensionsMap(ex));

            errors.add(error);
        }

        /**
         * 응답의 내용을 Map으로 반환
         * @return
         */
        protected Map<String, Object> getExtensionsMap(Exception e) {
            Map<String, Object> responseMap = new HashMap<String, Object>();

            responseMap.put("success", false);

            if (e instanceof CmException) {

                CmException cbe = (CmException) e;

                if (cbe.getErrorId() != null) {
                    responseMap.put("error", cbe.getErrorId());
                }

                if (cbe.getMsgArgs() != null) {
                    responseMap.put("msgArgs", cbe.getMsgArgs());
                }

                if (cbe.getMessage() != null) {
                    responseMap.put("message", cbe.getMessage());
                }

                if (cbe.getDataMap() != null && !cbe.getDataMap().isEmpty()) {
                    responseMap.put("dataMap", cbe.getDataMap());
                }
            }

            return responseMap;
        }
    }
}
