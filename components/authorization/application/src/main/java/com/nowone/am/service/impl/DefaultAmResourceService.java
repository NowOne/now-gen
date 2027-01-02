/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:45:55
 */

package com.nowone.am.service.impl;

import com.nowone.am.cmm.dto.AmEntityHash;
import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.persistence.AmResourceRepository;
import com.nowone.am.service.AmEntityHashService;
import com.nowone.am.service.AmResourceService;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractTreeService;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultAmResourceService")
public class DefaultAmResourceService extends AbstractTreeService<AmResource.DTO, AmResourceRepository>
        implements AmResourceService {

    protected final EventPublisher eventPublisher;

    protected final AmEntityHashService amEntityHashService;
    private final com.nowone.am.service.AmPermService amPermService;

    public DefaultAmResourceService(
            IdGenerator idGenerator,
            AmResourceRepository amResourceRepository,
            AmEntityHashService amEntityHashService,
            com.nowone.am.service.AmPermService amPermService,
            EventPublisher eventPublisher) {
        super(idGenerator, amResourceRepository);

        this.amPermService = amPermService;
        this.eventPublisher = eventPublisher;
        this.amEntityHashService = amEntityHashService;
    }

    @Override
    public AmResource.DTO getByResId(String clientOid, String resId) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("clientOid", clientOid)
                .addColumn("resId", resId)
                .build();

        return getFirst(searchParam);
    }

    @Override
    public AmResource.DTO getByResUrl(String clientOid, String resUrl) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("clientOid", clientOid)
                .addColumn("resUrl", resUrl)
                .build();

        List<AmResource.DTO> resources = list(searchParam);
        if (resources == null || resources.isEmpty()) return null;
        if (resources.size() == 1) return resources.getFirst();
        // 같은 주소가 여러 메뉴에 연결됐을 때는 유일한 독립 호출 자원을 요구한다.
        List<AmResource.DTO> targets = resources.stream()
                .filter(resource -> resource.getResType() != null && !"MENU".equals(resource.getResType()))
                .toList();
        return targets.size() == 1 ? targets.getFirst() : null;
    }

    @Override
    @Transactional
    public AmResource.DTO add(AmResource.DTO dto) {
        // 부모 lock을 설정
        lockParentScope(dto.getParentOid());

        // 권한 연결 전에 공개 메뉴 쿼리에 노출되지 않게 한다. 기존 메뉴 수정과 활성화는 별도 작업이다.
        AmResource.DTO input = "MENU".equals(dto.getResType())
                ? dto.toBuilder().itemStatus(CmConst.ItemStatus.DISABLED).build()
                : dto;
        AmResource.DTO psDTO = processAdd(input);

        AmResource.DTO savedDTO = super.add(psDTO);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmResource.Event(AmResource.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmResource.DTO edit(AmResource.DTO dto) {

        AmResource.DTO beforeDTO = get(dto.getOid());

        AmResource.DTO psDTO = processEdit(dto);

        AmResource.DTO savedDTO = super.edit(psDTO);

        if (!Objects.equals(beforeDTO.getParentOid(), savedDTO.getParentOid())) {

            // 부모가 변경되 었으면
            Integer depthOffset = savedDTO.getNodeDepth() - beforeDTO.getNodeDepth();

            updateChildrenPath(savedDTO.getOid(), depthOffset);
        }

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmResource.Event(AmResource.Event.EDIT, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmResource.DTO remove(AmResource.DTO dto) {
        AmResource.DTO beforeDTO = get(dto.getOid());
        if (beforeDTO == null) {
            return null;
        }

        AmResource.DTO psDTO = processRemove(beforeDTO, true);

        AmResource.DTO savedDTO = super.edit(psDTO);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmResource.Event(AmResource.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmResource.DTO changeParentOrder(String oid, String parentOid, String preOid) {

        return processChangeParentOrder(
                oid,
                parentOid,
                preOid,
                (psDTO, parentDTO) -> {
                    return psDTO = psDTO.toBuilder()
                            .nodeDepth(parentDTO.getNodeDepth() + 1)
                            .resType(parentDTO.getResType())
                            .build();
                },
                (savedDTO, beforeDTO) -> {
                    // 이벤트 발행
                    if (eventPublisher != null) {
                        eventPublisher.publish(new AmResource.Event(AmResource.Event.PATH_CHANGE, savedDTO, beforeDTO));
                    }
                });
    }

    /** 비활성 조상 아래의 노출은 조회에서 제한하며 자손의 개별 설정은 유지한다. */
    @Override
    protected boolean preservesChildStatus() {
        return true;
    }

    @Override
    @Transactional
    public AmResource.DTO changeUseYn(String oid, String useYn) {

        return processChangeUseYn(oid, useYn, (sDTO, oDTO) -> {
            // 이벤트 발행
            if (eventPublisher != null) {
                eventPublisher.publish(new AmResource.Event(AmResource.Event.USE_YN_CHANGE, sDTO, oDTO));
            }
        });
    }

    @Override
    @Transactional
    public AmResource.DTO addPermList(String oid, List<String> permList) {

        AmResource.DTO dto = get(oid);

        if (dto == null) {
            return dto;
        }

        // 권한 해시는 한 번만 교체한다. 확인 이후 자격이 바뀌면 기존 연결을 유지한다.
        if (permList == null
                || permList.isEmpty()
                || permList.stream().anyMatch(Objects::isNull)
                || new java.util.HashSet<>(permList).size() != permList.size()
                || dto.getClientOid() == null
                || com.nowone.cm.service.BatchTransactions.validateInTransaction(permList, id -> {
                            com.nowone.am.cmm.dto.AmPerm.DTO perm = amPermService.get(id);
                            return perm != null
                                    && perm.isUse()
                                    && dto.getClientOid().equals(perm.getClientOid());
                        })
                        .contains(com.nowone.cm.service.BatchTransactions.Outcome.INVALID))
            throw new com.nowone.cm.exception.CmException(com.nowone.cm.exception.CmErrorCode.ACCESS_DENIED);

        AmEntityHash.DTO entityHashDTO = AmEntityHash.DTO
                .builder()
                .oid(dto.getOid())
                .entityType(CmConst.Entity.RESOURCE)
                .entityTitle(dto.getResName())
                .build();

        amEntityHashService.savePermList(entityHashDTO, permList);

        return dto;
    }

    @Override
    @Transactional
    public AmResource.DTO removePerm(String oid, String permOid) {

        AmResource.DTO dto = get(oid);

        AmEntityHash.DTO entityHashDTO = amEntityHashService.get(dto.getOid());

        if (entityHashDTO == null) {
            return dto;
        }

        amEntityHashService.removePerm(entityHashDTO, permOid);

        return dto;
    }

    @Override
    @Transactional
    public List<AmPermHashList.DTO> listPerms(String oid, SearchParam searchParam) {

        return amEntityHashService.listPerms(oid, searchParam);
    }

    /**
     * 퍼미션 목록으로  메뉴 리소스 가져오기
     *
     * @param perms
     * @return
     */
    @Override
    public List<AmResource.DTO> listMenuByPerms(List<String> perms) {
        return repository.listMenuByPerms(perms);
    }

    /**
     * 퍼미션 및 client 로 리소스 목록 가져오기
     *
     * @param clientOid
     * @param perms
     * @return
     */
    @Override
    public List<AmResource.DTO> listMenuByPerms(String clientOid, List<String> perms) {
        return repository.listMenuByPerms(clientOid, perms);
    }
}
