package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.cmm.dto.CmsPreviewToken;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.cmm.util.CmsPreviewTokenHash;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.persistence.CmsPreviewTokenRepository;
import com.nowone.cms.service.CmsRouteService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * {@link DefaultCmsPreviewTokenService} 의 발급·검증·폐기·목록 규칙 검증.
 *
 * <p>§5.10.2(원문 미저장) · §5.10.3(scope 정확 일치) · §5.10.4(발급 시 경로 검증) ·
 * §5.10.5(만료·폐기) · §5.10.6(오류 통합) 규칙을 고정한다.</p>
 */
class DefaultCmsPreviewTokenServiceTest {

    private static final String COMP_OID = "company-1";
    private static final String CNT_OID = "cnt-1";
    private static final String LOCALE = "ko-kr";
    private static final String PATH = "/news/private";

    private IdGenerator idGenerator;
    private CmsPreviewTokenRepository repository;
    private EventPublisher eventPublisher;
    private CmsRouteService cmsRouteService;
    private CmsContentRepository cmsContentRepository;
    private CmsContentRevisionRepository cmsContentRevisionRepository;
    private DefaultCmsPreviewTokenService service;

    @BeforeEach
    void 준비한다() {
        idGenerator = mock(IdGenerator.class);
        repository = mock(CmsPreviewTokenRepository.class);
        eventPublisher = mock(EventPublisher.class);
        cmsRouteService = mock(CmsRouteService.class);
        cmsContentRepository = mock(CmsContentRepository.class);
        cmsContentRevisionRepository = mock(CmsContentRevisionRepository.class);

        when(idGenerator.id()).thenReturn("token-oid-1");
        when(repository.add(any(CmsPreviewToken.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.edit(any(CmsPreviewToken.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service = new DefaultCmsPreviewTokenService(
                idGenerator,
                repository,
                eventPublisher,
                cmsRouteService,
                cmsContentRepository,
                cmsContentRevisionRepository,
                selfProvider());
    }

    /** 자기 참조를 지연 조회하는 빈을 흉내낸다. */
    private ObjectProvider<CmsPreviewTokenWriter> selfProvider() {
        ObjectProvider<CmsPreviewTokenWriter> provider = mock(ObjectProvider.class);
        // 서비스가 생성된 뒤에 참조되도록 지연 평가한다.
        when(provider.getObject()).thenAnswer(invocation -> service);
        return provider;
    }

    /** 경로가 콘텐츠를 가리키는 상태로 만든다. */
    private void 경로를_점유한다(String cntOid) {
        when(cmsRouteService.findOccupiedPath(LOCALE, PATH))
                .thenReturn(CmsRoute.DTO
                        .builder()
                        .oid("route-1")
                        .compOid(COMP_OID)
                        .cntOid(cntOid)
                        .build());
    }

    /** 발급은 원문을 반환하고 저장 행에는 해시만 남긴다. */
    @Test
    void 발급은_원문을_반환하고_저장에는_해시만_남긴다() {
        경로를_점유한다(CNT_OID);

        CmsPreviewToken.Issued issued = service.issue(CNT_OID, LOCALE, PATH, null);

        ArgumentCaptor<CmsPreviewToken.DTO> captor = ArgumentCaptor.forClass(CmsPreviewToken.DTO.class);
        verify(repository).add(captor.capture());
        CmsPreviewToken.DTO saved = captor.getValue();

        assertNotEquals(issued.getToken(), saved.getTokenHash());
        assertEquals(CmsPreviewTokenHash.hash(issued.getToken()), saved.getTokenHash());
        assertEquals(CNT_OID, saved.getCntOid());
        assertEquals(LOCALE, saved.getCntLocale());
        assertEquals(PATH, saved.getCntPath());
        assertEquals("ENABLED", saved.getItemStatus());
    }

    /** 경로가 없으면 발급을 거부한다. */
    @Test
    void 경로가_없으면_발급을_거부한다() {
        when(cmsRouteService.findOccupiedPath(LOCALE, PATH)).thenReturn(null);

        CmException exception = assertThrows(CmException.class, () -> service.issue(CNT_OID, LOCALE, PATH, null));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
    }

    /** 경로가 다른 콘텐츠를 가리키면 발급을 거부한다. */
    @Test
    void 경로가_다른_콘텐츠를_가리키면_발급을_거부한다() {
        경로를_점유한다("cnt-other");

        CmException exception = assertThrows(CmException.class, () -> service.issue(CNT_OID, LOCALE, PATH, null));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    /** 해시 유일 충돌이 나면 새 토큰으로 한 번 재시도한다. */
    @Test
    void 해시_충돌은_재시도한다() {
        경로를_점유한다(CNT_OID);
        when(repository.add(any(CmsPreviewToken.DTO.class)))
                .thenThrow(new DataIntegrityViolationException("uq_now_cms_preview_token_hash"))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CmsPreviewToken.Issued issued = service.issue(CNT_OID, LOCALE, PATH, null);

        assertNotEquals(null, issued.getToken());
        verify(repository, org.mockito.Mockito.times(2)).add(any(CmsPreviewToken.DTO.class));
    }

    /** 유효한 토큰은 scope 가 일치하면 검증된다. */
    @Test
    void 유효한_토큰은_검증된다() {
        String token = CmsPreviewTokenHash.generateToken();
        when(repository.getFirst(any(SearchParam.class))).thenReturn(발급된_토큰(token, "ENABLED", Long.MAX_VALUE));
        경로를_점유한다(CNT_OID);

        CmsPreviewToken.Validated validated = service.validate(token, LOCALE, PATH);

        assertEquals(CNT_OID, validated.getCntOid());
        assertEquals(LOCALE, validated.getCntLocale());
        assertEquals(PATH, validated.getCntPath());
    }

    /** 만료된 토큰은 거부된다. */
    @Test
    void 만료된_토큰은_거부한다() {
        String token = CmsPreviewTokenHash.generateToken();
        when(repository.getFirst(any(SearchParam.class))).thenReturn(발급된_토큰(token, "ENABLED", 1L));

        CmException exception = assertThrows(CmException.class, () -> service.validate(token, LOCALE, PATH));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    /** 폐기된 토큰은 거부된다. */
    @Test
    void 폐기된_토큰은_거부한다() {
        String token = CmsPreviewTokenHash.generateToken();
        when(repository.getFirst(any(SearchParam.class))).thenReturn(발급된_토큰(token, "DISABLED", Long.MAX_VALUE));

        CmException exception = assertThrows(CmException.class, () -> service.validate(token, LOCALE, PATH));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    /** 변조된 토큰은 거부된다. */
    @Test
    void 변조된_토큰은_거부한다() {
        CmException exception = assertThrows(CmException.class, () -> service.validate("짧은값", LOCALE, PATH));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    /** 하위 경로로의 우회는 거부된다. */
    @Test
    void 하위_경로_우회는_거부한다() {
        String token = CmsPreviewTokenHash.generateToken();
        when(repository.getFirst(any(SearchParam.class))).thenReturn(발급된_토큰(token, "ENABLED", Long.MAX_VALUE));

        CmException exception =
                assertThrows(CmException.class, () -> service.validate(token, LOCALE, "/news/private/deeper"));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }

    /** 폐기는 상태를 비활성화하고 감사 정보를 남긴다. */
    @Test
    void 폐기는_비활성화하고_감사정보를_남긴다() {
        CmsPreviewToken.DTO dto = 발급된_토큰(CmsPreviewTokenHash.generateToken(), "ENABLED", Long.MAX_VALUE);
        when(repository.get("token-oid-1")).thenReturn(dto);

        CmsPreviewToken.DTO revoked = service.revoke("token-oid-1", "user-1");

        ArgumentCaptor<CmsPreviewToken.DTO> captor = ArgumentCaptor.forClass(CmsPreviewToken.DTO.class);
        verify(repository).edit(captor.capture());

        assertEquals("DISABLED", revoked.getItemStatus());
        assertEquals("user-1", revoked.getDeleteUser());
        assertEquals("DISABLED", captor.getValue().getItemStatus());
    }

    /** 회사 값이 달라도 토큰은 폐기된다. 회사는 스키마로 구분하므로 소유권 비교가 없다. */
    @Test
    void 회사_값이_달라도_토큰은_폐기된다() {
        CmsPreviewToken.DTO dto = 발급된_토큰(CmsPreviewTokenHash.generateToken(), "ENABLED", Long.MAX_VALUE).toBuilder()
                .compOid("company-other")
                .build();
        when(repository.get("token-oid-1")).thenReturn(dto);

        CmsPreviewToken.DTO revoked = service.revoke("token-oid-1", "user-1");

        assertEquals("DISABLED", revoked.getItemStatus());
        verify(repository).edit(any(CmsPreviewToken.DTO.class));
    }

    /** 활성 목록 조회는 회사·상태 조건과 만료 시각 정렬을 사용한다. */
    @Test
    void 활성목록은_회사와_상태로_조회한다() {
        when(repository.list(any(SearchParam.class))).thenReturn(List.of());

        service.listActive();

        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(repository).list(captor.capture());
        SearchParam searchParam = captor.getValue();

        assertEquals("ENABLED", searchParam.getColumnMap().get("itemStatus"));
        assertEquals(SortOrderType.ASC, searchParam.getSortMap().get("expireTime"));
        // 만료는 시간 판정이므로 활성 목록은 아직 만료되지 않은 행만 포함한다.
        assertEquals(
                OpType.GT,
                searchParam.getColumnList().stream()
                        .filter(column -> "expireTime".equals(column.getColumn()))
                        .findFirst()
                        .orElseThrow()
                        .getOpType());
    }

    /** 만료 목록 조회는 만료 시각 조건을 사용한다. */
    @Test
    void 만료목록은_만료시각_조건으로_조회한다() {
        when(repository.list(any(SearchParam.class))).thenReturn(List.of());

        service.listExpired();

        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(repository).list(captor.capture());
        SearchParam searchParam = captor.getValue();

        assertEquals(SortOrderType.ASC, searchParam.getSortMap().get("expireTime"));
        assertEquals(
                OpType.LE,
                searchParam.getColumnList().stream()
                        .filter(column -> "expireTime".equals(column.getColumn()))
                        .findFirst()
                        .orElseThrow()
                        .getOpType());
    }

    // SCENE 미리보기 실행용 재검증 =========================================================

    /** 실행 가능한 최소 정상 Scene JSON. */
    private static final String RUNNABLE_SCENE = """
            {
              "schemaVersion": "1.0", "id": "virtual-shop", "name": "가상 쇼핑몰",
              "scene": {
                "world": {"width": 30, "height": 20},
                "viewport": {"width": 1920, "height": 1080},
                "projection": {"type": "isometric"}
              },
              "assets": [{"id": "bg", "type": "image", "url": "/assets/bg.webp"}],
              "objects": [{"id": "background", "visual": {"type": "image", "asset": "bg"}}]
            }
            """;

    /** 불완전 초안 Scene JSON. 실행용 검증 기준으로는 실행 불가이다. */
    private static final String INCOMPLETE_SCENE = """
            {"schemaVersion": "1.0", "id": "draft", "objects": [{"id": "only-object"}]}
            """;

    /** SCENE 콘텐츠의 미리보기는 실행용 검증을 통과한 정의만 허용한다. */
    @Test
    void SCENE_미리보기는_실행가능한_정의만_허용한다() {
        String token = CmsPreviewTokenHash.generateToken();
        when(repository.getFirst(any(SearchParam.class))).thenReturn(발급된_토큰(token, "ENABLED", Long.MAX_VALUE));
        경로를_점유한다(CNT_OID);
        SCENE_콘텐츠를_놓는다("rev-1");

        when(cmsContentRevisionRepository.get("rev-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("rev-1")
                        .cntBody(RUNNABLE_SCENE)
                        .build());

        CmsPreviewToken.Validated validated = service.validate(token, LOCALE, PATH);
        assertEquals(CNT_OID, validated.getCntOid());

        // 실행 불가 정의(불완전 초안)는 미리보기에서 거부된다.
        when(cmsContentRevisionRepository.get("rev-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("rev-1")
                        .cntBody(INCOMPLETE_SCENE)
                        .build());

        CmException exception = assertThrows(CmException.class, () -> service.validate(token, LOCALE, PATH));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
    }

    /** SCENE 이 아니면 미리보기에서 본문을 재검증하지 않는다. */
    @Test
    void SCENE가_아니면_미리보기_본문을_재검증하지_않는다() {
        String token = CmsPreviewTokenHash.generateToken();
        when(repository.getFirst(any(SearchParam.class))).thenReturn(발급된_토큰(token, "ENABLED", Long.MAX_VALUE));
        경로를_점유한다(CNT_OID);

        when(cmsContentRepository.get(CNT_OID))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid(CNT_OID)
                        .cntType(CmsConst.ContentType.POST)
                        .draftRevOid("rev-1")
                        .build());

        assertDoesNotThrow(() -> service.validate(token, LOCALE, PATH));
        verify(cmsContentRevisionRepository, never()).get(any());
    }

    /** 변조된 토큰은 SCENE 미리보기에서도 같은 오류로 거부된다(미인가 차단). */
    @Test
    void 변조된_토큰은_Scene_미리보기에서도_같은_오류로_거부한다() {
        String token = CmsPreviewTokenHash.generateToken();
        경로를_점유한다(CNT_OID);
        SCENE_콘텐츠를_놓는다("rev-1");

        // 변조된 원문의 해시로는 저장 행을 찾지 못한다.
        when(repository.getFirst(any(SearchParam.class))).thenReturn(null);

        // 미인가(변조) 요청은 본문 재검증 전에 토큰 검증에서 거부된다.
        CmException exception = assertThrows(CmException.class, () -> service.validate(token + "X", LOCALE, PATH));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
        verify(cmsContentRepository, never()).get(any());
    }

    /**
     * SCENE 유형 콘텐츠 행을 흉내낸다.
     *
     * @param draftRevOid 작업중 리비전 OID
     */
    private void SCENE_콘텐츠를_놓는다(String draftRevOid) {
        when(cmsContentRepository.get(CNT_OID))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid(CNT_OID)
                        .cntType(CmsConst.ContentType.SCENE)
                        .draftRevOid(draftRevOid)
                        .build());
    }

    /** 저장 행을 만든다. */
    private CmsPreviewToken.DTO 발급된_토큰(String token, String itemStatus, Long expireTime) {
        return CmsPreviewToken.DTO
                .builder()
                .oid("token-oid-1")
                .compOid(COMP_OID)
                .cntOid(CNT_OID)
                .cntLocale(LOCALE)
                .cntPath(PATH)
                .tokenHash(CmsPreviewTokenHash.hash(token))
                .expireTime(expireTime)
                .itemStatus(itemStatus)
                .build();
    }
}
