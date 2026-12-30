/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:57
 */

package com.nowone.cms.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.persistence.CmsContentReviewRepository;
import com.nowone.cms.service.CmsContentReviewService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 콘텐츠 리뷰 이력의 조회만 담당한다.
 *
 * <p>리뷰 이력은 insert-only 이며, 저장은 콘텐츠 서비스의 리뷰 operation 에서만 이루어진다. 상태
 * 변경과 이력 insert 가 하나의 트랜잭션 경계에 있어야 하므로 리뷰 서비스의 직접 저장은 차단한다.</p>
 */
@Service("defaultCmsContentReviewService")
public class DefaultCmsContentReviewService
        extends AbstractCmService<CmsContentReview.DTO, String, CmsContentReviewRepository>
        implements CmsContentReviewService {

    protected final EventPublisher eventPublisher;

    public DefaultCmsContentReviewService(
            IdGenerator idGenerator,
            CmsContentReviewRepository cmsContentReviewRepository,
            EventPublisher eventPublisher) {
        super(idGenerator, cmsContentReviewRepository);

        this.eventPublisher = eventPublisher;
    }

    /**
     * 콘텐츠의 리뷰 이력을 입력 시각 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 입력 시각 오름차순 리뷰 이력 목록
     */
    @Override
    @Transactional(readOnly = true)
    public List<CmsContentReview.DTO> listByContent(String cntOid) {
        if (cntOid == null || cntOid.isBlank()) {
            return List.of();
        }
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntOid", cntOid)
                .addSort("insertTime", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        return list(searchParam);
    }

    /**
     * 리뷰 직접 저장을 차단한다.
     *
     * <p>리뷰 이력은 불변이며 콘텐츠의 리뷰 operation 에서만 만들어진다. 상태 변경과 이력 insert 가
     * 하나의 트랜잭션 경계에서 처리되어야 하므로, 리뷰 단독 저장은 허용하지 않는다.</p>
     *
     * @param dto 저장할 리뷰 이력
     * @return 반환하지 않는다
     */
    @Override
    @Transactional
    public CmsContentReview.DTO add(CmsContentReview.DTO dto) {
        throw new CmException(CmErrorCode.UNSUPPORTED_OPERATION, new String[] {"CmsContentReviewService.add"});
    }

    /**
     * 리뷰 직접 수정을 차단한다.
     *
     * @param dto 수정할 리뷰 이력
     * @return 반환하지 않는다
     */
    @Override
    @Transactional
    public CmsContentReview.DTO edit(CmsContentReview.DTO dto) {
        throw new CmException(CmErrorCode.UNSUPPORTED_OPERATION, new String[] {"CmsContentReviewService.edit"});
    }

    /**
     * 리뷰 직접 삭제를 차단한다.
     *
     * @param dto 삭제할 리뷰 이력
     * @return 반환하지 않는다
     */
    @Override
    @Transactional
    public CmsContentReview.DTO remove(CmsContentReview.DTO dto) {
        throw new CmException(CmErrorCode.UNSUPPORTED_OPERATION, new String[] {"CmsContentReviewService.remove"});
    }
}
