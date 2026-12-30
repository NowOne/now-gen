/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소드의 저작권은 NowOne에게 합니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:17
 */

package com.nowone.cms.service.impl;

import static com.nowone.cms.service.util.CmsMappingGuard.required;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.cmm.dto.CmsContentTaxon;
import com.nowone.cms.cmm.dto.CmsTaxon;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.persistence.CmsContentTaxonRepository;
import com.nowone.cms.persistence.CmsTaxonRepository;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsContentTaxonService;
import com.nowone.cms.service.util.CmsContentTaxonGuard;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 콘텐츠-분류 매핑 서비스.
 *
 * <p>매핑은 항상 특정 리비전에 귀속된다. 분류 변경은 콘텐츠를 재작성하지 않는다.</p>
 */
@Service("defaultCmsContentTaxonService")
public class DefaultCmsContentTaxonService
        extends AbstractCmService<CmsContentTaxon.DTO, String, CmsContentTaxonRepository>
        implements CmsContentTaxonService {

    private final CmsContentRepository cmsContentRepository;

    private final CmsContentRevisionRepository cmsContentRevisionRepository;

    private final CmsTaxonRepository cmsTaxonRepository;

    protected final EventPublisher eventPublisher;

    private final CmsContentService cmsContentService;

    /** 콘텐츠·리비전·분류 검증과 매핑 저장 및 기존 이벤트 발행 의존성을 구성한다. */
    public DefaultCmsContentTaxonService(
            IdGenerator idGenerator,
            CmsContentTaxonRepository cmsContentTaxonRepository,
            CmsContentRepository cmsContentRepository,
            CmsContentRevisionRepository cmsContentRevisionRepository,
            CmsTaxonRepository cmsTaxonRepository,
            CmsContentService cmsContentService,
            EventPublisher eventPublisher) {
        super(idGenerator, cmsContentTaxonRepository);

        this.cmsContentRepository = cmsContentRepository;
        this.cmsContentRevisionRepository = cmsContentRevisionRepository;
        this.cmsTaxonRepository = cmsTaxonRepository;
        this.cmsContentService = cmsContentService;

        this.eventPublisher = eventPublisher;
    }

    /** 생성 기본 진입점에도 연결 규칙을 적용한다. */
    @Override
    @Transactional
    public CmsContentTaxon.DTO add(CmsContentTaxon.DTO dto) {
        return connectCommand(dto);
    }

    /**
     * 새 콘텐츠와 그 분류 연결을 하나의 트랜잭션으로 만든다.
     *
     * <p>콘텐츠를 먼저 저장해 콘텐츠 OID 와 최초 리비전 OID 를 얻고, 그 값으로 분류 연결을 만든다.
     * 연결 저장이 실패하면 콘텐츠 저장도 함께 롤백된다.</p>
     *
     * @param contentCommand 저장할 콘텐츠
     * @param taxonOid 필수 분류
     * @param sortOrder 정렬 값. null이면 0
     * @return 생성된 분류 연결
     */
    @Override
    @Transactional
    public CmsContentTaxon.DTO addWithContent(CmsContent.DTO contentCommand, String taxonOid, Long sortOrder) {

        if (contentCommand == null) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cmsContent"});
        }

        CmsContent.DTO savedContent = cmsContentService.add(contentCommand);

        CmsContentTaxon.DTO saved = connectCommand(CmsContentTaxon.DTO
                .builder()
                .cntOid(savedContent.getOid())
                .revOid(savedContent.getDraftRevOid())
                .taxonOid(taxonOid)
                .sortOrder(sortOrder)
                .compOid(savedContent.getCompOid())
                .build());

        /* 응답에 방금 만든 콘텐츠를 담아 돌려준다. */
        return saved.toBuilder().cmsContent(savedContent).build();
    }

    /** 생성 기본 수정도 리비전 귀속과 대상 식별자 불변을 검증한다. */
    @Override
    @Transactional
    public CmsContentTaxon.DTO edit(CmsContentTaxon.DTO dto) {
        validateTargets(dto.getCntOid(), dto.getRevOid(), dto.getTaxonOid());
        CmsContentTaxon.DTO before = mapping(dto.getCntOid(), dto.getRevOid(), dto.getTaxonOid());
        if (!Objects.equals(before.getOid(), dto.getOid())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"oid"});
        }
        CmsContentTaxonGuard.validateSortOrder(dto.getSortOrder(), false);
        return update(
                before,
                before.toBuilder()
                        .sortOrder(dto.getSortOrder() == null ? before.getSortOrder() : dto.getSortOrder())
                        .build());
    }

    /** 생성 기본 삭제도 DISABLED 전환으로 위임하여 물리 삭제·DELETED 전환을 하지 않는다. */
    @Override
    @Transactional
    public CmsContentTaxon.DTO remove(CmsContentTaxon.DTO dto) {
        return unlink(dto.getCntOid(), dto.getRevOid(), dto.getTaxonOid());
    }

    /**
     * 활성 중복은 오류이고 DISABLED 연결만 같은 행으로 복구한다.
     * 신규 행에는 ADD, 복구에는 EDIT 이벤트를 사용한다. 새 이벤트 타입은 만들지 않는다.
     */
    @Override
    @Transactional
    public CmsContentTaxon.DTO connect(String cntOid, String revOid, String taxonOid, Long sortOrder) {
        return connectCommand(CmsContentTaxon.DTO
                .builder()
                .cntOid(cntOid)
                .revOid(revOid)
                .taxonOid(taxonOid)
                .sortOrder(sortOrder)
                .build());
    }

    /** 해제는 행 상태 수정이므로 기존 EDIT 이벤트를 발행한다(물리 삭제 REMOVE가 아님). */
    @Override
    @Transactional
    public CmsContentTaxon.DTO unlink(String cntOid, String revOid, String taxonOid) {
        validateTargets(cntOid, revOid, taxonOid);
        CmsContentTaxon.DTO before = mapping(cntOid, revOid, taxonOid);
        return update(before, before.toBuilder().itemStatus("DISABLED").build());
    }

    /** 단건 정렬 값 수정이므로 기존 EDIT 이벤트를 발행한다. */
    @Override
    @Transactional
    public CmsContentTaxon.DTO reorder(String cntOid, String revOid, String taxonOid, Long sortOrder) {
        validateTargets(cntOid, revOid, taxonOid);
        CmsContentTaxonGuard.validateSortOrder(sortOrder, true);
        CmsContentTaxon.DTO before = mapping(cntOid, revOid, taxonOid);
        return update(before, before.toBuilder().sortOrder(sortOrder).build());
    }

    /** 조회는 이벤트를 발행하지 않고 DB에서 활성 조건 및 결정적 정렬을 적용한다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsContentTaxon.DTO> listByTaxon(String taxonOid) {
        validateTaxon(taxonOid);
        SearchParam searchParam = SearchParam.builder()
                .addColumn("taxonOid", taxonOid)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .addSort("sortOrder", SortOrderType.ASC)
                .addSort("insertTime", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        return list(searchParam);
    }

    /** 조회는 이벤트를 발행하지 않고 DB에서 활성 조건 및 결정적 정렬을 적용한다. */
    @Override
    @Transactional(readOnly = true)
    public PageResult<CmsContent.DTO> listContentByTaxon(SearchParam searchParam) {

        Object columnValue = searchParam.getColumnMap().get("taxonOid");
        String taxonOid = columnValue == null ? null : columnValue.toString();

        validateTaxon(taxonOid);

        PageResult<CmsContentTaxon.DTO> taxonPageResult = listWithPage(searchParam);

        List<CmsContentTaxon.DTO> taxonList = taxonPageResult.getList();

        List<CmsContent.DTO> contentList = new ArrayList<>();

        for (CmsContentTaxon.DTO dto : taxonList) {
            contentList.add(dto.getCmsContent());
        }

        return new PageResult<>(
                contentList, taxonPageResult.getPage(), taxonPageResult.getSize(), taxonPageResult.getTotalCount());
    }

    /** 생성 기본 add의 정렬 입력도 수용하고, 명시 정렬이 없는 connect는 기존 정렬을 유지한다. */
    private CmsContentTaxon.DTO connectCommand(CmsContentTaxon.DTO command) {
        CmsContent.DTO content = validateTargets(command.getCntOid(), command.getRevOid(), command.getTaxonOid());
        CmsContentTaxonGuard.validateSortOrder(command.getSortOrder(), false);
        CmsContentTaxon.DTO before = existingMapping(command.getCntOid(), command.getRevOid(), command.getTaxonOid());
        if (before != null && "ENABLED".equals(before.getItemStatus())) {
            throw new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"taxonOid"});
        }
        if (before != null && !"DISABLED".equals(before.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
        if (before != null) {
            return update(
                    before,
                    before.toBuilder()
                            .itemStatus("ENABLED")
                            .sortOrder(command.getSortOrder() == null ? before.getSortOrder() : command.getSortOrder())
                            .build());
        }
        CmsContentTaxon.DTO created = command.toBuilder()
                // comp_oid 컬럼은 제거되었다. 테넌트는 스키마로 구분하므로 DTO 호환 필드로만 남긴 값이고
                // 저장·스코핑에는 사용하지 않는다. 미지정이면 콘텐츠 값을 복사한다.
                .compOid(command.getCompOid() == null ? content.getCompOid() : command.getCompOid())
                .oid(StringCheck.isEmpty(command.getOid(), true) ? newOid() : command.getOid())
                .itemStatus("ENABLED")
                .sortOrder(command.getSortOrder() == null ? 0L : command.getSortOrder())
                .build();
        CmsContentTaxon.DTO saved = super.add(created);
        eventPublisher.publish(new CmsContentTaxon.Event(CmsContentTaxon.Event.ADD, saved, command));
        return saved;
    }

    /**
     * 콘텐츠 잠금과 리비전 귀속을 확인한다.
     *
     * <p>리비전은 반드시 해당 콘텐츠의 실제 리비전이어야 한다. 다른 콘텐츠의 리비전은 접근을 거부한다.</p>
     */
    private CmsContent.DTO validateTargets(String cntOid, String revOid, String taxonOid) {
        CmsContentTaxonGuard.validateRequired(cntOid, revOid, taxonOid);
        CmsContent.DTO content = cmsContentRepository.getForUpdate(cntOid);
        if (content == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"cntOid"});
        }
        CmsContentRevision.DTO revision = cmsContentRevisionRepository.get(revOid);
        if (revision == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"revOid"});
        }
        if (!Objects.equals(revision.getCntOid(), cntOid)) {
            throw new CmException(CmErrorCode.ACCESS_DENIED, new String[] {"revOid"});
        }
        validateTaxon(taxonOid);
        return content;
    }

    /** 분류의 존재와 활성 상태를 검증한다. */
    private void validateTaxon(String taxonOid) {
        required(taxonOid, "taxonOid");
        CmsTaxon.DTO taxon = cmsTaxonRepository.get(taxonOid);
        if (taxon == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"taxonOid"});
        }
        if (!"ENABLED".equals(taxon.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
    }

    /** 수정 전후를 기존 EDIT 이벤트로 전달해 상태·정렬 변경을 동일하게 알린다. */
    private CmsContentTaxon.DTO update(CmsContentTaxon.DTO before, CmsContentTaxon.DTO command) {
        CmsContentTaxon.DTO saved = super.edit(command);
        eventPublisher.publish(new CmsContentTaxon.Event(CmsContentTaxon.Event.EDIT, saved, before));
        return saved;
    }

    /** 콘텐츠·리비전·분류 조합으로 조회하며 없는 매핑은 부재 오류로 구분한다. */
    private CmsContentTaxon.DTO mapping(String cntOid, String revOid, String taxonOid) {
        CmsContentTaxon.DTO found = existingMapping(cntOid, revOid, taxonOid);
        if (found == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"taxonOid"});
        }
        return found;
    }

    /** 콘텐츠·리비전·분류 조합의 기존 매핑을 찾는다. 없으면 null 을 반환한다. */
    private CmsContentTaxon.DTO existingMapping(String cntOid, String revOid, String taxonOid) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntOid", cntOid)
                .addColumn("revOid", revOid)
                .addColumn("taxonOid", taxonOid)
                .build();
        return getFirst(searchParam);
    }
}
