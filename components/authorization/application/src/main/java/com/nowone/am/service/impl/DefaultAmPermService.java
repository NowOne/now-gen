/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-05 13:53:51
 */

package com.nowone.am.service.impl;

import com.nowone.am.cmm.dto.AmPerm;
import com.nowone.am.persistence.AmPermRepository;
import com.nowone.am.service.AmPermService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultAmPermService")
public class DefaultAmPermService extends AbstractCmService<AmPerm.DTO, String, AmPermRepository>
        implements AmPermService {

    protected final EventPublisher eventPublisher;

    public DefaultAmPermService(
            IdGenerator idGenerator, AmPermRepository amPermRepository, EventPublisher eventPublisher) {

        super(idGenerator, amPermRepository);

        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public AmPerm.DTO add(AmPerm.DTO dto) {

        AmPerm.DTO.DTOBuilder builder = dto.toBuilder();

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            builder.oid(newOid());
        }

        String permCode = dto.getResType() + ":" + dto.getPermAction() + ":" + dto.getPermScope();

        builder.permCode(permCode);

        dto = builder.build();

        AmPerm.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPerm.Event(AmPerm.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmPerm.DTO edit(AmPerm.DTO dto) {

        AmPerm.DTO preDTO = get(dto.getOid());

        String permCode = StringCheck.isNotEmpty(dto.getResType()) ? dto.getResType() : preDTO.getResType();
        permCode += ":" + (StringCheck.isNotEmpty(dto.getPermAction()) ? dto.getPermAction() : preDTO.getPermAction());
        permCode += ":" + (StringCheck.isNotEmpty(dto.getPermScope()) ? dto.getPermScope() : preDTO.getPermScope());

        if (!permCode.equals(preDTO.getPermCode())) {
            dto = dto.toBuilder().permCode(permCode).build();
        }

        AmPerm.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPerm.Event(AmPerm.Event.EDIT, savedDTO, preDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmPerm.DTO remove(AmPerm.DTO dto) {
        AmPerm.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        AmPerm.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPerm.Event(AmPerm.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    public Map<String, List<String>> listPermAll() {
        return repository.listPermAll();
    }

    @Override
    public List<String> listPermByUser(String userOid) {
        return repository.listPermByUser(userOid);
    }
}
