/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.exception;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CmException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 에러코드 */
    protected String errorId = null;

    /** 다국어 멘세지 코드 */
    protected String msgId = null;

    /** 에러 메세지 추가 정보 */
    protected String[] msgArgs = null;

    /** 검사하는 필드 이름 id */
    protected String msgNameId;

    protected int statusCode = 500;

    protected String eventType; // event type

    /** 에러 추가 정보 */
    protected transient Map<String, Object> dataMap = null;

    public static class Builder {

        /** 에러코드 */
        private String errorId = null;

        /** 메세지 */
        private String message = null;

        /** 다국어 메세지 아이디 */
        private String msgId = null;

        /** 에러 메세지 추가 정보 */
        private String[] msgArgs = null;

        /** 검사하는 필드 이름 id (다국어 적용 위해서 입력) */
        private String msgNameId;

        private int statusCode = 500;

        private String eventType;

        /** 에러 추가 정보 */
        private Map<String, Object> dataMap = new HashMap<>();

        private Throwable cause;

        public Builder() {}

        public Builder errorId(String errorId) {
            this.errorId = errorId;
            if (this.message == null) {
                this.message = errorId;
            }

            return this;
        }

        public Builder errorCode(ErrorCode errorCode) {
            this.errorId(errorCode.getErrorId());

            this.msgId = errorCode.getMsgId();
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder msgId(String msgId) {
            this.msgId = msgId;
            return this;
        }

        public Builder msgNameId(String msgNameId) {
            this.msgNameId = msgNameId;
            return this;
        }

        public Builder eventType(String eventType) {
            this.eventType = eventType;
            return this;
        }

        public Builder msgArgs(String[] msgArgs) {
            this.msgArgs = copyArgs(msgArgs);

            return this;
        }

        public Builder msgArgs(List<String> argsList) {
            if (argsList != null && !argsList.isEmpty()) {
                this.msgArgs = argsList.toArray(String[]::new);
            }

            return this;
        }

        public Builder statusCode(int statusCode) {
            this.statusCode = statusCode;
            return this;
        }

        public Builder data(String key, String value) {

            if (key != null && value != null) {
                this.dataMap.put(key, value);
            }

            return this;
        }

        public Builder dataMap(Map<String, Object> dataMap) {
            if (dataMap != null) {
                this.dataMap.putAll(dataMap);
            }

            return this;
        }

        public Builder cause(Throwable cause) {
            this.cause = cause;

            if (this.message == null && cause != null) {
                this.message = cause.getMessage();
            }

            return this;
        }

        public CmException build() {
            return new CmException(this);
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder()
                .errorId(errorId)
                .message(getMessage())
                .msgId(msgId)
                .msgArgs(msgArgs)
                .msgNameId(msgNameId)
                .statusCode(statusCode)
                .eventType(eventType)
                .dataMap(dataMap)
                .cause(getCause());
    }

    private CmException(Builder builder) {
        super(builder.message, builder.cause);

        this.errorId = builder.errorId;
        this.msgId = builder.msgId;
        this.msgArgs = copyArgs(builder.msgArgs);
        this.msgNameId = builder.msgNameId;
        this.dataMap = immutableDataMap(builder.dataMap);
        this.statusCode = builder.statusCode;
        this.eventType = builder.eventType;
    }

    public CmException(ErrorCode errorCode) {
        this.errorId = errorCode.getErrorId();
        this.msgId = errorCode.getMsgId();
    }

    public CmException(Throwable cause) {
        this(CmErrorCode.COMMON_ERROR, cause);
    }

    public CmException(CmException e) {
        super(e.getMessage(), e.getCause());

        this.errorId = e.errorId;
        this.msgId = e.msgId;

        this.msgArgs = copyArgs(e.msgArgs);
        this.msgNameId = e.msgNameId;
        this.dataMap = immutableDataMap(e.dataMap);
        this.statusCode = e.statusCode;
        this.eventType = e.eventType;
    }

    public CmException(String msgNameId, ErrorCode errorCode) {
        this(msgNameId, errorCode, null);
    }

    public CmException(ErrorCode errorCode, String msg) {
        super(msg);
        this.errorId = errorCode.getErrorId();
        this.msgId = errorCode.getMsgId();
    }

    public CmException(ErrorCode errorCode, String[] msgArgs) {
        this.msgArgs = copyArgs(msgArgs);

        if (errorCode != null) {
            this.errorId = errorCode.getErrorId();
            this.msgId = errorCode.getMsgId();
        }
    }

    public CmException(String msgNameId, ErrorCode errorCode, String[] msgArgs) {
        this.msgNameId = msgNameId;
        this.msgArgs = copyArgs(msgArgs);

        if (errorCode != null) {
            this.errorId = errorCode.getErrorId();
            this.msgId = errorCode.getMsgId();
        }
    }

    public CmException(ErrorCode errorCode, Throwable cause) {
        super(cause);

        if (errorCode != null) {
            this.errorId = errorCode.getErrorId();
            this.msgId = errorCode.getMsgId();
        } else {
            this.errorId = CmErrorCode.COMMON_ERROR.getErrorId();
            this.msgId = CmErrorCode.COMMON_ERROR.getMsgId();
        }
    }

    public CmException(ErrorCode errorCode, Throwable cause, String eventType) {
        super(cause);

        if (errorCode != null) {
            this.errorId = errorCode.getErrorId();
            this.msgId = errorCode.getMsgId();
        } else {
            this.errorId = CmErrorCode.COMMON_ERROR.getErrorId();
            this.msgId = CmErrorCode.COMMON_ERROR.getMsgId();
        }

        this.eventType = eventType;
    }

    public CmException(ErrorCode errorCode, CmException e) {
        super(e.getMessage(), e.getCause());

        if (errorCode != null) {
            this.errorId = errorCode.getErrorId();
            this.msgId = errorCode.getMsgId();
        } else {
            this.errorId = e.errorId;
            this.msgId = e.msgId;
        }

        this.msgArgs = copyArgs(e.msgArgs);
        this.msgNameId = e.msgNameId;
        this.dataMap = immutableDataMap(e.dataMap);
        this.statusCode = e.statusCode;
        this.eventType = e.eventType;
    }

    public String getErrorId() {
        return errorId;
    }

    public String getMsgId() {
        return msgId;
    }

    public String[] getMsgArgs() {
        return copyArgs(msgArgs);
    }

    public String getMsgNameId() {
        return msgNameId;
    }

    public String getEventType() {
        return eventType;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public Object getData(String key) {
        if (dataMap == null) {
            return null;
        }

        return dataMap.get(key);
    }

    public Map<String, Object> getDataMap() {
        return dataMap == null ? Collections.emptyMap() : dataMap;
    }

    public Map<String, Object> toJson() {
        Map<String, Object> jsonMap = new HashMap<>();

        if (errorId != null) {
            jsonMap.put("errorId", errorId);
        }

        if (msgId != null) {
            jsonMap.put("msgId", msgId);
        }

        if (msgArgs != null && msgArgs.length > 0) {
            jsonMap.put("msgArgs", Arrays.asList(msgArgs.clone()));
        }

        if (msgNameId != null) {
            jsonMap.put("msgNameId", msgNameId);
        }

        if (eventType != null) {
            jsonMap.put("eventType", eventType);
        }

        if (dataMap != null) {
            jsonMap.put("dataMap", dataMap);
        }

        jsonMap.put("statusCode", statusCode);

        return jsonMap;
    }

    @SuppressWarnings("unchecked")
    public static CmException fromJson(Map<String, Object> jsonMap) {
        Object statusCode = jsonMap.get("statusCode");
        return CmException.builder()
                .errorId((String) jsonMap.get("errorId"))
                .msgId((String) jsonMap.get("msgId"))
                .msgArgs((List<String>) jsonMap.get("msgArgs"))
                .msgNameId((String) jsonMap.get("msgNameId"))
                .eventType((String) jsonMap.get("eventType"))
                .statusCode(statusCode instanceof Number number ? number.intValue() : 500)
                .dataMap((Map<String, Object>) jsonMap.get("dataMap"))
                .build();
    }

    private static String[] copyArgs(String[] source) {
        return source == null ? null : source.clone();
    }

    private static Map<String, Object> immutableDataMap(Map<String, Object> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(new HashMap<>(source));
    }

    public static CmException of(Exception e) {
        if (e instanceof CmException) {
            return (CmException) e;
        }

        return new CmException(e);
    }
}
