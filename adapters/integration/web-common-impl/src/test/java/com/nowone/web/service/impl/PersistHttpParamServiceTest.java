package com.nowone.web.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.share.inter.SharePersistCacheInterService;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/** DB는 mock 경계이며 실제 Persist 어댑터가 원자적 API만 호출하고 세션 사본을 폐기하는지 검증한다. */
class PersistHttpParamServiceTest {
    @Test
    void implicitRemovalUsesRequestGroupAndCannotRestoreDeletedRow() {
        // 세션 group 없이 요청 group으로 저장한 범용 맵은 implicit 삭제 후 DB에서도 복원되지 않는다.
        SharePersistCacheInterService cache = mock(SharePersistCacheInterService.class);
        Map<String, String> database = new HashMap<>();
        doAnswer(invocation -> {
                    database.put(invocation.getArgument(0), invocation.getArgument(2));
                    return null;
                })
                .when(cache)
                .set(anyString(), eq(CmParam.SESSION_HTTP_PARAM_MAP), anyString(), anyLong());
        when(cache.removeAndGet(anyString(), eq(CmParam.SESSION_HTTP_PARAM_MAP)))
                .thenAnswer(invocation -> database.remove(invocation.getArgument(0)));
        when(cache.get(anyString(), eq(CmParam.SESSION_HTTP_PARAM_MAP)))
                .thenAnswer(invocation -> database.get(invocation.getArgument(0)));
        PersistHttpParamService service = new PersistHttpParamService(cache, 600);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter(CmParam.PARAM_CM_CACHE_GROUP_ID, "request-group");
        Map<String, String> values = Map.of("param", "value");
        service.setParamMap(request, values);
        assertNull(request.getSession().getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID));
        assertTrue(database.containsKey("request-group"));
        assertEquals(values, service.removeParamMap(request));
        assertTrue(database.isEmpty());
        assertNull(service.getParamMap(request));
        verify(cache).removeAndGet("request-group", CmParam.SESSION_HTTP_PARAM_MAP);
    }

    @Test
    void implicitRemovalPrefersExistingSessionGroupOverRequestGroup() {
        // 기존 세션 group은 요청 group보다 우선하며 다른 group의 DB 행은 삭제하지 않는다.
        SharePersistCacheInterService cache = mock(SharePersistCacheInterService.class);
        Map<String, String> database = new HashMap<>();
        Map<String, String> values = Map.of("param", "session-value");
        database.put("session-group", JsonUtil.objectToString(values));
        database.put("request-group", JsonUtil.objectToString(Map.of("param", "other-value")));
        when(cache.removeAndGet(anyString(), eq(CmParam.SESSION_HTTP_PARAM_MAP)))
                .thenAnswer(invocation -> database.remove(invocation.getArgument(0)));
        PersistHttpParamService service = new PersistHttpParamService(cache, 600);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter(CmParam.PARAM_CM_CACHE_GROUP_ID, "request-group");
        request.getSession().setAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID, "session-group");
        request.getSession().setAttribute(CmParam.SESSION_HTTP_PARAM_MAP, values);
        assertEquals(values, service.removeParamMap(request));
        assertFalse(database.containsKey("session-group"));
        assertTrue(database.containsKey("request-group"));
        assertNull(request.getSession().getAttribute(CmParam.SESSION_HTTP_PARAM_MAP));
        verify(cache).removeAndGet("session-group", CmParam.SESSION_HTTP_PARAM_MAP);
        verify(cache, never()).removeAndGet("request-group", CmParam.SESSION_HTTP_PARAM_MAP);
    }

    @Test
    void returnsAuthoritativeStringAndSerializedMapWhileDeletingBothCopies() {
        // 저장 시 생성된 DB 문자열을 atomic remove로 꺼내고 오래된 세션 값은 반환하지 않는다.
        SharePersistCacheInterService cache = mock(SharePersistCacheInterService.class);
        Map<String, String> database = new HashMap<>();
        doAnswer(invocation -> {
                    database.put(invocation.getArgument(1), invocation.getArgument(2));
                    return null;
                })
                .when(cache)
                .set(anyString(), anyString(), anyString(), anyLong());
        when(cache.removeAndGet(eq("group"), anyString()))
                .thenAnswer(invocation -> database.remove(invocation.getArgument(1)));
        PersistHttpParamService service = new PersistHttpParamService(cache, 600);
        MockHttpServletRequest request = new MockHttpServletRequest();
        service.set(request, "group", "text", "DB-original");
        request.getSession().setAttribute("text", "stale-local");
        assertEquals("DB-original", service.remove(request, "group", "text"));
        assertNull(request.getSession().getAttribute("text"));
        service.setMap(request, "group", "map", Map.of("key", "value"));
        assertEquals(Map.of("key", "value"), JsonUtil.toStringMap(service.remove(request, "group", "map")));
        assertNull(request.getSession().getAttribute("map"));
        service.setParamMap(request, "group", Map.of("param", "value"));
        assertEquals(Map.of("param", "value"), service.removeParamMap(request, "group"));
        assertNull(request.getSession().getAttribute(CmParam.SESSION_HTTP_PARAM_MAP));
        assertTrue(database.isEmpty());
        verify(cache, never()).get(anyString(), anyString());
        verify(cache, never()).remove(anyString(), anyString());
    }

    @Test
    void absentOrFailedDatabaseTakeNeverFallsBackAndAlwaysClearsSession() {
        // DB 부재/기술 오류는 세션의 유효해 보이는 인증 흐름으로 대체할 수 없다.
        SharePersistCacheInterService cache = mock(SharePersistCacheInterService.class);
        PersistHttpParamService service = new PersistHttpParamService(cache, 600);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession().setAttribute("flow", "stale");
        assertNull(service.remove(request, "group", "flow"));
        assertNull(request.getSession().getAttribute("flow"));
        request.getSession().setAttribute("flow", "stale");
        IllegalStateException failure = new IllegalStateException("database unavailable");
        when(cache.removeAndGet("group", "flow")).thenThrow(failure);
        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.remove(request, "group", "flow")));
        assertNull(request.getSession().getAttribute("flow"));
        verify(cache, never()).get(anyString(), anyString());
    }

    @Test
    void parseFailureStillDeletesBothCopiesAndNullKeysNeverReachDatabase() {
        // 형식 오류는 삭제 후 발생하고 null key/group은 영속 계층으로 전달하지 않는다.
        SharePersistCacheInterService cache = mock(SharePersistCacheInterService.class);
        PersistHttpParamService service = new PersistHttpParamService(cache, 600);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession().setAttribute(CmParam.SESSION_HTTP_PARAM_MAP, Map.of("local", "stale"));
        when(cache.removeAndGet("group", CmParam.SESSION_HTTP_PARAM_MAP)).thenReturn("not-json");
        assertThrows(RuntimeException.class, () -> service.removeParamMap(request, "group"));
        assertNull(request.getSession().getAttribute(CmParam.SESSION_HTTP_PARAM_MAP));
        clearInvocations(cache);
        request.getSession().setAttribute("flow", "stale");
        assertNull(service.remove(request, null, "flow"));
        assertNull(service.remove(request, "group", null));
        assertNull(request.getSession().getAttribute("flow"));
        verifyNoInteractions(cache);
        MockHttpServletRequest noSession = new MockHttpServletRequest();
        assertNull(service.remove(noSession, "group", "missing"));
        assertNull(noSession.getSession(false));
    }
}
