package com.nowone.cm.context;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class CmRequestContext {

    private final String requestId;
    private final String sessionId;
    private volatile String compOid;
    private final long startedTime;
    private final AtomicInteger requestSeq = new AtomicInteger();

    public final AtomicReference<String> schemaRef = new AtomicReference<>("");

    public final ConcurrentLinkedQueue<String> events = new ConcurrentLinkedQueue<>();

    public CmRequestContext(String requestId, String sessionId, String compOid) {
        this(requestId, sessionId, compOid, null);
    }

    public CmRequestContext(String requestId, String sessionId, String compOid, String schemaId) {
        this(requestId, sessionId, compOid, schemaId, 0);
    }

    public CmRequestContext(String requestId, String sessionId, String compOid, String schemaId, long startedTime) {
        this.requestId = requestId;
        this.sessionId = sessionId;
        this.compOid = compOid;

        if (startedTime == 0) {
            this.startedTime = System.currentTimeMillis();
        } else {
            this.startedTime = startedTime;
        }

        if (schemaId != null) {
            setSchemaId(schemaId);
        }
    }

    public String getRequestId() {
        return requestId;
    }

    /**
     * 요청 내 이력 기록에 사용할 다음 순번을 발급한다.
     *
     * @return 1부터 시작하는 요청 단위 순번
     */
    public int nextRequestSeq() {
        return requestSeq.incrementAndGet();
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getCompOid() {
        return compOid;
    }

    public void setCompOid(String compOid) {
        this.compOid = compOid;
    }

    public long getStartedTime() {
        return startedTime;
    }

    public String getSchemaId() {
        return schemaRef.get();
    }

    public void setSchemaId(String schemaId) {
        if (schemaId != null && !schemaId.isBlank()) {
            schemaRef.set(schemaId);
        }
    }

    public void addEvent(String msg) {
        events.add(msg);
    }
}
