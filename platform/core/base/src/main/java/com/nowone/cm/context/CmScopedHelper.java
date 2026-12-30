package com.nowone.cm.context;

public final class CmScopedHelper {

    private CmScopedHelper() {}

    public static final ScopedValue<CmRequestContext> CTX = ScopedValue.newInstance();

    /** 이력 저장 시 DB NOT NULL 제약을 만족하기 위한 합성 세션 ID. */
    public static final String SYSTEM_SESSION_ID = "NO-SESSION";

    /** 이력 저장 시 DB NOT NULL 제약을 만족하기 위한 합성 요청 ID. */
    public static final String SYSTEM_REQUEST_ID = "NO-REQUEST";

    public static CmRequestContext ctx() {
        if (!CTX.isBound()) {
            return null;
        }

        return CTX.get();
    }

    /**
     * 바인딩된 요청 컨텍스트를 반환하고, 없으면 DB NOT NULL 제약을 만족하는 합성 값으로 새 컨텍스트를 만든다.
     * 미바인딩 상태에서는 호출마다 별도 컨텍스트를 반환하므로, 각 호출에서 이력에 처음 발급하는 순번은 항상 1이다.
     *
     * @return 바인딩된 요청 컨텍스트 또는 이번 호출을 위해 생성한 합성 컨텍스트
     */
    public static CmRequestContext ctxOrSystem() {
        CmRequestContext context = ctx();
        return context != null ? context : new CmRequestContext(SYSTEM_REQUEST_ID, SYSTEM_SESSION_ID, null);
    }

    public static void setSchemaId(String tenantId) {
        if (!CTX.isBound() || tenantId == null) {
            return;
        }

        ctx().setSchemaId(tenantId);
    }

    public static void event(String msg) {

        if (!CTX.isBound() || msg == null) {
            return;
        }

        ctx().addEvent(msg);
    }
}
