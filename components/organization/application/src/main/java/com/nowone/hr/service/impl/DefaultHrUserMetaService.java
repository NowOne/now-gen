/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 14:55:09
 */

package com.nowone.hr.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.cmm.dto.HrUserMeta.DTO;
import com.nowone.hr.persistence.HrUserMetaRepository;
import com.nowone.hr.service.HrUserMetaService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultHrUserMetaService")
public class DefaultHrUserMetaService extends AbstractCmService<HrUserMeta.DTO, String, HrUserMetaRepository>
        implements HrUserMetaService {

    protected final EventPublisher eventPublisher;
    private HrFieldPolicy fieldPolicy = new HrFields(null, java.util.Optional.empty());

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void fields(HrFieldPolicy policy) {
        fieldPolicy = policy;
    }

    private final CmValidator<ValidTarget<HrUserMeta.DTO>> hrUserMetaValidator;

    public DefaultHrUserMetaService(
            IdGenerator idGenerator,
            HrUserMetaRepository hrUserMetaRepository,
            EventPublisher eventPublisher,
            CmValidator<ValidTarget<HrUserMeta.DTO>> hrUserMetaValidator) {
        super(idGenerator, hrUserMetaRepository);
        this.eventPublisher = eventPublisher;
        this.hrUserMetaValidator = hrUserMetaValidator;
    }

    @Override
    @Transactional
    public HrUserMeta.DTO add(HrUserMeta.DTO dto) {
        hrUserMetaValidator.validate(new ValidTarget<>(dto), "add");
        fieldPolicy.check("user", null, dto.getMetaType(), dto.getMetaValue());

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        HrUserMeta.DTO savedDTO = repository.add(dto);

        if (eventPublisher != null) {
            eventPublisher.publish(new HrUserMeta.Event(HrUserMeta.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public HrUserMeta.DTO edit(HrUserMeta.DTO dto) {
        if (dto.getMetaType() != null) {
            hrUserMetaValidator.validate(new ValidTarget<>(dto), "edit");
        }

        HrUserMeta.DTO beforeDTO = get(dto.getOid());
        if (beforeDTO != null
                && HrConst.UserMeta.PERSON_OID.equals(beforeDTO.getMetaType())
                && (!beforeDTO.isUse()
                        || CmConst.ItemStatus.DISABLED.equals(dto.getItemStatus())
                        || (dto.getMetaType() != null && !dto.getMetaType().equals(beforeDTO.getMetaType())))) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        // 부분 수정과 재활성화는 저장 후의 참조를 검사하되 생략한 필드를 다시 쓰지 않는다.
        if (dto.getMetaType() == null && beforeDTO != null && (dto.getMetaValue() != null || dto.isUse())) {
            HrUserMeta.DTO target = dto.toBuilder()
                    .metaType(beforeDTO.getMetaType())
                    .metaValue(dto.getMetaValue() != null ? dto.getMetaValue() : beforeDTO.getMetaValue())
                    .build();
            hrUserMetaValidator.validate(new ValidTarget<>(target), "edit");
        }
        if (beforeDTO != null)
            fieldPolicy.check(
                    "user",
                    beforeDTO.getMetaType(),
                    dto.getMetaType(),
                    dto.getMetaValue() != null ? dto.getMetaValue() : beforeDTO.getMetaValue());
        HrUserMeta.DTO savedDTO = super.edit(dto);

        if (eventPublisher != null) {
            eventPublisher.publish(new HrUserMeta.Event(HrUserMeta.Event.EDIT, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public HrUserMeta.DTO remove(HrUserMeta.DTO dto) {
        HrUserMeta.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null || CmConst.ItemStatus.DISABLED.equals(beforeDTO.getItemStatus())) {
            return beforeDTO;
        }

        // 부서 참조 등은 그대로 보존한다. 사람 연결 해제 시 연결 값·표시명만 파기하며 계정 FK는 유지한다.
        fieldPolicy.check("user", beforeDTO.getMetaType(), null, beforeDTO.getMetaValue());
        boolean unlink = HrConst.UserMeta.PERSON_OID.equals(beforeDTO.getMetaType());
        HrUserMeta.DTO removedDTO = repository.edit(HrUserMeta.DTO
                .builder()
                .oid(beforeDTO.getOid())
                .metaName(unlink ? "[removed]" : null)
                .metaValue(unlink ? "[removed]" : null)
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .updateUser(dto.getUpdateUser())
                .build());

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(
                    new HrUserMeta.Event(HrUserMeta.Event.REMOVE, removedDTO, unlink ? null : beforeDTO));
        }

        return removedDTO;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Profile> profiles(String personOid) {
        if (StringCheck.isEmpty(personOid, true)) return List.of();
        SearchParam search = SearchParam.builder()
                .addColumn("metaType", HrConst.UserMeta.PERSON_OID, OpType.EQUAL)
                .addColumn("metaValue", personOid, OpType.EQUAL)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED, OpType.EQUAL)
                .build();
        return repository.list(search).stream()
                .filter(row -> row.isUse()
                        && personOid.equals(row.getMetaValue())
                        && HrConst.UserMeta.PERSON_OID.equals(row.getMetaType()))
                .map(row -> new Profile(row.getUserOid(), row.getMetaName()))
                .distinct()
                .toList();
    }

    @Override
    public List<DTO> listUser(String userOid) {
        SearchParam sp = SearchParam.builder().addColumn("userOid", userOid).build();

        return repository.list(sp);
    }

    @Override
    public DTO get(String userOid, String metaType) {
        SearchParam sp = SearchParam.builder()
                .addColumn("userOid", userOid)
                .addColumn("metaType", metaType)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        return getFirst(sp);
    }
}
