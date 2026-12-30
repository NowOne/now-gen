/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-01 16:18:10
 */

package com.nowone.am.service.impl;

import com.nowone.am.cmm.constant.AmConst;
import com.nowone.am.cmm.dto.AmRoleSubject;
import com.nowone.am.persistence.AmRoleSubjectRepository;
import com.nowone.am.service.AmRoleSubjectService;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.inter.HrGroupInterService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultAmRoleSubjectService")
public class DefaultAmRoleSubjectService extends AbstractCmService<AmRoleSubject.DTO, String, AmRoleSubjectRepository>
        implements AmRoleSubjectService {

    protected final HrGroupInterService hrGroupInterService;

    protected final EventPublisher eventPublisher;

    public DefaultAmRoleSubjectService(
            IdGenerator idGenerator,
            AmRoleSubjectRepository amRoleSubjectRepository,
            HrGroupInterService hrGroupInterService,
            EventPublisher eventPublisher) {
        super(idGenerator, amRoleSubjectRepository);

        this.eventPublisher = eventPublisher;
        this.hrGroupInterService = hrGroupInterService;
    }

    /**
     * 기간 필드 기본값 보정 및 역전 검증
     */
    private AmRoleSubject.DTO normalizeTimeFields(AmRoleSubject.DTO dto) {
        AmRoleSubject.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();

        if (dto.getStartTime() == null) {
            builder.startTime(CmConst.Date.START_TIME);
        }

        if (dto.getEndTime() == null) {
            builder.endTime(CmConst.Date.END_TIME);
        } else if (dto.getEndTime().equals(CmConst.Date.START_TIME)) {
            builder.endTime(CmConst.Date.END_TIME);
        }

        AmRoleSubject.DTO result = builder.build();

        if (result.getStartTime() > result.getEndTime()) {
            throw new IllegalArgumentException(
                    "startTime cannot be greater than endTime: " + result.getStartTime() + " > " + result.getEndTime());
        }

        return result;
    }

    private void validateSubjectType(AmRoleSubject.DTO dto) {
        String subjectType = dto.getSubjectType();
        if (StringCheck.isEmpty(subjectType, true)) {
            throw new IllegalArgumentException("subjectType is required");
        }
        if (!AmConst.SubjectType.USER.equals(subjectType) && !AmConst.SubjectType.GROUP.equals(subjectType)) {
            throw new IllegalArgumentException("Unsupported subjectType: " + subjectType + ". Allowed: "
                    + AmConst.SubjectType.USER + ", " + AmConst.SubjectType.GROUP);
        }
    }

    @Override
    @Transactional
    public AmRoleSubject.DTO add(AmRoleSubject.DTO dto) {

        AmRoleSubject.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            builder.oid(newOid());
        }

        AmRoleSubject.DTO normalizedDTO = normalizeTimeFields(builder.build());
        validateSubjectType(normalizedDTO);

        AmRoleSubject.DTO savedDTO = super.add(normalizedDTO);
        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmRoleSubject.Event(AmRoleSubject.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmRoleSubject.DTO edit(AmRoleSubject.DTO dto) {
        AmRoleSubject.DTO preDTO = get(dto.getOid());
        if (preDTO == null) {
            return null;
        }

        AmRoleSubject.DTO savedDTO = null;
        if (dto.getStartTime() == null && dto.getEndTime() == null) {
            // startTime, endTime 모두 null 이면 repository에서 수정하지 않는다.
            savedDTO = super.edit(dto);
        } else {
            AmRoleSubject.DTO normalizedDTO = normalizeTimeFields(dto);
            savedDTO = super.edit(normalizedDTO);
        }

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmRoleSubject.Event(AmRoleSubject.Event.EDIT, savedDTO, preDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmRoleSubject.DTO remove(AmRoleSubject.DTO dto) {
        AmRoleSubject.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        AmRoleSubject.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmRoleSubject.Event(AmRoleSubject.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    public List<String> listUserOidsByRoleOid(String roleOid) {

        SearchParam roleSp = SearchParam.builder()
                .isAll(true)
                .addColumn("subjectType", List.of(AmConst.SubjectType.USER, AmConst.SubjectType.GROUP))
                .addColumn("roleOid", roleOid)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        List<AmRoleSubject.DTO> roleList = this.list(roleSp);

        Set<String> userOidSet = new HashSet<>();
        Set<String> groupOidSet = new HashSet<>();
        for (AmRoleSubject.DTO dto : roleList) {

            if (AmConst.SubjectType.USER.equals(dto.getSubjectType())) {
                userOidSet.add(dto.getSubjectOid());
            } else {
                groupOidSet.add(dto.getSubjectOid());
            }
        }

        if (!groupOidSet.isEmpty()) {
            List<String> groupUserList = hrGroupInterService.listGroupUser(new ArrayList<>(groupOidSet));
            for (String userOid : groupUserList) {
                userOidSet.add(userOid);
            }
        }

        return new ArrayList<>(userOidSet);
    }

    @Override
    public List<String> listUserOidsByGroupOid(String groupOid) {
        return hrGroupInterService.listGroupUser(groupOid);
    }
}
