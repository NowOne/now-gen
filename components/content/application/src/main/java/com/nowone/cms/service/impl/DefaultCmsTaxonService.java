/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 합니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:50
 */

package com.nowone.cms.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractTreeService;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsTaxon;
import com.nowone.cms.persistence.CmsContentTaxonRepository;
import com.nowone.cms.persistence.CmsTaxonRepository;
import com.nowone.cms.service.CmsTaxonService;
import com.nowone.cms.service.util.CmsTaxonGuard;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCmsTaxonService")
public class DefaultCmsTaxonService extends AbstractTreeService<CmsTaxon.DTO, CmsTaxonRepository>
        implements CmsTaxonService {

    private final CmsContentTaxonRepository cmsContentTaxonRepository;

    protected final EventPublisher eventPublisher;

    public DefaultCmsTaxonService(
            IdGenerator idGenerator,
            CmsTaxonRepository cmsTaxonRepository,
            CmsContentTaxonRepository cmsContentTaxonRepository,
            EventPublisher eventPublisher) {
        super(idGenerator, cmsTaxonRepository);

        this.cmsContentTaxonRepository = cmsContentTaxonRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public CmsTaxon.DTO add(CmsTaxon.DTO dto) {

        // 부모 lock을 설정
        lockParentScope(dto.getParentOid());

        validateAttributes(dto);
        validateSlugUnique(dto);

        CmsTaxon.DTO psDTO = processAdd(dto);

        // 경로·깊이·자손 깊이 상한을 저장 전에 검증한다.
        CmsTaxonGuard.validateDepth(psDTO.getFullPath());

        CmsTaxon.DTO savedDTO = super.add(psDTO);

        // 이벤트 발행
        eventPublisher.publish(new CmsTaxon.Event(CmsTaxon.Event.ADD, savedDTO, dto));

        return savedDTO;
    }

    @Override
    @Transactional
    public CmsTaxon.DTO edit(CmsTaxon.DTO dto) {
        CmsTaxon.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }

        validateAttributes(dto);
        validateSlugUnique(dto);

        CmsTaxon.DTO psDTO = processEdit(dto);

        // 구조 값은 저장된 값을 유지하고 업무 속성만 수정한다.
        CmsTaxon.DTO prepared = psDTO.toBuilder()
                .fullPath(beforeDTO.getFullPath())
                .nodeDepth(beforeDTO.getNodeDepth())
                .parentOid(beforeDTO.getParentOid())
                .build();

        CmsTaxon.DTO savedDTO = super.edit(prepared);

        if (!Objects.equals(beforeDTO.getParentOid(), savedDTO.getParentOid())) {
            // 부모가 변경되 었으면
            Integer depthOffset = savedDTO.getNodeDepth() - beforeDTO.getNodeDepth();

            updateChildrenPath(savedDTO.getOid(), depthOffset);
        }

        // 이벤트 발행
        eventPublisher.publish(new CmsTaxon.Event(CmsTaxon.Event.EDIT, savedDTO, beforeDTO));

        return savedDTO;
    }

    @Override
    @Transactional
    public CmsTaxon.DTO remove(CmsTaxon.DTO dto) {
        CmsTaxon.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        CmsTaxon.DTO psDTO = processRemove(beforeDTO, true);
        // 연결을 해제해도 이력의 외래 키가 분류를 참조하므로 상태와 관계없이 검사한다.
        SearchParam links =
                SearchParam.builder().addColumn("taxonOid", beforeDTO.getOid()).build();
        if (cmsContentTaxonRepository.count(links) > 0) {
            throw new CmException(CmErrorCode.HAS_CHILDREN);
        }
        CmsTaxon.DTO savedDTO = super.remove(psDTO);

        // 이벤트 발행
        eventPublisher.publish(new CmsTaxon.Event(CmsTaxon.Event.REMOVE, savedDTO, beforeDTO));

        return savedDTO;
    }

    @Override
    @Transactional
    public CmsTaxon.DTO changeParentOrder(String oid, String parentOid, String preOid) {

        CmsTaxon.DTO before = get(oid);

        if (before == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }

        return processChangeParentOrder(
                oid,
                parentOid,
                preOid,
                (psDTO, parentDTO) -> {
                    // 부모의 깊이를 기준으로 새 깊이를 정한다.
                    CmsTaxon.DTO prepared = psDTO.toBuilder()
                            .nodeDepth(parentDTO.getNodeDepth() + 1)
                            .build();
                    CmsTaxonGuard.validateDepth(prepared.getFullPath());
                    // 자손 깊이 상한은 base 갱신 전에 카운트로 사전 검증한다.
                    int depthOffset = prepared.getNodeDepth() - before.getNodeDepth();
                    SearchParam searchParam = SearchParam.builder()
                            .addColumn(
                                    "fullPath", before.getFullPath() + CmsConst.Taxon.PATH_SEPARATOR, OpType.LIKE_LAST)
                            .addColumn("nodeDepth", CmsConst.Taxon.MAX_TREE_DEPTH - depthOffset, OpType.GT)
                            .build();
                    if (repository.count(searchParam) > 0) {
                        throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"fullPath"});
                    }
                    return prepared;
                },
                (savedDTO, beforeDTO) -> {
                    // 이벤트 발행
                    if (eventPublisher != null) {
                        eventPublisher.publish(new CmsTaxon.Event(CmsTaxon.Event.PATH_CHANGE, savedDTO, beforeDTO));
                    }
                });
    }

    @Override
    @Transactional
    public CmsTaxon.DTO changeUseYn(String oid, String useYn) {

        return processChangeUseYn(oid, useYn, (sDTO, oDTO) -> {
            // 이벤트 발행
            if (eventPublisher != null) {
                eventPublisher.publish(new CmsTaxon.Event(CmsTaxon.Event.USE_YN_CHANGE, sDTO, oDTO));
            }
        });
    }

    /** 부모가 지정되면 존재를 확인하며 null/공백은 루트 조회로 위임한다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsTaxon.DTO> listByParent(String parentOid) {
        String normalizedParent = parent(parentOid);
        if (normalizedParent != null) {
            requiredTaxon(normalizedParent);
        }
        SearchParam.Builder builder = SearchParam.builder();
        if (normalizedParent == null) {
            builder.addColumn("parentOid", null, OpType.NULL);
        } else {
            builder.addColumn("parentOid", normalizedParent);
        }
        return list(builder.addSort("sortOrder", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build());
    }

    /** 자손 prefix 조회 결과를 부모별로 묶어 형제 정렬 값·OID 순의 DFS 전위 순회로 반환한다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsTaxon.DTO> listTree(String rootOid) {
        List<CmsTaxon.DTO> roots = blank(rootOid) ? listByParent(null) : List.of(requiredTaxon(rootOid));
        List<CmsTaxon.DTO> result = new ArrayList<>();
        for (CmsTaxon.DTO root : roots) {
            List<CmsTaxon.DTO> descendants = descendants(root.getFullPath());
            Map<String, List<CmsTaxon.DTO>> children = new HashMap<>();
            for (CmsTaxon.DTO child : descendants) {
                children.computeIfAbsent(child.getParentOid(), key -> new ArrayList<>())
                        .add(child);
            }
            appendTree(root, children, result);
        }
        return result;
    }

    /**
     * 경로 경계를 포함하여 자기 자신과 유사 prefix의 다른 트리를 제외한 자손을 조회한다.
     *
     * @param fullPath 루트 경로
     * @return 깊이·형제 순서·OID 순으로 정렬된 자손 목록
     */
    private List<CmsTaxon.DTO> descendants(String fullPath) {
        if (blank(fullPath)) {
            return List.of();
        }
        String prefix = fullPath.trim() + CmsConst.Taxon.PATH_SEPARATOR;
        SearchParam searchParam = SearchParam.builder()
                .addColumn("fullPath", prefix, OpType.LIKE_LAST)
                .addSort("nodeDepth", SortOrderType.ASC)
                .addSort("sortOrder", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        return list(searchParam);
    }

    /** DB 반환 순서에 의존하지 않는 결정적 전위 순회다. */
    private void appendTree(CmsTaxon.DTO node, Map<String, List<CmsTaxon.DTO>> children, List<CmsTaxon.DTO> result) {
        result.add(node);
        List<CmsTaxon.DTO> siblings = children.getOrDefault(node.getOid(), new ArrayList<>());
        siblings.sort(Comparator.comparing(CmsTaxon.DTO::getSortOrder).thenComparing(CmsTaxon.DTO::getOid));
        for (CmsTaxon.DTO child : siblings) {
            appendTree(child, children, result);
        }
    }

    /** 업무 속성 길이와 타입을 공통 규칙 계층에서 검증한다. */
    private void validateAttributes(CmsTaxon.DTO dto) {
        CmsTaxonGuard.validateLengths(dto.getTaxonName(), dto.getTaxonSlug(), dto.getTaxonCode(), dto.getTaxonType());
    }

    /**
     * 타입·슬러그 조합의 중복을 사전 검사한다.
     *
     * <p>DBML 의 인덱스는 비유일하므로 서비스 사전 검사가 유일한 방어선이다.
     * nullable 슬러그는 검사 대상에서 제외하고 자기 자신은 중복이 아니다.</p>
     */
    private void validateSlugUnique(CmsTaxon.DTO dto) {
        if (blank(dto.getTaxonSlug())) {
            return;
        }
        SearchParam.Builder builder = SearchParam.builder().addColumn("taxonSlug", dto.getTaxonSlug());
        if (dto.getTaxonType() == null) {
            builder.addColumn("taxonType", null, OpType.NULL);
        } else {
            builder.addColumn("taxonType", dto.getTaxonType());
        }
        for (CmsTaxon.DTO existing : list(builder.build())) {
            if (!Objects.equals(existing.getOid(), dto.getOid())) {
                throw new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"taxonSlug"});
            }
        }
    }

    /** 존재 확인은 상위 get을 재사용하고 부재만 도메인 오류로 변환한다. */
    private CmsTaxon.DTO requiredTaxon(String oid) {
        CmsTaxon.DTO dto = get(oid);
        if (dto == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }
        return dto;
    }

    /** null과 공백 부모는 실제 NULL 루트로 정규화한다. */
    private String parent(String oid) {
        return blank(oid) ? null : oid;
    }

    /** 입력의 공백 여부를 판단한다. */
    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
