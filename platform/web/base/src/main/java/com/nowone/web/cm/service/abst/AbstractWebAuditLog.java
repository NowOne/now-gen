package com.nowone.web.cm.service.abst;

import com.nowone.cm.dto.AuditLog;
import com.nowone.cm.exception.CmException;
import java.util.List;
import java.util.Map;

public abstract class AbstractWebAuditLog {

    protected static final Map<String, String> CRYPTO_EVENT_MAP = Map.ofEntries(
            Map.entry("decrypt", AuditLog.Event.SYM_DECRYPT),
            Map.entry("encrypt", AuditLog.Event.SYM_ENCRYPT),
            Map.entry("getEncryptKey", AuditLog.Event.SYM_KEY_GEN),
            Map.entry("decryptPki", AuditLog.Event.PKI_DECRYPT),
            Map.entry("encryptPki", AuditLog.Event.PKI_ENCRYPT),
            Map.entry("generateKeyPair", AuditLog.Event.PKI_KEY_GEN),
            Map.entry("sign", AuditLog.Event.SIGN_GEN),
            Map.entry("verifySign", AuditLog.Event.SIGN_VERIFY),
            Map.entry("getMACHash", AuditLog.Event.MAC_GEN),
            Map.entry("verifyMac", AuditLog.Event.MAC_VERIFY));

    protected void addAuditLog(List<AuditLog.DTO> auditLogList, String eventType, long curTime) {

        AuditLog.DTO alog = AuditLog.DTO
                .builder()
                .success(true)
                .eventType(eventType)
                .eventTime(curTime)
                .build();

        auditLogList.add(alog);
    }

    protected void addErrorAuditLog(List<AuditLog.DTO> auditLogList, String eventType, long curTime, Throwable e) {
        String nameMsgId = null;
        String msgId = null;
        String[] msgArgs = null;

        if (e instanceof CmException) {
            CmException ce = (CmException) e;

            nameMsgId = ce.getMsgNameId();
            msgId = ce.getMsgId();
            msgArgs = ce.getMsgArgs();
        }

        String message = e.getMessage();
        if (message != null && message.length() > 1000) {
            message = message.substring(0, 1000);
        }

        AuditLog.DTO alog = AuditLog.DTO
                .builder()
                .success(false)
                .eventType(eventType)
                .eventTime(curTime)
                .nameMsgId(nameMsgId)
                .msgId(msgId)
                .msgArgs(msgArgs)
                .eventNote(message)
                .build();

        auditLogList.add(alog);
    }

    protected String toCryptoEvent(String name) {
        return CRYPTO_EVENT_MAP.get(name);
    }

    protected String toEventType(String type, String method) {
        if ("CryptoService".equals(type)) {
            return toCryptoEvent(method);
        }

        return null;
    }
}
