package com.nowone.cms.inter.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.service.CmsContentMediaRefService;
import com.nowone.cms.service.CmsContentService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** 미디어 참조 공개 계약은 테넌트 스키마에서 조회된 순서와 범위를 보존한다. */
@ExtendWith(MockitoExtension.class)
class DefaultCmsContentMediaRefInterServiceTest {

    @Mock
    private CmsContentMediaRefService cmsContentMediaRefService;

    @Mock
    private CmsContentService cmsContentService;

    private DefaultCmsContentMediaRefInterService interService;

    /** 테스트마다 독립 위임 객체를 구성한다. */
    @BeforeEach
    void 준비한다() {
        interService = new DefaultCmsContentMediaRefInterService(cmsContentMediaRefService, cmsContentService);
    }

    /** 콘텐츠 존재를 확인한 뒤 활성 참조를 그대로 위임한다. */
    @Test
    void 콘텐츠_존재를_확인하고_활성_참조를_위임한다() {
        when(cmsContentService.getContent("cnt-1"))
                .thenReturn(CmsContent.DTO.builder().oid("cnt-1").build());
        when(cmsContentMediaRefService.listByContent("cnt-1")).thenReturn(List.of(ref("ref-1")));

        List<CmsContentMediaRef.DTO> refs = interService.listByContent("cnt-1");

        assertEquals(1, refs.size());
        verify(cmsContentMediaRefService).listByContent("cnt-1");
    }

    /** 버전 범위로 조회한 결과의 순서를 보존한다. */
    @Test
    void 버전_참조의_순서를_보존한다() {
        when(cmsContentService.getContent("cnt-1"))
                .thenReturn(CmsContent.DTO.builder().oid("cnt-1").build());
        when(cmsContentMediaRefService.listByRevision("cnt-1", "rev-1"))
                .thenReturn(List.of(ref("ref-1"), ref("ref-2")));

        List<CmsContentMediaRef.DTO> refs = interService.listByRevision("cnt-1", "rev-1");

        assertEquals(
                List.of("ref-1", "ref-2"),
                refs.stream().map(CmsContentMediaRef.DTO::getOid).toList());
        verify(cmsContentMediaRefService).listByRevision("cnt-1", "rev-1");
    }

    /** 존재하지 않는 콘텐츠는 DATA_NOT_FOUND 로 구분한다. */
    @Test
    void 존재하지_않는_콘텐츠는_부재로_구분한다() {
        when(cmsContentService.getContent("cnt-missing")).thenReturn(null);

        error(CmErrorCode.DATA_NOT_FOUND, () -> interService.listByContent("cnt-missing"));
        verifyNoInteractions(cmsContentMediaRefService);
    }

    /** 하위 서비스의 접근 거부는 변환하지 않는다. */
    @Test
    void 하위_서비스의_접근_거부는_변환하지_않는다() {
        CmException denied = new CmException(CmErrorCode.ACCESS_DENIED);
        when(cmsContentService.getContent("cnt-1")).thenThrow(denied);

        assertSame(denied, assertThrows(CmException.class, () -> interService.listByContent("cnt-1")));
        verifyNoInteractions(cmsContentMediaRefService);
    }

    /** 필수 인자는 필수값으로 구분한다. */
    @Test
    void 필수_인자를_구분한다() {
        error(CmErrorCode.REQUIRED_ERROR, () -> interService.listByContent(null));
        error(CmErrorCode.REQUIRED_ERROR, () -> interService.listByContent(" "));
        error(CmErrorCode.REQUIRED_ERROR, () -> interService.listByMedia(" "));
        verifyNoInteractions(cmsContentMediaRefService);
    }

    /** 미디어 범위 조회는 콘텐츠 존재 확인 없이 미디어 키로 위임한다. */
    @Test
    void 미디어_범위_조회는_미디어_키로_위임한다() {
        when(cmsContentMediaRefService.listByMedia("media-1")).thenReturn(List.of(ref("ref-1"), ref("ref-2")));

        List<CmsContentMediaRef.DTO> refs = interService.listByMedia("media-1");

        assertEquals(
                List.of("ref-1", "ref-2"),
                refs.stream().map(CmsContentMediaRef.DTO::getOid).toList());
        verify(cmsContentMediaRefService).listByMedia("media-1");
        verify(cmsContentService, never()).getContent(anyString());
    }

    /** 참조 DTO 를 만든다. */
    private CmsContentMediaRef.DTO ref(String oid) {
        return CmsContentMediaRef.DTO
                .builder()
                .oid(oid)
                .cntOid("cnt-1")
                .revOid("rev-1")
                .fieldKey("body")
                .mediaOid("media-1")
                .itemStatus("ENABLED")
                .build();
    }

    /** 업무 오류 코드까지 검증해 다른 원인의 실패를 통과시키지 않는다. */
    private void error(CmErrorCode expected, Runnable work) {
        CmException exception = assertThrows(CmException.class, work::run);
        assertEquals(expected.getErrorId(), exception.getErrorId());
    }
}
