package com.nowone.share.inter.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.cache.impl.DefaultCmCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.cmm.dto.ShareIpFilter;
import com.nowone.share.service.ShareCodeService;
import com.nowone.share.service.ShareConfigService;
import com.nowone.share.service.ShareIpFilterService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ShareModelCacheReloadTest {

    /** 빈 결과를 보관하던 세 키를 제거하면 첫 조회만 저장소를 다시 읽고 이후 조회는 새 값을 재사용한다. */
    @Test
    void firstMissReloadsAllThreeModelKeys() {
        ShareConfigService configs = mock(ShareConfigService.class);
        ShareCodeService codes = mock(ShareCodeService.class);
        ShareIpFilterService ips = mock(ShareIpFilterService.class);
        DefaultCmCache<Object> cache = new DefaultCmCache<>(300L, 1000);
        DefaultShareModelInterService model = new DefaultShareModelInterService(codes, configs, ips, cache);
        cache.put("SHARE_CONFIG_MAP:company", Map.of());
        cache.put("SHARE_CODE:company:kind", Map.of());
        cache.put("COMMON_IP:company", List.of());

        ShareConfig.DTO setting = ShareConfig.DTO
                .builder()
                .configId("key")
                .configValue("new")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        ShareCode.DTO code = ShareCode.DTO
                .builder()
                .oid("code")
                .codeType("kind")
                .codeName("name")
                .sortOrder(1L)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        ShareIpFilter.DTO ip = ShareIpFilter.DTO
                .builder()
                .entityType(CmConst.IpGroupType.COMMON)
                .ipValue("192.0.2.1")
                .build();
        when(configs.list(any(SearchParam.class))).thenReturn(List.of(setting));
        when(codes.list(any(SearchParam.class))).thenReturn(List.of(code));
        when(ips.list(any(SearchParam.class))).thenReturn(List.of(ip));

        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "company"))
                .run(() -> {
                    assertEquals(Map.of(), model.getConfig());
                    assertEquals(Map.of(), model.getCodeMap("kind"));
                    assertEquals(List.of(), model.listCommonIpFilter());
                    cache.remove("SHARE_CONFIG_MAP:company");
                    cache.remove("SHARE_CODE:company:kind");
                    cache.remove("COMMON_IP:company");
                    for (int i = 0; i < 2; i++) {
                        assertEquals(Map.of("key", "new"), model.getConfig());
                        assertEquals(Map.of("code", "name"), model.getCodeMap("kind"));
                        assertEquals(List.of(ip), model.listCommonIpFilter());
                    }
                });

        verify(configs).list(any(SearchParam.class));
        verify(codes).list(any(SearchParam.class));
        verify(ips).list(any(SearchParam.class));
    }

    @Test
    void emptyCommonIpListIsCachedWhenServiceReturnsNull() {
        ShareIpFilterService ips = mock(ShareIpFilterService.class);
        when(ips.list(any(SearchParam.class))).thenReturn(null);
        DefaultShareModelInterService model =
                new DefaultShareModelInterService(null, null, ips, new DefaultCmCache<>(300L, 1000));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "company"))
                .run(() -> {
                    assertEquals(List.of(), model.listCommonIpFilter());
                    assertEquals(List.of(), model.listCommonIpFilter());
                });
        verify(ips).list(any(SearchParam.class));
    }
}
