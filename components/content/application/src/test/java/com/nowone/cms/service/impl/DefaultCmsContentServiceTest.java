package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.AttachmentMedia;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentReviewRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.persistence.CmsContentTaxonRepository;
import com.nowone.cms.service.CmsContentMediaRefService;
import com.nowone.cms.service.CmsContentReviewService;
import com.nowone.cms.service.CmsContentRevisionService;
import com.nowone.cms.service.util.CmsContentGuard;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

/**
 * {@link DefaultCmsContentService} 의 도메인 규칙 검증.
 *
 * <p>리비전 없이 콘텐츠를 저장할 수 없고, 저장할 때마다 새 버전의 리비전과 작업중 리비전 포인터가
 * 함께 움직이며, 서비스중 리비전 포인터는 일반 저장 경로에서 바뀌지 않는다.</p>
 *
 * <p>{@code add} 와 {@code edit} 는 리비전 9개 필드가 담긴 단일 {@code CmsContent.DTO} 를 받고,
 * 항상 새 리비전 1건을 만든다.</p>
 */
@ExtendWith(MockitoExtension.class)
class DefaultCmsContentServiceTest {

    private static final String COMP_OID = "company-1";

    private static final String USER_OID = "user-1";

    private static final String CONTENT_OID = "content-1";

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private CmsContentRepository repository;

    @Mock
    private CmsContentRevisionRepository revisionRepository;

    @Mock
    private CmsContentReviewRepository reviewRepository;

    @Mock
    private CmsContentRevisionService revisionService;

    @Mock
    private CmsContentReviewService reviewService;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private CmsContentTaxonRepository contentTaxonRepository;

    @Mock
    private CmsContentPubEventRepository reservations;

    @Mock
    private CmsContentMediaRefService mediaRefs;

    @Mock
    private ObjectProvider<AttachmentMedia> files;

    private DefaultCmsContentService service;

    private int oidSequence;

    @BeforeEach
    void setUp() {
        service = new DefaultCmsContentService(
                idGenerator,
                repository,
                revisionRepository,
                reviewRepository,
                revisionService,
                reviewService,
                eventPublisher,
                contentTaxonRepository,
                reservations,
                Optional.empty(),
                Optional.empty(),
                mediaRefs,
                files);

        oidSequence = 0;
    }

    @Test
    void 최초_저장은_버전1_리비전을_만들고_작업중_포인터를_연결한다() {
        when(idGenerator.id()).thenReturn(CONTENT_OID, "revision-1");
        when(revisionRepository.add(any()))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("revision-1")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .versionNo(1)
                        .build());
        when(repository.add(any()))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        CmsContent.DTO saved = service.add(command(null));

        assertEquals(CONTENT_OID, saved.getOid());

        ArgumentCaptor<CmsContentRevision.DTO> revisionCaptor = ArgumentCaptor.forClass(CmsContentRevision.DTO.class);
        verify(revisionRepository).add(revisionCaptor.capture());
        CmsContentRevision.DTO revision = revisionCaptor.getValue();

        assertEquals(1, revision.getVersionNo());
        assertEquals(CONTENT_OID, revision.getCntOid());
        assertEquals(CmConst.ItemStatus.ENABLED, revision.getItemStatus());
        assertEquals(CmsContentGuard.DEFAULT_BODY_FORMAT, revision.getBodyFormat());
        assertEquals("본문", revision.getCntBody());

        ArgumentCaptor<CmsContent.DTO> contentCaptor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(repository).add(contentCaptor.capture());
        CmsContent.DTO content = contentCaptor.getValue();

        assertEquals("revision-1", content.getDraftRevOid());
        assertNull(content.getLiveRevOid());
        assertEquals(CmsConst.ContentStatus.DRAFT, content.getCntStatus());
        assertEquals(USER_OID, content.getOwnerUserOid());

        verify(repository, never()).getForUpdate(anyString());
    }

    @Test
    void 수정은_다음_버전번호_리비전을_만들고_서비스중_포인터를_보존한다() {
        when(idGenerator.id()).thenReturn("revision-2");
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.DRAFT));
        when(revisionRepository.findMaxVersionNo(CONTENT_OID)).thenReturn(1);
        when(revisionRepository.add(any()))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("revision-2")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .versionNo(2)
                        .build());
        when(repository.edit(any()))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        service.edit(command(CONTENT_OID));

        ArgumentCaptor<CmsContentRevision.DTO> revisionCaptor = ArgumentCaptor.forClass(CmsContentRevision.DTO.class);
        verify(revisionRepository).add(revisionCaptor.capture());
        assertEquals(2, revisionCaptor.getValue().getVersionNo());

        ArgumentCaptor<CmsContent.DTO> contentCaptor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(repository).edit(contentCaptor.capture());
        CmsContent.DTO content = contentCaptor.getValue();

        assertEquals("revision-2", content.getDraftRevOid());
        assertEquals("live-1", content.getLiveRevOid());
        assertEquals(CmsConst.ContentStatus.DRAFT, content.getCntStatus());
    }

    @Test
    void 수정은_활성_분류_매핑의_리비전을_새_작업중_리비전으로_옮긴다() {
        when(idGenerator.id()).thenReturn("revision-2");
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.DRAFT));
        when(revisionRepository.findMaxVersionNo(CONTENT_OID)).thenReturn(1);
        when(revisionRepository.add(any()))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("revision-2")
                        .cntOid(CONTENT_OID)
                        .versionNo(2)
                        .build());
        when(repository.edit(any()))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        service.edit(command(CONTENT_OID));

        // 관리자 화면의 분류별 목록은 매핑의 rev_oid 로 리비전 내용을 찾으므로 함께 옮겨야 한다.
        verify(contentTaxonRepository).updateRevOidByCntOid(eq(CONTENT_OID), eq("revision-2"), any());
    }

    @Test
    void 최초_저장은_분류_매핑의_리비전을_옮기지_않는다() {
        when(idGenerator.id()).thenReturn(CONTENT_OID, "revision-1");
        when(revisionRepository.add(any()))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("revision-1")
                        .cntOid(CONTENT_OID)
                        .versionNo(1)
                        .build());
        when(repository.add(any()))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        service.add(command(null));

        verify(contentTaxonRepository, never()).updateRevOidByCntOid(anyString(), anyString(), any());
    }

    @Test
    void 게시중_콘텐츠는_새_작업으로_되돌아갈_수_있고_서비스중_포인터를_보존한다() {
        when(idGenerator.id()).thenReturn("revision-2");
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.PUBLISHED));
        when(revisionRepository.findMaxVersionNo(CONTENT_OID)).thenReturn(1);
        when(revisionRepository.add(any()))
                .thenReturn(CmsContentRevision.DTO.builder().oid("revision-2").build());
        when(repository.edit(any()))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        service.edit(command(CONTENT_OID));

        ArgumentCaptor<CmsContent.DTO> contentCaptor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(repository).edit(contentCaptor.capture());

        assertEquals("live-1", contentCaptor.getValue().getLiveRevOid());
        assertEquals(CmsConst.ContentStatus.DRAFT, contentCaptor.getValue().getCntStatus());
    }

    @Test
    void 저장_결과에는_새_리비전의_본문과_SEO가_담긴다() {
        when(idGenerator.id()).thenReturn(CONTENT_OID, "revision-1");
        when(revisionRepository.add(any()))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("revision-1")
                        .bodyFormat("MARKDOWN")
                        .cntBody("본문")
                        .seoTitle("SEO 제목")
                        .changeNote("변경 메모")
                        .build());
        when(repository.add(any()))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        CmsContent.DTO saved = service.add(command(null));

        assertEquals("MARKDOWN", saved.getBodyFormat());
        assertEquals("본문", saved.getCntBody());
        assertEquals("SEO 제목", saved.getSeoTitle());
        assertEquals("변경 메모", saved.getChangeNote());
    }

    @Test
    void 예상_작업중_리비전이_다르면_충돌로_거부한다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.DRAFT));

        CmsContent.DTO command =
                command(CONTENT_OID).toBuilder().draftRevOid("draft-0").build();

        CmException exception = assertThrows(CmException.class, () -> service.edit(command));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(revisionRepository, never()).add(any());
    }

    @Test
    void 회사_값이_달라도_콘텐츠는_저장된다() {
        // 회사는 스키마로 구분하므로 DTO 의 회사 값 차이는 소유권 오류가 아니다.
        when(repository.getForUpdate(CONTENT_OID))
                .thenReturn(existingContent(CmsConst.ContentStatus.DRAFT).toBuilder()
                        .compOid("company-other")
                        .build());
        when(idGenerator.id()).thenReturn("revision-2");
        when(revisionRepository.findMaxVersionNo(CONTENT_OID)).thenReturn(1);
        when(revisionRepository.add(any()))
                .thenReturn(CmsContentRevision.DTO.builder().oid("revision-2").build());
        when(repository.edit(any()))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        service.edit(command(CONTENT_OID));

        verify(repository).edit(any());
    }

    @Test
    void 삭제된_콘텐츠는_저장할_수_없다() {
        when(repository.getForUpdate(CONTENT_OID))
                .thenReturn(existingContent(CmsConst.ContentStatus.DRAFT).toBuilder()
                        .itemStatus(CmConst.ItemStatus.DELETED)
                        .build());

        CmException exception = assertThrows(CmException.class, () -> service.edit(command(CONTENT_OID)));

        assertEquals(CmErrorCode.INVALID_STATUS.getErrorId(), exception.getErrorId());
    }

    @Test
    void 리뷰중과_보관중_콘텐츠는_저장할_수_없다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.REVIEW));

        CmException reviewException = assertThrows(CmException.class, () -> service.edit(command(CONTENT_OID)));
        assertEquals(CmErrorCode.INVALID_STATUS.getErrorId(), reviewException.getErrorId());

        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.ARCHIVED));

        CmException archivedException = assertThrows(CmException.class, () -> service.edit(command(CONTENT_OID)));
        assertEquals(CmErrorCode.INVALID_STATUS.getErrorId(), archivedException.getErrorId());
    }

    @Test
    void 필수값이_없으면_거부한다() {
        CmsContent.DTO base = command(null);

        assertThrows(
                CmException.class,
                () -> service.add(base.toBuilder().cntType(null).build()));

        assertThrows(
                CmException.class,
                () -> service.add(base.toBuilder().cntBody(null).build()));

        assertThrows(
                CmException.class,
                () -> service.add(base.toBuilder().cntTitle(null).build()));

        assertThrows(
                CmException.class,
                () -> service.add(base.toBuilder().ownerUserOid(null).build()));

        // 회사는 스키마로 구분하므로 회사 값은 검증하지 않는다.
        when(idGenerator.id()).thenReturn(CONTENT_OID, "revision-1");
        when(revisionRepository.add(any()))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("revision-1")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .versionNo(1)
                        .build());
        when(repository.add(any()))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        assertDoesNotThrow(() -> service.add(base.toBuilder().compOid(null).build()));
    }

    @Test
    void 최초_저장에_콘텐츠_OID가_있으면_거부한다() {
        CmException exception = assertThrows(CmException.class, () -> service.add(command(CONTENT_OID)));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(revisionRepository, never()).add(any());
    }

    @Test
    void 수정_저장에_콘텐츠_OID가_없으면_거부한다() {
        CmException exception = assertThrows(CmException.class, () -> service.edit(command(null)));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(revisionRepository, never()).add(any());
    }

    @Test
    void 단건_조회는_작업중_리비전의_본문을_채운다() {
        when(repository.get(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.DRAFT));
        when(revisionRepository.get("draft-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("draft-1")
                        .bodyFormat("MARKDOWN")
                        .cntBody("작업중 본문")
                        .seoTitle("작업중 SEO")
                        .build());

        CmsContent.DTO content = service.get(CONTENT_OID);

        assertEquals("MARKDOWN", content.getBodyFormat());
        assertEquals("작업중 본문", content.getCntBody());
        assertEquals("작업중 SEO", content.getSeoTitle());
    }

    @Test
    void 소유권을_검증한_조회도_작업중_리비전의_본문을_채운다() {
        when(repository.get(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.DRAFT));
        when(revisionRepository.get("draft-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("draft-1")
                        .cntBody("작업중 본문")
                        .build());

        CmsContent.DTO content = service.getContent(CONTENT_OID);

        assertEquals("작업중 본문", content.getCntBody());
    }

    @Test
    void 목록_조회는_본문을_채우지_않는다() {
        when(repository.list(any())).thenReturn(List.of(existingContent(CmsConst.ContentStatus.DRAFT)));

        List<CmsContent.DTO> contents = service.list(new SearchParam());

        // 목록 조회는 N+1 조회와 본문 TEXT 로딩을 피하기 위해 리비전을 조회하지 않는다.
        assertNull(contents.get(0).getCntBody());
        verify(revisionRepository, never()).get(anyString());
    }

    @Test
    void 서비스중_콘텐츠는_서비스중_리비전의_본문을_채운다() {
        when(repository.get(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.PUBLISHED));
        when(revisionRepository.get("live-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("live-1")
                        .cntOid(CONTENT_OID)
                        .itemStatus("ENABLED")
                        .cntBody("게시된 본문")
                        .build());

        CmsContent.DTO content = service.getLiveContent(CONTENT_OID);

        assertEquals("게시된 본문", content.getCntBody());
    }

    @Test
    void 공개_제목과_요약도_현재_초안이_아닌_발행본을_따른다() {
        when(repository.get(CONTENT_OID))
                .thenReturn(existingContent(CmsConst.ContentStatus.DRAFT).toBuilder()
                        .cntTitle("미공개 제목")
                        .cntSummary("미공개 요약")
                        .build());
        when(revisionRepository.get("live-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("live-1")
                        .cntOid(CONTENT_OID)
                        .cntTitle("게시 제목")
                        .itemStatus("ENABLED")
                        .cntSummary(null)
                        .cntBody("게시 본문")
                        .build());

        var live = service.getLiveContent(CONTENT_OID);

        assertNull(live.getDraftRevOid());
        assertEquals(CmsConst.ContentStatus.PUBLISHED, live.getCntStatus());
        assertEquals("게시 제목", live.getCntTitle());
        assertNull(live.getCntSummary());
        assertEquals("게시 본문", live.getCntBody());
        verify(revisionRepository, never()).get("draft-1");
    }

    /** 공개본이 없으면 초안의 제목과 요약도 외부로 내보내지 않는다. */
    @Test
    void 아직_게시되지_않았으면_메타도_공개하지_않는다() {
        when(repository.get(CONTENT_OID))
                .thenReturn(existingContent(CmsConst.ContentStatus.DRAFT).toBuilder()
                        .liveRevOid(null)
                        .build());

        CmsContent.DTO content = service.getLiveContent(CONTENT_OID);

        assertNull(content);
        verify(revisionRepository, never()).get("live-1");
    }

    /** 서로 다른 공개 범위의 파일이 있는 이전 리비전을 선택하면 원본의 참조만 복사하고 공개본은 유지한다. */
    @Test
    void restoreSelectedMediaAndCancelSchedule() {
        CmsContent.DTO current = existingContent(CmsConst.ContentStatus.DRAFT);
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(current);
        CmsContentRevision.DTO old = CmsContentRevision.DTO
                .builder()
                .oid("older")
                .cntOid(CONTENT_OID)
                .cntTitle("이전 글")
                .cntBody("이전 본문")
                .ogImageMediaOid("picture")
                .itemStatus("ENABLED")
                .build();
        when(revisionRepository.get("older")).thenReturn(old);
        when(mediaRefs.listByRevision(CONTENT_OID, "older"))
                .thenReturn(List.of(
                        CmsContentMediaRef.DTO
                                .builder()
                                .fieldKey("editor_public_cover")
                                .mediaOid("picture")
                                .build(),
                        CmsContentMediaRef.DTO
                                .builder()
                                .fieldKey("editor_private_file")
                                .mediaOid("pdf")
                                .build()));
        AttachmentMedia storage = mock(AttachmentMedia.class);
        when(files.getIfAvailable()).thenReturn(storage);
        when(storage.editor("picture", USER_OID))
                .thenReturn(new AttachmentMedia.File("picture", "봄", 2, "image/png", null, null, false));
        when(storage.editor("pdf", USER_OID))
                .thenReturn(new AttachmentMedia.File("pdf", "계약서", 5, "application/pdf", null, null, false));
        CmsContentPubEvent.DTO schedule = CmsContentPubEvent.DTO
                .builder()
                .oid("waiting")
                .pubStatus("SCHEDULED")
                .build();
        when(reservations.active(CONTENT_OID)).thenReturn(schedule).thenReturn(null);
        when(reservations.edit(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(idGenerator.id()).thenReturn("new");
        when(revisionRepository.add(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.edit(any())).thenAnswer(invocation -> invocation.getArgument(0));
        CmsContent.DTO saved = service.restore(CONTENT_OID, "older", "draft-1", USER_OID);
        assertEquals("이전 글", saved.getCntTitle());
        assertEquals("이전 본문", saved.getCntBody());
        assertEquals("picture", saved.getOgImageMediaOid());
        assertEquals("live-1", saved.getLiveRevOid());
        assertEquals("new", saved.getDraftRevOid());
        verify(mediaRefs).bindFile(CONTENT_OID, "new", "editor_public_cover", "picture");
        verify(mediaRefs).bindFile(CONTENT_OID, "new", "editor_private_file", "pdf");
        ArgumentCaptor<CmsContentPubEvent.DTO> changed = ArgumentCaptor.forClass(CmsContentPubEvent.DTO.class);
        verify(reservations).edit(changed.capture());
        assertEquals("CANCELED", changed.getValue().getPubStatus());
    }

    /** 다른 글의 버전과 이미 회수된 첨부가 있는 버전을 각각 선택해도 이력과 예약은 변경되지 않는다. */
    @Test
    void restoreRejectsForeignRevisionAndRevokedFiles() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.PUBLISHED));
        CmsContentRevision.DTO foreign = CmsContentRevision.DTO
                .builder()
                .oid("old")
                .cntOid("other")
                .itemStatus("ENABLED")
                .build();
        when(revisionRepository.get("old"))
                .thenReturn(foreign, foreign.toBuilder().cntOid(CONTENT_OID).build());
        assertThrows(CmException.class, () -> service.restore(CONTENT_OID, "old", "draft-1", USER_OID));
        when(mediaRefs.list(any()))
                .thenReturn(List.of(CmsContentMediaRef.DTO
                        .builder()
                        .fieldKey("editor_public_file")
                        .build()));
        assertEquals(
                "recoveryMediaUnavailable",
                assertThrows(CmException.class, () -> service.restore(CONTENT_OID, "old", "draft-1", USER_OID))
                        .getMsgNameId());
        verify(revisionRepository, never()).add(any());
        verify(reservations, never()).edit(any());
        verify(repository, never()).edit(any());
    }

    /** 대표 이미지나 본문 참조가 없거나 다른 회사의 파일이라 읽을 수 없으면 복원 저장 전 거절한다. */
    @Test
    void restoreRequiresEveryImageAndFileAccess() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.PUBLISHED));
        CmsContentRevision.DTO old = CmsContentRevision.DTO
                .builder()
                .oid("old")
                .cntOid(CONTENT_OID)
                .cntTitle("사진")
                .bodyFormat("HTML")
                .cntBody("<img data-media-oid='outside'>")
                .itemStatus("ENABLED")
                .build();
        when(revisionRepository.get("old"))
                .thenReturn(
                        old.toBuilder().cntBody("글").ogImageMediaOid("missing").build(), old, old);
        for (int i = 0; i < 2; i++)
            assertEquals(
                    "recoveryMediaUnavailable",
                    assertThrows(CmException.class, () -> service.restore(CONTENT_OID, "old", "draft-1", USER_OID))
                            .getMsgNameId());
        when(mediaRefs.listByRevision(CONTENT_OID, "old"))
                .thenReturn(List.of(CmsContentMediaRef.DTO
                        .builder()
                        .fieldKey("editor_private_body")
                        .mediaOid("outside")
                        .build()));
        AttachmentMedia storage = mock(AttachmentMedia.class);
        when(files.getIfAvailable()).thenReturn(storage);
        when(storage.editor("outside", USER_OID)).thenThrow(new CmException(CmErrorCode.ACCESS_DENIED));
        assertEquals(
                "recoveryMediaUnavailable",
                assertThrows(CmException.class, () -> service.restore(CONTENT_OID, "old", "draft-1", USER_OID))
                        .getMsgNameId());
        verify(revisionRepository, never()).add(any());
    }

    @Test
    void 삭제는_논리_삭제로_처리하고_삭제_이벤트를_발행한다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.DRAFT));
        when(repository.remove(any()))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid(CONTENT_OID)
                        .itemStatus(CmConst.ItemStatus.DELETED)
                        .build());

        CmsContent.DTO removed = service.remove(
                CmsContent.DTO.builder().oid(CONTENT_OID).updateUser(USER_OID).build());

        assertEquals(CmConst.ItemStatus.DELETED, removed.getItemStatus());
        verify(eventPublisher).publish(any(CmsContent.Event.class));
    }

    @Test
    void 발행_전환은_서비스중_포인터와_게시_상태를_함께_바꾼다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.REVIEW));
        when(revisionRepository.get("revision-2"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("revision-2")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .build());
        when(repository.publishLiveRevision(CONTENT_OID, "revision-2"))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        service.publishRevision(CONTENT_OID, "revision-2");

        verify(repository).publishLiveRevision(CONTENT_OID, "revision-2");
    }

    @Test
    void 리뷰중이_아닌_콘텐츠는_발행할_수_없다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.DRAFT));

        CmException exception =
                assertThrows(CmException.class, () -> service.publishRevision(CONTENT_OID, "revision-2"));

        assertEquals(CmErrorCode.INVALID_STATUS.getErrorId(), exception.getErrorId());
        verify(repository, never()).publishLiveRevision(anyString(), anyString());
    }

    @Test
    void 발행_전환은_다른_콘텐츠의_리비전을_거부한다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.REVIEW));
        when(revisionRepository.get("revision-other"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("revision-other")
                        .compOid(COMP_OID)
                        .cntOid("content-other")
                        .build());

        CmException exception =
                assertThrows(CmException.class, () -> service.publishRevision(CONTENT_OID, "revision-other"));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
        verify(repository, never()).publishLiveRevision(anyString(), anyString());
    }

    @Test
    void 리비전_이력_조회는_콘텐츠_존재를_검증한다() {
        when(repository.get(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.DRAFT));
        when(revisionService.listByContent(CONTENT_OID)).thenReturn(List.of());

        service.listRevisions(CONTENT_OID);

        verify(revisionService).listByContent(CONTENT_OID);

        // 소유권 비교는 없으므로 존재하지 않는 콘텐츠만 DATA_NOT_FOUND 로 구분한다.
        when(repository.get(CONTENT_OID)).thenReturn(null);

        CmException exception = assertThrows(CmException.class, () -> service.listRevisions(CONTENT_OID));
        assertEquals(CmErrorCode.DATA_NOT_FOUND.getErrorId(), exception.getErrorId());
    }

    /**
     * 저장 명령을 만든다.
     *
     * @param contentOid 콘텐츠 OID. 최초 저장이면 null
     * @return 저장 명령
     */
    private CmsContent.DTO command(String contentOid) {
        return CmsContent.DTO
                .builder()
                .oid(contentOid)
                .compOid(COMP_OID)
                .ownerUserOid(USER_OID)
                .cntType("POST")
                .cntTitle("제목")
                .cntSummary("요약")
                .cntBody("본문")
                // 편집 시에는 편집 시작 시점의 draft 를 전달해야 한다. 최초 저장은 draft 가 없다.
                .draftRevOid(contentOid == null ? null : "draft-1")
                .build();
    }

    /**
     * 기존 콘텐츠 상태를 만든다.
     *
     * @param cntStatus 콘텐츠 상태
     * @return 기존 콘텐츠
     */
    private CmsContent.DTO existingContent(String cntStatus) {
        return CmsContent.DTO
                .builder()
                .oid(CONTENT_OID)
                .compOid(COMP_OID)
                .ownerUserOid(USER_OID)
                .cntType("POST")
                .cntStatus(cntStatus)
                .cntTitle("제목")
                .draftRevOid("draft-1")
                .liveRevOid("live-1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
    }

    @Test
    void 즉시발행은_게시판글_POST만_허용한다() {
        // 공식 콘텐츠(PAGE/DOC)는 다른 사람이 승인해야 하므로 즉시 발행할 수 없다.
        when(repository.getForUpdate(CONTENT_OID))
                .thenReturn(existingContent(CmsConst.ContentStatus.DRAFT).toBuilder()
                        .cntType("PAGE")
                        .build());

        CmException exception =
                assertThrows(CmException.class, () -> service.publishImmediately(CONTENT_OID, USER_OID));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        // 발행으로 넘어가지 않는다.
        verify(repository, never()).publishLiveRevision(any(), any());
        verify(reviewRepository, never()).add(any());
    }

    @Test
    void 이미_공개된_콘텐츠도_게시판글이_아니면_거부한다() {
        // 정책이 화면이 아니라 도메인에 묶여 있어야 한다.
        when(repository.getForUpdate(CONTENT_OID))
                .thenReturn(existingContent(CmsConst.ContentStatus.PUBLISHED).toBuilder()
                        .cntType("PAGE")
                        .build());

        CmException exception =
                assertThrows(CmException.class, () -> service.publishImmediately(CONTENT_OID, USER_OID));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
    }

    @Test
    void 저장_이벤트를_발행한다() {
        when(idGenerator.id()).thenReturn(CONTENT_OID, "revision-1");
        when(revisionRepository.add(any()))
                .thenReturn(CmsContentRevision.DTO.builder().oid("revision-1").build());
        when(repository.add(any()))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        service.add(command(null));

        verify(eventPublisher).publish(any(CmsContent.Event.class));
        verify(eventPublisher).publish(any(CmsContentRevision.Event.class));
    }

    @Test
    void 리뷰_제출은_작성중_콘텐츠를_리뷰중으로_바꾸고_이력을_남긴다() {
        when(idGenerator.id()).thenReturn("review-1");
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.DRAFT));
        when(repository.edit(any())).thenReturn(existingContent(CmsConst.ContentStatus.REVIEW));
        when(reviewRepository.add(any()))
                .thenReturn(CmsContentReview.DTO.builder().oid("review-1").build());

        service.submitReview(CONTENT_OID, USER_OID);

        ArgumentCaptor<CmsContent.DTO> contentCaptor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(repository).edit(contentCaptor.capture());
        assertEquals(CmsConst.ContentStatus.REVIEW, contentCaptor.getValue().getCntStatus());

        ArgumentCaptor<CmsContentReview.DTO> reviewCaptor = ArgumentCaptor.forClass(CmsContentReview.DTO.class);
        verify(reviewRepository).add(reviewCaptor.capture());
        CmsContentReview.DTO review = reviewCaptor.getValue();

        assertEquals("review-1", review.getOid());
        assertEquals(CmsConst.ReviewType.SUBMIT, review.getReviewType());
        assertEquals(CONTENT_OID, review.getCntOid());
        assertEquals(USER_OID, review.getReviewerOid());
        assertEquals(CmsConst.ContentStatus.DRAFT, review.getFromStatus());
        assertEquals(CmsConst.ContentStatus.REVIEW, review.getToStatus());
        assertEquals(CmConst.ItemStatus.ENABLED, review.getItemStatus());
    }

    @Test
    void 리뷰_제출은_리뷰중_콘텐츠를_거부한다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.REVIEW));

        CmException exception = assertThrows(CmException.class, () -> service.submitReview(CONTENT_OID, USER_OID));

        assertEquals(CmErrorCode.INVALID_STATUS.getErrorId(), exception.getErrorId());
        verify(reviewRepository, never()).add(any());
    }

    @Test
    void 작성자는_자기_콘텐츠를_승인할_수_없다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.REVIEW));

        CmException exception =
                assertThrows(CmException.class, () -> service.approveReview(CONTENT_OID, USER_OID, null));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
        verify(reviewRepository, never()).add(any());
    }

    @Test
    void 반려에는_피드백이_필수다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.REVIEW));

        CmException exception =
                assertThrows(CmException.class, () -> service.rejectReview(CONTENT_OID, "reviewer-1", "  "));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(reviewRepository, never()).add(any());
    }

    @Test
    void 리뷰_승인은_서비스중_포인터를_옮기고_이력을_남긴다() {
        when(idGenerator.id()).thenReturn("review-1");
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.REVIEW));
        when(revisionRepository.get("draft-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("draft-1")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .build());
        when(repository.publishLiveRevision(CONTENT_OID, "draft-1"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid(CONTENT_OID)
                        .cntStatus(CmsConst.ContentStatus.PUBLISHED)
                        .build());
        when(reviewRepository.add(any()))
                .thenReturn(CmsContentReview.DTO.builder().oid("review-1").build());

        service.approveReview(CONTENT_OID, "reviewer-1", "승인합니다");

        verify(repository).publishLiveRevision(CONTENT_OID, "draft-1");
        verify(repository, never()).edit(any());

        ArgumentCaptor<CmsContentReview.DTO> reviewCaptor = ArgumentCaptor.forClass(CmsContentReview.DTO.class);
        verify(reviewRepository).add(reviewCaptor.capture());

        assertEquals(CmsConst.ReviewType.APPROVE, reviewCaptor.getValue().getReviewType());
        assertEquals(CmsConst.ContentStatus.REVIEW, reviewCaptor.getValue().getFromStatus());
        assertEquals(CmsConst.ContentStatus.PUBLISHED, reviewCaptor.getValue().getToStatus());
        assertEquals("승인합니다", reviewCaptor.getValue().getFeedback());
        assertEquals("reviewer-1", reviewCaptor.getValue().getReviewerOid());
    }

    @Test
    void 승인할_작업중_리비전이_없으면_거부한다() {
        CmsContent.DTO content = existingContent(CmsConst.ContentStatus.REVIEW).toBuilder()
                .draftRevOid(null)
                .build();
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(content);

        CmException exception =
                assertThrows(CmException.class, () -> service.approveReview(CONTENT_OID, "reviewer-1", null));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(reviewRepository, never()).add(any());
    }

    @Test
    void 리뷰_반려는_작성중으로_되돌리고_이력을_남긴다() {
        when(idGenerator.id()).thenReturn("review-1");
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.REVIEW));
        when(repository.edit(any())).thenReturn(existingContent(CmsConst.ContentStatus.DRAFT));
        when(reviewRepository.add(any()))
                .thenReturn(CmsContentReview.DTO.builder().oid("review-1").build());

        service.rejectReview(CONTENT_OID, "reviewer-1", "제목을 수정해 주십시오");

        ArgumentCaptor<CmsContentReview.DTO> reviewCaptor = ArgumentCaptor.forClass(CmsContentReview.DTO.class);
        verify(reviewRepository).add(reviewCaptor.capture());

        assertEquals(CmsConst.ReviewType.REJECT, reviewCaptor.getValue().getReviewType());
        assertEquals(CmsConst.ContentStatus.REVIEW, reviewCaptor.getValue().getFromStatus());
        assertEquals(CmsConst.ContentStatus.DRAFT, reviewCaptor.getValue().getToStatus());
        assertEquals("제목을 수정해 주십시오", reviewCaptor.getValue().getFeedback());
    }

    @Test
    void 관리자_즉시발행은_자기리뷰를_우회해_공개하고_이력을_남긴다() {
        when(idGenerator.id()).thenReturn("review-1", "review-2");
        // publishImmediately → review(SUBMIT) → review(APPROVE) → publishRevision 순서의 잠금 조회.
        when(repository.getForUpdate(CONTENT_OID))
                .thenReturn(
                        existingContent(CmsConst.ContentStatus.DRAFT),
                        existingContent(CmsConst.ContentStatus.DRAFT),
                        existingContent(CmsConst.ContentStatus.REVIEW),
                        existingContent(CmsConst.ContentStatus.REVIEW));
        when(repository.edit(any())).thenReturn(existingContent(CmsConst.ContentStatus.REVIEW));
        when(revisionRepository.get("draft-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("draft-1")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .build());
        when(repository.publishLiveRevision(CONTENT_OID, "draft-1"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid(CONTENT_OID)
                        .cntStatus(CmsConst.ContentStatus.PUBLISHED)
                        .build());
        when(reviewRepository.add(any()))
                .thenReturn(CmsContentReview.DTO.builder().oid("review-1").build());

        service.publishImmediately(CONTENT_OID, USER_OID);

        verify(repository).publishLiveRevision(CONTENT_OID, "draft-1");

        ArgumentCaptor<CmsContentReview.DTO> reviewCaptor = ArgumentCaptor.forClass(CmsContentReview.DTO.class);
        verify(reviewRepository, times(2)).add(reviewCaptor.capture());

        // DRAFT → REVIEW → PUBLISHED 두 단계 전이의 이력이 남는다.
        assertEquals(
                CmsConst.ReviewType.SUBMIT, reviewCaptor.getAllValues().get(0).getReviewType());
        assertEquals(
                CmsConst.ReviewType.APPROVE, reviewCaptor.getAllValues().get(1).getReviewType());
        assertEquals(USER_OID, reviewCaptor.getAllValues().get(1).getReviewerOid());
    }

    @Test
    void 이미_리뷰중인_콘텐츠는_제출단계를_건너뛰고_승인만_한다() {
        when(idGenerator.id()).thenReturn("review-1");
        // publishImmediately → review(APPROVE) → publishRevision 순서의 잠금 조회.
        when(repository.getForUpdate(CONTENT_OID))
                .thenReturn(
                        existingContent(CmsConst.ContentStatus.REVIEW), existingContent(CmsConst.ContentStatus.REVIEW));
        when(revisionRepository.get("draft-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("draft-1")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .build());
        when(repository.publishLiveRevision(CONTENT_OID, "draft-1"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid(CONTENT_OID)
                        .cntStatus(CmsConst.ContentStatus.PUBLISHED)
                        .build());
        when(reviewRepository.add(any()))
                .thenReturn(CmsContentReview.DTO.builder().oid("review-1").build());

        service.publishImmediately(CONTENT_OID, USER_OID);

        verify(repository).publishLiveRevision(CONTENT_OID, "draft-1");

        // 제출 이력은 남지 않고 승인 이력 1건만 남는다.
        ArgumentCaptor<CmsContentReview.DTO> reviewCaptor = ArgumentCaptor.forClass(CmsContentReview.DTO.class);
        verify(reviewRepository, times(1)).add(reviewCaptor.capture());

        assertEquals(CmsConst.ReviewType.APPROVE, reviewCaptor.getValue().getReviewType());
        assertEquals(CmsConst.ContentStatus.REVIEW, reviewCaptor.getValue().getFromStatus());
        assertEquals(CmsConst.ContentStatus.PUBLISHED, reviewCaptor.getValue().getToStatus());
    }

    @Test
    void 이미_공개된_콘텐츠는_발행단계를_건너뛴다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.PUBLISHED));

        CmsContent.DTO result = service.publishImmediately(CONTENT_OID, USER_OID);

        assertEquals(CmsConst.ContentStatus.PUBLISHED, result.getCntStatus());
        verify(repository, never()).publishLiveRevision(any(), any());
        verify(reviewRepository, never()).add(any());
    }

    @Test
    void 즉시발행도_작업중_리비전이_없으면_거부한다() {
        when(repository.getForUpdate(CONTENT_OID))
                .thenReturn(existingContent(CmsConst.ContentStatus.DRAFT).toBuilder()
                        .draftRevOid(null)
                        .build());

        CmException exception =
                assertThrows(CmException.class, () -> service.publishImmediately(CONTENT_OID, USER_OID));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(repository, never()).publishLiveRevision(any(), any());
    }

    @Test
    void 리뷰_이력_조회는_콘텐츠_존재를_검증한다() {
        when(repository.get(CONTENT_OID)).thenReturn(existingContent(CmsConst.ContentStatus.REVIEW));
        when(reviewService.listByContent(CONTENT_OID)).thenReturn(List.of());

        service.listReviews(CONTENT_OID);

        verify(reviewService).listByContent(CONTENT_OID);

        // 소유권 비교는 없으므로 존재하지 않는 콘텐츠만 DATA_NOT_FOUND 로 구분한다.
        when(repository.get(CONTENT_OID)).thenReturn(null);

        CmException exception = assertThrows(CmException.class, () -> service.listReviews(CONTENT_OID));
        assertEquals(CmErrorCode.DATA_NOT_FOUND.getErrorId(), exception.getErrorId());
    }

    // SCENE 콘텐츠 저장·리비전 검증 =========================================================

    /** 실행 가능한 최소 정상 Scene JSON. */
    private static final String RUNNABLE_SCENE = """
            {
              "schemaVersion": "1.0", "id": "virtual-shop", "name": "가상 쇼핑몰",
              "scene": {
                "world": {"width": 30, "height": 20},
                "viewport": {"width": 1920, "height": 1080},
                "projection": {"type": "isometric", "tileWidth": 128, "tileHeight": 64, "heightScale": 64}
              },
              "assets": [{"id": "bg", "type": "image", "url": "/assets/bg.webp"}],
              "objects": [{"id": "background", "visual": {"type": "image", "asset": "bg"}}]
            }
            """;

    /** 불완전하지만 구조적으로 문제 없는 초안 Scene JSON. */
    private static final String INCOMPLETE_SCENE = """
            {"schemaVersion": "1.0", "id": "draft", "objects": [{"id": "only-object"}]}
            """;

    /** 알 수 없는 필드가 있는 규격 위반 Scene JSON. */
    private static final String INVALID_SCENE = """
            {"schemaVersion": "1.0", "id": "bad", "totallyUnknown": true}
            """;

    @Test
    void SCENE_초안_저장은_작성용_검증을_통과하고_JSON_포맷을_기본으로_쓴다() {
        when(idGenerator.id()).thenReturn(CONTENT_OID, "revision-1");
        when(revisionRepository.add(any()))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("revision-1")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .versionNo(1)
                        .build());
        when(repository.add(any()))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        service.add(sceneCommand(null, INCOMPLETE_SCENE));

        ArgumentCaptor<CmsContentRevision.DTO> revisionCaptor = ArgumentCaptor.forClass(CmsContentRevision.DTO.class);
        verify(revisionRepository).add(revisionCaptor.capture());

        // SCENE 본문은 Scene JSON 이므로 포맷 기본값이 JSON 이다.
        assertEquals(CmsConst.BodyFormat.JSON, revisionCaptor.getValue().getBodyFormat());
    }

    @Test
    void SCENE_저장은_알_수_없는_필드가_있으면_거부한다() {
        CmException exception = assertThrows(CmException.class, () -> service.add(sceneCommand(null, INVALID_SCENE)));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(revisionRepository, never()).add(any());
    }

    @Test
    void SCENE_저장은_명시된_포맷이_JSON이_아니면_거부한다() {
        CmsContent.DTO command = sceneCommand(null, RUNNABLE_SCENE).toBuilder()
                .bodyFormat("HTML")
                .build();

        CmException exception = assertThrows(CmException.class, () -> service.add(command));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(revisionRepository, never()).add(any());
    }

    @Test
    void SCENE가_아니면_Scene_검증을_적용하지_않는다() {
        when(idGenerator.id()).thenReturn(CONTENT_OID, "revision-1");
        when(revisionRepository.add(any()))
                .thenReturn(CmsContentRevision.DTO.builder().oid("revision-1").build());
        when(repository.add(any()))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        // POST 유형은 본문이 Scene 규격이 아니어도 Scene 검증을 하지 않는다.
        CmsContent.DTO command = sceneCommand(null, INVALID_SCENE).toBuilder()
                .cntType(CmsConst.ContentType.POST)
                .build();

        assertDoesNotThrow(() -> service.add(command));
    }

    @Test
    void SCENE_리뷰_제출은_실행_가능한_정의만_허용한다() {
        when(idGenerator.id()).thenReturn("review-1");
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(sceneContent(CmsConst.ContentStatus.DRAFT));
        when(repository.edit(any())).thenReturn(sceneContent(CmsConst.ContentStatus.REVIEW));
        when(reviewRepository.add(any()))
                .thenReturn(CmsContentReview.DTO.builder().oid("review-1").build());

        // 작업중 리비전이 실행 가능하면 제출이 통과한다.
        when(revisionRepository.get("draft-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("draft-1")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .cntBody(RUNNABLE_SCENE)
                        .build());

        assertDoesNotThrow(() -> service.submitReview(CONTENT_OID, USER_OID));

        // 작업중 리비전이 불완전 초안이면 실행용 검증으로 거부한다.
        when(revisionRepository.get("draft-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("draft-1")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .cntBody(INCOMPLETE_SCENE)
                        .build());

        CmException exception = assertThrows(CmException.class, () -> service.submitReview(CONTENT_OID, USER_OID));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(reviewRepository, times(1)).add(any());
    }

    @Test
    void SCENE_리뷰_승인_발행은_실행용_검증을_통과해야_한다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(sceneContent(CmsConst.ContentStatus.REVIEW));
        when(revisionRepository.get("draft-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("draft-1")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .cntBody(INCOMPLETE_SCENE)
                        .build());

        // 실행 불가 정의(불완전 초안)는 PUBLISHED 대상 전이에서 거부된다.
        CmException exception =
                assertThrows(CmException.class, () -> service.approveReview(CONTENT_OID, "reviewer-1", "승인"));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(repository, never()).publishLiveRevision(anyString(), anyString());
        verify(reviewRepository, never()).add(any());
    }

    @Test
    void SCENE_발행_전환도_실행용_검증을_적용한다() {
        when(repository.getForUpdate(CONTENT_OID)).thenReturn(sceneContent(CmsConst.ContentStatus.REVIEW));
        when(revisionRepository.get("revision-2"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("revision-2")
                        .compOid(COMP_OID)
                        .cntOid(CONTENT_OID)
                        .cntBody(INCOMPLETE_SCENE)
                        .build());

        CmException exception =
                assertThrows(CmException.class, () -> service.publishRevision(CONTENT_OID, "revision-2"));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        verify(repository, never()).publishLiveRevision(anyString(), anyString());
    }

    /**
     * SCENE 저장 명령을 만든다.
     *
     * @param contentOid 콘텐츠 OID. 최초 저장이면 null
     * @param sceneBody Scene JSON 본문
     * @return 저장 명령
     */
    private CmsContent.DTO sceneCommand(String contentOid, String sceneBody) {
        return CmsContent.DTO
                .builder()
                .oid(contentOid)
                .compOid(COMP_OID)
                .ownerUserOid(USER_OID)
                .cntType(CmsConst.ContentType.SCENE)
                .cntTitle("씬 제목")
                .cntBody(sceneBody)
                .draftRevOid(contentOid == null ? null : "draft-1")
                .build();
    }

    /**
     * SCENE 유형의 기존 콘텐츠를 만든다.
     *
     * @param cntStatus 콘텐츠 상태
     * @return 기존 콘텐츠
     */
    private CmsContent.DTO sceneContent(String cntStatus) {
        return CmsContent.DTO
                .builder()
                .oid(CONTENT_OID)
                .compOid(COMP_OID)
                .ownerUserOid(USER_OID)
                .cntType(CmsConst.ContentType.SCENE)
                .cntStatus(cntStatus)
                .cntTitle("씬 제목")
                .draftRevOid("draft-1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
    }
}
