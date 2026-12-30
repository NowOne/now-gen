/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:49
 */

package com.nowone.cms.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.service.CmsContentRevisionService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCmsContentRevisionService")
public class DefaultCmsContentRevisionService
        extends AbstractCmService<CmsContentRevision.DTO, String, CmsContentRevisionRepository>
        implements CmsContentRevisionService {

    protected final EventPublisher eventPublisher;

    public DefaultCmsContentRevisionService(
            IdGenerator idGenerator,
            CmsContentRevisionRepository cmsContentRevisionRepository,
            EventPublisher eventPublisher) {
        super(idGenerator, cmsContentRevisionRepository);

        this.eventPublisher = eventPublisher;
    }

    /**
     * 콘텐츠의 리비전 이력을 버전 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 버전 오름차순 리비전 목록
     */
    @Override
    @Transactional(readOnly = true)
    public List<CmsContentRevision.DTO> listByContent(String cntOid) {
        if (cntOid == null || cntOid.isBlank()) {
            return List.of();
        }
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntOid", cntOid)
                .addSort("versionNo", SortOrderType.ASC)
                .build();
        return list(searchParam);
    }

    /**
     * 리비전 직접 저장을 차단한다.
     *
     * <p>리비전은 불변이며 콘텐츠 저장 경로에서만 만들어진다. 버전 번호 할당과 작업중 리비전
     * 포인터 이동이 같은 트랜잭션에서 이뤄져야 하므로, 리비전 단독 저장은 허용하지 않는다.</p>
     *
     * @param dto 저장할 리비전
     * @return 반환하지 않는다
     */
    @Override
    @Transactional
    public CmsContentRevision.DTO add(CmsContentRevision.DTO dto) {
        throw new CmException(CmErrorCode.UNSUPPORTED_OPERATION, new String[] {"CmsContentRevisionService.add"});
    }

    /**
     * 리비전 직접 수정을 차단한다.
     *
     * @param dto 수정할 리비전
     * @return 반환하지 않는다
     */
    @Override
    @Transactional
    public CmsContentRevision.DTO edit(CmsContentRevision.DTO dto) {
        throw new CmException(CmErrorCode.UNSUPPORTED_OPERATION, new String[] {"CmsContentRevisionService.edit"});
    }

    /**
     * 리비전 직접 삭제를 차단한다.
     *
     * @param dto 삭제할 리비전
     * @return 반환하지 않는다
     */
    @Override
    @Transactional
    public CmsContentRevision.DTO remove(CmsContentRevision.DTO dto) {
        throw new CmException(CmErrorCode.UNSUPPORTED_OPERATION, new String[] {"CmsContentRevisionService.remove"});
    }
}
