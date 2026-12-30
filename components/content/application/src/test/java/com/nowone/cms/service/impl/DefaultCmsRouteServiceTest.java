package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsRouteRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** 저장소 모형으로 라우트 서비스 규칙과 이벤트 발생 여부를 검증한다. */
class DefaultCmsRouteServiceTest {
    private CmsRouteRepository cmsRouteRepository;
    private CmsContentRepository cmsContentRepository;
    private EventPublisher eventPublisher;
    private DefaultCmsRouteService service;

    @BeforeEach
    void 준비한다() {
        cmsRouteRepository = mock(CmsRouteRepository.class);
        cmsContentRepository = mock(CmsContentRepository.class);
        eventPublisher = mock(EventPublisher.class);
        service = new DefaultCmsRouteService(
                () -> "route",
                cmsRouteRepository,
                cmsContentRepository,
                mock(com.nowone.cms.service.CmsContentService.class),
                eventPublisher);
        CmsContent.DTO content =
                CmsContent.DTO.builder().oid("content").compOid("company").build();
        when(cmsContentRepository.getForUpdate("content")).thenReturn(content);
        when(cmsContentRepository.get("content")).thenReturn(content);
        when(cmsRouteRepository.add(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(cmsRouteRepository.edit(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(cmsRouteRepository.findByCntOidAndCntLocaleForUpdate(any(), any())).thenReturn(List.of());
    }

    @Test
    void 점유경로_조회는_정규화없이_정확일치로_찾는다() {
        // 미리보기 토큰 발급 검증이 쓰는 조회 계약이다. 기본 경로 폴백이 없어야 한다.
        when(cmsRouteRepository.getFirst(any(SearchParam.class)))
                .thenReturn(
                        CmsRoute.DTO.builder().oid("route").cntOid("content").build());

        CmsRoute.DTO route = service.findOccupiedPath("ko-kr", "/news/private");

        assertNotNull(route);
        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(cmsRouteRepository).getFirst(captor.capture());
        SearchParam searchParam = captor.getValue();
        // 회사 컬럼은 제거되었으므로 조회 조건에 포함되지 않는다.
        assertNull(searchParam.getColumnMap().get("compOid"));
        assertEquals("ko-kr", searchParam.getColumnMap().get("cntLocale"));
        assertEquals("/news/private", searchParam.getColumnMap().get("cntPath"));
    }

    @Test
    void 경로와_로케일을_정규화하고_기본값은_N이다() {
        // 서비스 반환값이 곧 저장소에 전달된 정규화 명령이다.
        CmsRoute.DTO saved = service.add(command().toBuilder().primaryYn(null).build());
        assertEquals("/a", saved.getCntPath());
        assertEquals("ko-kr", saved.getCntLocale());
        assertEquals("N", saved.getPrimaryYn());
        assertEquals(
                "N", service.add(command().toBuilder().primaryYn(" ").build()).getPrimaryYn());
    }

    @Test
    void 기본_라우트_Y를_등록하면_기존_Y만_내린다() {
        CmsRoute.DTO previous =
                command().toBuilder().oid("previous").primaryYn("Y").build();
        when(cmsRouteRepository.findByCntOidAndCntLocaleForUpdate(any(), any())).thenReturn(List.of(previous));
        service.add(command().toBuilder().primaryYn("Y").build());
        verify(cmsRouteRepository, atLeastOnce())
                .edit(argThat(dto -> "previous".equals(dto.getOid()) && "N".equals(dto.getPrimaryYn())));
    }

    @Test
    void N은_기존_기본값을_유지하고_다른_값은_거부한다() {
        service.add(command());
        verify(cmsRouteRepository, never()).edit(any());
        assertError(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> service.add(command().toBuilder().primaryYn("X").build()));
    }

    @Test
    void 모든_상태의_경로_중복을_거부하되_수정_자신은_허용한다() {
        for (String status : List.of("ENABLED", "DISABLED", "TRASHED", "DELETED")) {
            CmsRoute.DTO previous =
                    command().toBuilder().oid("route").itemStatus(status).build();
            when(cmsRouteRepository.getFirst(any(SearchParam.class))).thenReturn(previous);
            assertError(CmErrorCode.ALREADY_REGISTERED_VALUE, () -> service.add(command()));
            when(cmsRouteRepository.get("route")).thenReturn(previous);
            assertNotNull(service.edit(command().toBuilder().oid("route").build()));
        }
    }

    @Test
    void 비활성화와_재활성화는_경로를_보존하고_멱등이다() {
        CmsRoute.DTO enabled =
                command().toBuilder().oid("route").itemStatus("ENABLED").build();
        when(cmsRouteRepository.findByOidForUpdate("route")).thenReturn(enabled);
        CmsRoute.DTO disabled = service.disable("route");
        assertEquals("DISABLED", disabled.getItemStatus());
        assertEquals(enabled.getCntPath(), disabled.getCntPath());
        when(cmsRouteRepository.findByOidForUpdate("route")).thenReturn(disabled);
        assertSame(disabled, service.disable("route"));
        assertEquals("ENABLED", service.enable("route").getItemStatus());
        when(cmsRouteRepository.findByOidForUpdate("route")).thenReturn(enabled);
        assertSame(enabled, service.enable("route"));
        verify(eventPublisher, times(2)).publish(any(CmsRoute.Event.class));
    }

    @Test
    void 삭제_상태와_미존재를_거부한다() {
        assertError(CmErrorCode.DATA_NOT_FOUND, () -> service.disable("missing"));
        for (String status : List.of("TRASHED", "DELETED")) {
            when(cmsRouteRepository.findByOidForUpdate("route"))
                    .thenReturn(command().toBuilder().itemStatus(status).build());
            assertError(CmErrorCode.INVALID_STATUS, () -> service.disable("route"));
            assertError(CmErrorCode.INVALID_STATUS, () -> service.enable("route"));
        }
        // 회사 소유권 검사는 계약에서 제거되었다. 존재하지 않는 라우트는 DATA_NOT_FOUND 로 구분한다.
        when(cmsRouteRepository.findByOidForUpdate("route")).thenReturn(null);
        assertError(CmErrorCode.DATA_NOT_FOUND, () -> service.disable("route"));
    }

    @Test
    void 필수_콘텐츠_입력을_검증한다() {
        // 수정에서도 소유권 오류보다 필수 입력 검증 오류가 우선해야 한다.
        assertError(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> service.edit(command().toBuilder().cntOid(" ").build()));
        assertError(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> service.add(command().toBuilder().cntOid(null).build()));
        // 회사는 스키마로 구분하므로 회사 값은 검증하지 않는다.
        assertDoesNotThrow(() -> service.add(command().toBuilder().compOid(null).build()));
        assertDoesNotThrow(() -> service.add(command().toBuilder().compOid(" ").build()));
        when(cmsContentRepository.getForUpdate("content")).thenReturn(null);
        assertError(CmErrorCode.DATA_NOT_FOUND, () -> service.add(command()));
        // 같은 스키마 안의 데이터는 같은 회사이므로 회사 값 차이는 소유권 오류가 아니다.
        when(cmsContentRepository.getForUpdate("content"))
                .thenReturn(CmsContent.DTO.builder().compOid("other").build());
        assertDoesNotThrow(() -> service.add(command()));
    }

    /** 공통 저장 명령을 만든다. */
    private CmsRoute.DTO command() {
        return CmsRoute.DTO
                .builder()
                .compOid("company")
                .cntOid("content")
                .cntPath("/a/")
                .cntLocale("ko_KR")
                .primaryYn("N")
                .itemStatus("ENABLED")
                .build();
    }

    /** 도메인 오류 코드를 예외 메시지가 아닌 식별자로 검증한다. */
    private void assertError(CmErrorCode code, Runnable work) {
        assertEquals(
                code.getErrorId(), assertThrows(CmException.class, work::run).getErrorId());
    }
}
