package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.persistence.CmsContentReviewRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link DefaultCmsContentReviewService} 의 insert-only 강제 검증.
 *
 * <p>리뷰 이력은 불변이며 콘텐츠의 리뷰 operation 에서만 만들어진다. 상태 변경과 이력 insert 가
 * 하나의 트랜잭션 경계에 있어야 하므로, 리뷰 서비스의 직접 저장·수정·삭제는 모두 거부되어야 한다.</p>
 */
@ExtendWith(MockitoExtension.class)
class DefaultCmsContentReviewServiceTest {

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private CmsContentReviewRepository repository;

    @Mock
    private EventPublisher eventPublisher;

    private DefaultCmsContentReviewService service;

    @BeforeEach
    void setUp() {
        service = new DefaultCmsContentReviewService(idGenerator, repository, eventPublisher);
    }

    @Test
    void 리뷰_직접_저장은_차단한다() {
        CmException exception = assertThrows(
                CmException.class,
                () -> service.add(CmsContentReview.DTO.builder().build()));

        assertEquals(CmErrorCode.UNSUPPORTED_OPERATION.getErrorId(), exception.getErrorId());
    }

    @Test
    void 리뷰_직접_수정은_차단한다() {
        CmException exception = assertThrows(
                CmException.class,
                () -> service.edit(CmsContentReview.DTO.builder().build()));

        assertEquals(CmErrorCode.UNSUPPORTED_OPERATION.getErrorId(), exception.getErrorId());
    }

    @Test
    void 리뷰_직접_삭제는_차단한다() {
        CmException exception = assertThrows(
                CmException.class,
                () -> service.remove(CmsContentReview.DTO.builder().build()));

        assertEquals(CmErrorCode.UNSUPPORTED_OPERATION.getErrorId(), exception.getErrorId());
    }

    @Test
    void 리뷰_이력은_콘텐츠별로_조회한다() {
        CmsContentReview.DTO review =
                CmsContentReview.DTO.builder().oid("review-1").build();
        when(repository.list(any(SearchParam.class))).thenReturn(List.of(review));

        List<CmsContentReview.DTO> result = service.listByContent("content-1");

        assertEquals(1, result.size());
        assertEquals("review-1", result.get(0).getOid());
        verify(repository).list(any(SearchParam.class));
    }
}
