package com.nowone.cm.context;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

class CmRequestContextTest {

    @Test
    void issuesSequentialNumbersWithinRequest() {
        CmRequestContext context = new CmRequestContext("request-1", "session-1", "company-1");

        // 같은 요청에서 이력을 연속으로 기록하면 순번은 1부터 하나씩 증가한다.
        assertEquals(1, context.nextRequestSeq());
        assertEquals(2, context.nextRequestSeq());
        assertEquals(3, context.nextRequestSeq());
    }

    @Test
    void prefersBoundContextOverSystemContext() {
        CmRequestContext context = new CmRequestContext("request-1", "session-1", "company-1");

        // 같은 스레드에 바인딩하면 합성 값이나 복사본이 아니라 요청의 원래 컨텍스트를 사용한다.
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> assertSame(context, CmScopedHelper.ctxOrSystem()));
    }

    @Test
    void usesSentinelIdentifiersWithoutBoundContext() {
        assertNull(CmScopedHelper.ctx());
        CmRequestContext context = CmScopedHelper.ctxOrSystem();

        // 미바인딩 상태에서도 필수 식별자는 채우되 실제 요청 스코프에 컨텍스트를 바인딩하지 않는다.
        assertNotNull(context);
        assertEquals(CmScopedHelper.SYSTEM_SESSION_ID, context.getSessionId());
        assertEquals(CmScopedHelper.SYSTEM_REQUEST_ID, context.getRequestId());
        assertNull(context.getCompOid());
        assertNull(CmScopedHelper.ctx());
    }

    @Test
    void startsEachSystemContextSequenceAtOne() {
        CmRequestContext first = CmScopedHelper.ctxOrSystem();
        assertEquals(1, first.nextRequestSeq());

        // 요청이 없으면 미바인딩 호출끼리 상태를 공유하지 않아 각 합성 컨텍스트의 첫 순번은 항상 1이다.
        CmRequestContext second = CmScopedHelper.ctxOrSystem();
        assertNotSame(first, second);
        assertEquals(1, second.nextRequestSeq());
    }

    @Test
    void startsWithEmptySchemaAndKeepsRequestIdentifiers() {
        CmRequestContext context = new CmRequestContext("request-1", "session-1", "company-1");

        // 스키마를 지정하지 않은 요청도 식별자를 보존하며, 스키마 기본값은 null이 아닌 빈 문자열이다.
        assertEquals("", context.getSchemaId());
        assertEquals("request-1", context.getRequestId());
        assertEquals("session-1", context.getSessionId());
        assertEquals("company-1", context.getCompOid());
    }

    @Test
    void ignoresNullAndBlankSchemaIds() {
        CmRequestContext context = new CmRequestContext("request-1", "session-1", "company-1", null, 42L);

        context.setSchemaId("tenant_a");
        assertEquals("tenant_a", context.getSchemaId());

        // 유효한 스키마를 설정한 뒤에도 null이나 공백으로 해당 값을 지울 수 없다.
        context.setSchemaId(null);
        assertEquals("tenant_a", context.getSchemaId());
        context.setSchemaId("  ");
        assertEquals("tenant_a", context.getSchemaId());
        assertEquals(42L, context.getStartedTime());
    }

    @Test
    void keepsEventsInInsertionOrder() {
        CmRequestContext context = new CmRequestContext("request-1", "session-1", "company-1");

        context.addEvent("e1");
        context.addEvent("e2");

        // 이벤트 큐를 비우지 않고 순회해 추가 순서가 유지되는지 확인한다.
        assertIterableEquals(List.of("e1", "e2"), context.events);
    }

    @Test
    void returnsBoundInstanceOnlyWithinScope() {
        CmRequestContext context = new CmRequestContext("request-1", "session-1", "company-1");

        // run과 call 모두 복사본이 아닌 동일 인스턴스를 반환하며, 범위를 벗어나면 바인딩이 해제된다.
        assertNull(CmScopedHelper.ctx());
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> assertSame(context, CmScopedHelper.ctx()));
        assertNull(CmScopedHelper.ctx());
        assertSame(context, ScopedValue.where(CmScopedHelper.CTX, context).call(CmScopedHelper::ctx));
        assertNull(CmScopedHelper.ctx());
    }

    @Test
    void updatesSchemaOnlyWhenContextIsBound() {
        CmRequestContext context = new CmRequestContext("request-1", "session-1", "company-1");

        // 미바인딩 호출은 예외를 던지거나 컨텍스트를 생성하지 않는다.
        assertDoesNotThrow(() -> CmScopedHelper.setSchemaId("x"));
        assertNull(CmScopedHelper.ctx());
        assertEquals("", context.getSchemaId());

        // 같은 호출을 바인딩 안에서 실행하면 원래 인스턴스의 스키마가 바뀐다.
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> CmScopedHelper.setSchemaId("x"));
        assertEquals("x", context.getSchemaId());
    }

    @Test
    void ignoresEventWhenContextIsNotBound() {
        // 미바인딩 상태에서는 이벤트 기록을 요청해도 예외가 나거나 컨텍스트가 생성되지 않는다.
        assertNull(CmScopedHelper.ctx());
        assertDoesNotThrow(() -> CmScopedHelper.event("m"));
        assertNull(CmScopedHelper.ctx());
    }
}
