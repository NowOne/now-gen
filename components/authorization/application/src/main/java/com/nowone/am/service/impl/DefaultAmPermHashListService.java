/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:50:00
 */

package com.nowone.am.service.impl;

import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.am.persistence.AmPermHashListRepository;
import com.nowone.am.service.AmPermHashListService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultAmPermHashListService")
public class DefaultAmPermHashListService
        extends AbstractCmService<AmPermHashList.DTO, String, AmPermHashListRepository>
        implements AmPermHashListService {

    protected final EventPublisher eventPublisher;

    public DefaultAmPermHashListService(
            IdGenerator idGenerator, AmPermHashListRepository amPermHashListRepository, EventPublisher eventPublisher) {
        super(idGenerator, amPermHashListRepository);

        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public AmPermHashList.DTO add(AmPermHashList.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        AmPermHashList.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPermHashList.Event(AmPermHashList.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmPermHashList.DTO remove(AmPermHashList.DTO dto) {
        AmPermHashList.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        AmPermHashList.DTO removedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPermHashList.Event(AmPermHashList.Event.REMOVE, removedDTO, beforeDTO));
        }

        return removedDTO;
    }

    @Override
    public void addList(String hashOid, List<String> permList) {
        if (hashOid == null || permList == null) {
            return;
        }

        long curTime = DateUtil.currentTime();

        for (String permOid : permList) {
            AmPermHashList.DTO dto = AmPermHashList.DTO
                    .builder()
                    .oid(newOid())
                    .hashOid(hashOid)
                    .permOid(permOid)
                    .insertTime(curTime)
                    .build();

            add(dto);
        }
    }
}
