package com.nowone.cms.inter.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.service.CmsContentRevisionService;
import com.nowone.cms.service.CmsContentService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link DefaultCmsContentInterService} 의 위임·오류 전파 계약 검증.
 *
 * <p>InterService 는 소유권 검증을 직접 하지 않고 업무 서비스에 위임한다. JPA Entity 나 Repository 를
 * 직접 참조하지 않는다.</p>
 */
@ExtendWith(MockitoExtension.class)
class DefaultCmsContentInterServiceTest {

    private static final String COMP_OID = "company-1";

    private static final String CONTENT_OID = "content-1";

    @Mock
    private CmsContentService cmsContentService;

    @Mock
    private CmsContentRevisionService cmsContentRevisionService;

    private DefaultCmsContentInterService interService;

    @BeforeEach
    void setUp() {
        interService = new DefaultCmsContentInterService(cmsContentService, cmsContentRevisionService);
    }

    @Test
    void 콘텐츠_조회는_업무_서비스에_위임한다() {
        CmsContent.DTO content = CmsContent.DTO.builder().oid(CONTENT_OID).build();
        when(cmsContentService.getContent(CONTENT_OID)).thenReturn(content);

        assertEquals(content, interService.getContent(CONTENT_OID));

        verify(cmsContentService).getContent(CONTENT_OID);
    }

    @Test
    void 서비스중_리비전_조회는_포인터가_있을_때만_반환한다() {
        when(cmsContentService.getLiveContent(CONTENT_OID))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid(CONTENT_OID)
                        .liveRevOid("live-1")
                        .build());
        when(cmsContentRevisionService.get("live-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("live-1")
                        .versionNo(1)
                        .build());

        CmsContentRevision.DTO revision = interService.getLiveRevision(CONTENT_OID);

        assertEquals("live-1", revision.getOid());
    }

    @Test
    void 아직_게시되지_않았으면_서비스중_리비전은_null이다() {
        when(cmsContentService.getLiveContent(CONTENT_OID))
                .thenReturn(CmsContent.DTO.builder().oid(CONTENT_OID).build());

        assertNull(interService.getLiveRevision(CONTENT_OID));
    }

    @Test
    void 작업중_리비전_조회는_포인터가_있을_때만_반환한다() {
        when(cmsContentService.getContent(CONTENT_OID))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid(CONTENT_OID)
                        .draftRevOid("draft-1")
                        .build());
        when(cmsContentRevisionService.get("draft-1"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("draft-1")
                        .versionNo(2)
                        .build());

        CmsContentRevision.DTO revision = interService.getDraftRevision(CONTENT_OID);

        assertEquals("draft-1", revision.getOid());
    }

    @Test
    void 서비스중_본문이_담긴_콘텐츠_조회는_업무_서비스에_위임한다() {
        CmsContent.DTO content = CmsContent.DTO
                .builder()
                .oid(CONTENT_OID)
                .liveRevOid("live-1")
                .cntBody("게시된 본문")
                .build();
        when(cmsContentService.getLiveContent(CONTENT_OID)).thenReturn(content);

        assertEquals(content, interService.getLiveContent(CONTENT_OID));

        verify(cmsContentService).getLiveContent(CONTENT_OID);
    }

    @Test
    void 리비전_이력_조회는_업무_서비스에_위임한다() {
        List<CmsContentRevision.DTO> revisions =
                List.of(CmsContentRevision.DTO.builder().versionNo(1).build());
        when(cmsContentService.listRevisions(CONTENT_OID)).thenReturn(revisions);

        assertEquals(revisions, interService.listRevisions(CONTENT_OID));

        verify(cmsContentService).listRevisions(CONTENT_OID);
    }

    @Test
    void 소유권_위반은_업무_서비스의_예외로_전파한다() {
        when(cmsContentService.getContent(CONTENT_OID)).thenThrow(new CmException(CmErrorCode.ACCESS_DENIED));

        CmException exception = assertThrows(CmException.class, () -> interService.getContent(CONTENT_OID));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());
    }
}
