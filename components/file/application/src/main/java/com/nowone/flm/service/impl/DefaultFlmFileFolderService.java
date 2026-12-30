/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-06 10:08:56
 */

package com.nowone.flm.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractTreeService;
import com.nowone.cm.util.DateUtil;
import com.nowone.flm.cmm.dto.FlmFileFolder;
import com.nowone.flm.persistence.FlmFileFolderRepository;
import com.nowone.flm.service.FlmFileFolderService;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultFlmFileFolderService")
public class DefaultFlmFileFolderService extends AbstractTreeService<FlmFileFolder.DTO, FlmFileFolderRepository>
        implements FlmFileFolderService {

    protected final EventPublisher eventPublisher;

    public DefaultFlmFileFolderService(
            IdGenerator idGenerator, FlmFileFolderRepository flmFileFolderRepository, EventPublisher eventPublisher) {
        super(idGenerator, flmFileFolderRepository);

        this.eventPublisher = eventPublisher;
    }

    /**
     * 같은 folder 에 같은 이름을 가진 파일
     * @param folderOid
     * @param fileName
     * @return
     */
    protected FlmFileFolder.DTO getSameName(String parentOid, String folderName) {
        SearchParam sp = SearchParam.builder()
                .addColumn("parentOid", parentOid)
                .addColumn("folderName", folderName)
                .build();

        return this.getFirst(sp);
    }

    @Override
    @Transactional
    public FlmFileFolder.DTO add(FlmFileFolder.DTO dto) {
        // 부모 lock을 설정
        lockParentScope(dto.getParentOid());

        FlmFileFolder.DTO sameNameDTO = getSameName(dto.getParentOid(), dto.getFolderName());

        if (sameNameDTO != null) {
            // 이미 같은 이름이 있으면
            if (CmConst.ItemStatus.ENABLED.equals(sameNameDTO.getItemStatus())) {
                return sameNameDTO;
            }

            // 같은 이름이 ENABLED가 아니면
            sameNameDTO = sameNameDTO.toBuilder()
                    .itemStatus(CmConst.ItemStatus.ENABLED)
                    .updateTime(DateUtil.currentTime())
                    .updateUser(dto.getInsertUser())
                    .build();

            return super.edit(sameNameDTO);
        }

        FlmFileFolder.DTO psDTO = processAdd(dto);

        if (dto.getParentOid() != null) {
            FlmFileFolder.DTO parentDTO = get(dto.getParentOid());

            psDTO = psDTO.toBuilder().folderType(parentDTO.getFolderType()).build();
        }

        FlmFileFolder.DTO savedDTO = super.add(psDTO);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new FlmFileFolder.Event(FlmFileFolder.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public FlmFileFolder.DTO edit(FlmFileFolder.DTO dto) {

        FlmFileFolder.DTO beforeDTO = get(dto.getOid());

        FlmFileFolder.DTO psDTO = processEdit(dto);
        FlmFileFolder.DTO savedDTO = super.edit(psDTO);

        if (!Objects.equals(beforeDTO.getParentOid(), savedDTO.getParentOid())) {

            // 부모가 변경되 었으면
            Integer depthOffset = savedDTO.getNodeDepth() - beforeDTO.getNodeDepth();

            updateChildrenPath(savedDTO.getOid(), depthOffset);
        }

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new FlmFileFolder.Event(FlmFileFolder.Event.EDIT, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public FlmFileFolder.DTO remove(FlmFileFolder.DTO dto) {

        FlmFileFolder.DTO beforeDTO = get(dto.getOid());
        if (beforeDTO == null) {
            return null;
        }

        FlmFileFolder.DTO psDTO = processRemove(beforeDTO, true);

        FlmFileFolder.DTO savedDTO = super.edit(psDTO);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new FlmFileFolder.Event(FlmFileFolder.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public FlmFileFolder.DTO changeParentOrder(String oid, String parentOid, String preOid) {

        return processChangeParentOrder(
                oid,
                parentOid,
                preOid,
                (psDTO, parentDTO) -> {
                    return psDTO.toBuilder()
                            .nodeDepth(parentDTO.getNodeDepth() + 1)
                            .build();
                },
                (savedDTO, beforeDTO) -> {
                    // 이벤트 발행
                    if (eventPublisher != null) {
                        eventPublisher.publish(
                                new FlmFileFolder.Event(FlmFileFolder.Event.PATH_CHANGE, savedDTO, beforeDTO));
                    }
                });
    }

    @Override
    @Transactional
    public FlmFileFolder.DTO changeUseYn(String oid, String useYn) {

        return processChangeUseYn(oid, useYn, (sDTO, oDTO) -> {
            // 이벤트 발행
            if (eventPublisher != null) {
                eventPublisher.publish(new FlmFileFolder.Event(FlmFileFolder.Event.USE_YN_CHANGE, sDTO, oDTO));
            }
        });
    }
}
