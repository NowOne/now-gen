package com.nowone.web.mvc.spring.security;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.exception.ErrorCode;
import java.util.HashMap;
import java.util.Map;
import org.springframework.security.core.AuthenticationException;

public class SecurityAuthenticationException extends AuthenticationException {
    private static final long serialVersionUID = 1L;

    protected String errorId;

    protected String msgId;

    protected String[] msgArgs;

    protected String userId;

    protected String compOid;

    public SecurityAuthenticationException(ErrorCode errorCode) {
        this(errorCode, null);
    }

    public SecurityAuthenticationException(ErrorCode errorCode, String userId) {
        this(errorCode, userId, null);
    }

    public SecurityAuthenticationException(ErrorCode errorCode, String userId, String[] msgArgs) {
        super(errorCode.getErrorId());
        this.errorId = errorCode.getErrorId();
        this.msgId = errorCode.getMsgId();
        this.userId = userId;
        this.msgArgs = msgArgs;
    }

    public SecurityAuthenticationException(String msg) {
        super(msg);
    }

    public SecurityAuthenticationException(String msg, Throwable t) {
        super(msg, t);
    }

    public SecurityAuthenticationException(CmException e) {
        this(e, null);
    }

    public SecurityAuthenticationException(CmException e, String userId, String compOid) {
        super(e.getMessage(), e);
        this.errorId = e.getErrorId();
        this.msgId = e.getMsgId();
        this.userId = userId;
        this.compOid = compOid;
        this.msgArgs = e.getMsgArgs();
    }

    public SecurityAuthenticationException(Exception e, String userId) {
        super(e.getMessage(), e);
        this.errorId = CmErrorCode.COMMON_ERROR.getErrorId();
        this.msgId = CmErrorCode.COMMON_ERROR.getMsgId();
        this.userId = userId;
    }

    public String getErrorId() {
        return errorId;
    }

    public String getMsgId() {
        return msgId;
    }

    public String[] getMsgArgs() {
        return msgArgs;
    }

    public String getUserId() {
        return userId;
    }

    public String getCompOid() {
        return compOid;
    }

    public CmException toCmException() {

        Map<String, Object> dataMap = new HashMap<>();
        if (userId != null) {
            dataMap.put("userId", userId);
        }

        if (compOid != null) {
            dataMap.put("compOid", compOid);
        }

        return CmException.builder()
                .errorId(errorId)
                .msgId(msgId)
                .msgArgs(msgArgs)
                .dataMap(dataMap)
                .build();
    }
}
