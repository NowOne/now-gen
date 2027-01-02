package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.cache.impl.DefaultCmCache;
import com.nowone.cm.context.*;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import java.util.*;
import org.junit.jupiter.api.Test;

class CacheOperationsTest {
    /** 같은 분류를 두 회사와 인증 키에 채우고 관리자 범위·통계·감사를 확인한다. */
    @Test
    void isolated() {
        DefaultCmCache<Object> cache = new DefaultCmCache<>();
        List<String> keys = List.of(
                "SHARE_CODE:A:city", "SHARE_CODE:B:city", "SHARE_CODE:A:currency", "TOKEN:A", "SHARE_CONFIG_MAP:A");
        keys.forEach(k -> cache.put(k, "private"));
        LoggedInfoService login = mock(LoggedInfoService.class);
        CmUserInfo actor = CmUserInfo.builder().oid("operator").compOid("A").build();
        when(login.isLogin()).thenReturn(true);
        when(login.loginUser()).thenReturn(actor);
        CacheOperations service = new CacheOperations(
                cache,
                Optional.of(login),
                Optional.of((id, path) -> id.equals("operator") && path.equals("GQL:ShareSolidCacheMutation.remove")));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "s", "A", "schemaA"))
                .run(() -> {
                    assertThrows(CmException.class, () -> service.clear("B", CacheOperations.Scope.CODE, "city"));
                    assertThrows(CmException.class, () -> service.clear("A", CacheOperations.Scope.CODE, "city:TOKEN"));
                    assertEquals(5, cache.keys().size());
                    service.clear("A", CacheOperations.Scope.CODE, "city");
                    assertTrue(cache.get(keys.getFirst()).isEmpty());
                    assertTrue(cache.keys().containsAll(keys.subList(1, 5)));
                    assertEquals(
                            1, service.stats("A", CacheOperations.Scope.CODE).cleared());
                    assertEquals("operator", service.history("A").getLast().actor());
                    assertThrows(CmException.class, () -> service.history("B"));
                    when(login.loginUser())
                            .thenReturn(actor.toBuilder().oid("reader").build());
                    assertThrows(CmException.class, () -> service.clear("A", CacheOperations.Scope.CONFIG, null));
                    assertThrows(CmException.class, () -> service.stats("A", CacheOperations.Scope.CODE));
                    assertTrue(cache.get("SHARE_CONFIG_MAP:A").isPresent());
                });
    }
}
