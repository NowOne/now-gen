package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentReviewRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.persistence.CmsRouteRepository;
import com.nowone.cms.service.CmsContentService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * 조회 쿼리가 서비스 계층의 `SearchParam` 으로 표현되는지 검증한다.
 *
 * <p>파생 쿼리 메서드를 저장소에 두지 않는 규칙(persistence-jpa-guide §4 Step 1)이 실제
 * 조건과 정렬로 지켜지는지 확인한다.</p>
 */
class CmsSearchParamQueryTest {

    /** 리비전 이력 조회는 콘텐츠 조건과 버전 오름차순 정렬을 사용한다. */
    @Test
    void 리비전_이력_조회는_버전_오름차순으로_정렬한다() {
        CmsContentRevisionRepository repository = mock(CmsContentRevisionRepository.class);
        when(repository.list(any(SearchParam.class))).thenReturn(List.of());
        DefaultCmsContentRevisionService service =
                new DefaultCmsContentRevisionService(mock(IdGenerator.class), repository, mock(EventPublisher.class));

        service.listByContent("cnt-1");

        SearchParam searchParam = capture(repository, SearchParam.class);
        assertEquals("cnt-1", searchParam.getColumnMap().get("cntOid"));
        assertEquals(SortOrderType.ASC, searchParam.getSortMap().get("versionNo"));
    }

    /** 리뷰 이력 조회는 콘텐츠 조건과 입력 시각·OID 오름차순 정렬을 사용한다. */
    @Test
    void 리뷰_이력_조회는_입력시각과_OID로_정렬한다() {
        CmsContentReviewRepository repository = mock(CmsContentReviewRepository.class);
        when(repository.list(any(SearchParam.class))).thenReturn(List.of());
        DefaultCmsContentReviewService service =
                new DefaultCmsContentReviewService(mock(IdGenerator.class), repository, mock(EventPublisher.class));

        service.listByContent("cnt-1");

        SearchParam searchParam = capture(repository, SearchParam.class);
        assertEquals("cnt-1", searchParam.getColumnMap().get("cntOid"));
        assertEquals(SortOrderType.ASC, searchParam.getSortMap().get("insertTime"));
        assertEquals(SortOrderType.ASC, searchParam.getSortMap().get("oid"));
    }

    /** 경로 조회는 로케일·경로 조건만 사용한다. 회사는 스키마로 구분하므로 조회 조건이 아니다. */
    @Test
    void 경로_조회는_로케일과_경로만_조건으로_사용한다() {
        CmsRouteRepository repository = mock(CmsRouteRepository.class);
        when(repository.getFirst(any(SearchParam.class))).thenReturn(null);
        DefaultCmsRouteService service = new DefaultCmsRouteService(
                () -> "route",
                repository,
                mock(CmsContentRepository.class),
                mock(CmsContentService.class),
                mock(EventPublisher.class));

        service.resolve("ko-kr", "/a");

        SearchParam searchParam = capture(repository, SearchParam.class);
        Map<String, Object> columns = searchParam.getColumnMap();
        // 회사 컬럼은 제거되었으므로 조회 조건에 포함되지 않는다.
        assertNull(columns.get("compOid"));
        assertEquals("ko-kr", columns.get("cntLocale"));
        assertEquals("/a", columns.get("cntPath"));
    }

    /** 기본 경로 조회는 기본 여부 조건과 등록 순서 정렬을 사용한다. */
    @Test
    void 기본_경로_조회는_기본여부와_등록순서_정렬을_사용한다() {
        CmsRouteRepository repository = mock(CmsRouteRepository.class);
        when(repository.getFirst(any(SearchParam.class))).thenReturn(null);
        when(repository.list(any(SearchParam.class))).thenReturn(List.of());
        DefaultCmsRouteService service = new DefaultCmsRouteService(
                () -> "route",
                repository,
                mock(CmsContentRepository.class),
                mock(CmsContentService.class),
                mock(EventPublisher.class));

        service.resolve(null, "/a");

        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(repository, atLeastOnce()).list(captor.capture());
        // 기본 경로 조회와 전체 경로 조회가 연속되므로 기본 여부 조건이 있는 쪽을 확인한다.
        SearchParam primary = captor.getAllValues().stream()
                .filter(param -> "Y".equals(param.getColumnMap().get("primaryYn")))
                .findFirst()
                .orElseThrow();
        // 회사 컬럼은 제거되었으므로 조회 조건에 포함되지 않는다.
        assertNull(primary.getColumnMap().get("compOid"));
        assertEquals("/a", primary.getColumnMap().get("cntPath"));
        assertEquals(SortOrderType.ASC, primary.getSortMap().get("insertTime"));
        assertEquals(SortOrderType.ASC, primary.getSortMap().get("oid"));
    }

    /** 예약 중복 검사는 콘텐츠·스케줄 키 조건을 사용한다. */
    @Test
    void 예약_중복_검사는_콘텐츠와_스케줄키로_조회한다() {
        CmsContentPubEventRepository repository = mock(CmsContentPubEventRepository.class);
        CmsContentRevisionRepository revisionRepository = mock(CmsContentRevisionRepository.class);
        when(repository.getFirst(any(SearchParam.class))).thenReturn(null);
        when(revisionRepository.get("rev-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("rev-1")
                        .cntOid("cnt-1")
                        .compOid("company")
                        .build());
        CmsContentRepository contentRepository = mock(CmsContentRepository.class);
        when(contentRepository.getForUpdate("cnt-1"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid("cnt-1")
                        .compOid("company")
                        .draftRevOid("rev-1")
                        .build());
        DefaultCmsContentPubEventService service = new DefaultCmsContentPubEventService(
                mock(IdGenerator.class),
                repository,
                mock(EventPublisher.class),
                contentRepository,
                revisionRepository,
                mock(CmsContentService.class));

        service = org.mockito.Mockito.spy(service);
        org.mockito.Mockito.doReturn(true).when(service).schedulingEnabled();
        service.schedule("cnt-1", 99L);

        SearchParam searchParam = capture(repository, SearchParam.class);
        assertEquals("cnt-1", searchParam.getColumnMap().get("cntOid"));
        assertEquals("cnt-1:99", searchParam.getColumnMap().get("schedKey"));
        assertNull(searchParam.getSortMap().get("insertTime"));
    }

    /** 저장소 호출에 전달된 SearchParam 을 잡아 낸다. */
    private <T> SearchParam capture(T repository, Class<SearchParam> type) {
        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(type);
        if (repository instanceof CmsContentRevisionRepository) {
            verify((CmsContentRevisionRepository) repository).list(captor.capture());
        } else if (repository instanceof CmsContentReviewRepository) {
            verify((CmsContentReviewRepository) repository).list(captor.capture());
        } else if (repository instanceof CmsRouteRepository) {
            verify((CmsRouteRepository) repository).getFirst(captor.capture());
        } else if (repository instanceof CmsContentPubEventRepository) {
            verify((CmsContentPubEventRepository) repository).getFirst(captor.capture());
        }
        return captor.getValue();
    }

    /** DTO 참조를 유지해 컴파일 경고를 막는다. */
    @SuppressWarnings("unused")
    private final Class<?>[] usedTypes = {CmsContentReview.DTO.class, CmsRoute.DTO.class, CmsContentPubEvent.DTO.class};
}
