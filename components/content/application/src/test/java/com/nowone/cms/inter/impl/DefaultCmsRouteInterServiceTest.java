package com.nowone.cms.inter.impl;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.service.CmsRouteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** 해석 공개 계약은 입력·결과·권한 오류를 변형하지 않고 업무 서비스에 위임한다. */
@ExtendWith(MockitoExtension.class)
class DefaultCmsRouteInterServiceTest {
    @Mock
    private CmsRouteService cmsRouteService;

    private DefaultCmsRouteInterService interService;

    /** 테스트마다 독립 위임 객체를 구성한다. */
    @BeforeEach
    void 준비한다() {
        interService = new DefaultCmsRouteInterService(cmsRouteService);
    }

    @Test
    void 입력과_전체_해석_결과를_그대로_위임한다() {
        // 정규화도 업무 서비스의 책임이므로 원문을 그대로 전달해야 한다.
        CmsRoute.ResolveResult result = new CmsRoute.ResolveResult(
                CmsRoute.DTO.builder().oid("route").build(),
                CmsContent.DTO.builder().oid("content").build());
        when(cmsRouteService.resolve("KO_KR", "/a/")).thenReturn(result);
        assertSame(result, interService.resolve("KO_KR", "/a/"));
        verify(cmsRouteService).resolve("KO_KR", "/a/");
    }

    @Test
    void 선택_로케일과_해석_실패_null을_보존한다() {
        when(cmsRouteService.resolve(null, "/missing")).thenReturn(null);
        assertNull(interService.resolve(null, "/missing"));
        verify(cmsRouteService).resolve(null, "/missing");
    }

    @Test
    void 권한_오류는_변환하지_않는다() {
        CmException denied = new CmException(CmErrorCode.ACCESS_DENIED);
        when(cmsRouteService.resolve("ko", "/a")).thenThrow(denied);
        assertSame(denied, assertThrows(CmException.class, () -> interService.resolve("ko", "/a")));
    }
}
