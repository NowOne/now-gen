package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link DefaultCmsContentRevisionService} 의 append-only 계약 검증.
 *
 * <p>리비전은 불변이며 콘텐츠 저장 경로에서만 만들어진다. 리비전 서비스의 직접 쓰기 경로는
 * 모두 거부되어야 한다.</p>
 */
@ExtendWith(MockitoExtension.class)
class DefaultCmsContentRevisionServiceTest {

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private CmsContentRevisionRepository repository;

    @Mock
    private EventPublisher eventPublisher;

    private DefaultCmsContentRevisionService service;

    @BeforeEach
    void setUp() {
        service = new DefaultCmsContentRevisionService(idGenerator, repository, eventPublisher);
    }

    @Test
    void 직접_추가는_거부한다() {
        CmException exception = assertThrows(
                CmException.class,
                () -> service.add(CmsContentRevision.DTO.builder().build()));

        assertEquals(CmErrorCode.UNSUPPORTED_OPERATION.getErrorId(), exception.getErrorId());
    }

    @Test
    void 직접_수정은_거부한다() {
        CmException exception = assertThrows(
                CmException.class,
                () -> service.edit(CmsContentRevision.DTO.builder().build()));

        assertEquals(CmErrorCode.UNSUPPORTED_OPERATION.getErrorId(), exception.getErrorId());
    }

    @Test
    void 직접_삭제는_거부한다() {
        CmException exception = assertThrows(
                CmException.class,
                () -> service.remove(CmsContentRevision.DTO.builder().build()));

        assertEquals(CmErrorCode.UNSUPPORTED_OPERATION.getErrorId(), exception.getErrorId());
    }

    @Test
    void 일괄_추가도_거부한다() {
        CmException exception = assertThrows(
                CmException.class,
                () -> service.addAll(List.of(CmsContentRevision.DTO.builder().build())));

        assertEquals(CmErrorCode.UNSUPPORTED_OPERATION.getErrorId(), exception.getErrorId());
    }

    @Test
    void 이력_조회만_허용한다() {
        when(repository.list(any(SearchParam.class)))
                .thenReturn(List.of(CmsContentRevision.DTO
                        .builder()
                        .oid("revision-1")
                        .cntOid("content-1")
                        .versionNo(1)
                        .build()));

        List<CmsContentRevision.DTO> revisions = service.listByContent("content-1");

        assertEquals(1, revisions.size());
        assertEquals("revision-1", revisions.get(0).getOid());
        verify(repository).list(any(SearchParam.class));
    }

    @Test
    void 저장_경로가_아닌_리포지토리_직접_쓰기는_서비스에서_호출되지_않는다() {
        assertThrows(
                CmException.class,
                () -> service.add(CmsContentRevision.DTO.builder().build()));

        verify(repository, never()).add(any());
    }
}
