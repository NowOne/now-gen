/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-04 18:27:07
 */

package com.nowone.share.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.share.cmm.dto.ShareIpFilter;
import com.nowone.share.persistence.ShareIpFilterRepository;
import com.nowone.share.service.ShareIpFilterService;
import com.nowone.share.service.event.ShareModelEvents;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultShareIpFilterService")
public class DefaultShareIpFilterService extends AbstractCmService<ShareIpFilter.DTO, String, ShareIpFilterRepository>
        implements ShareIpFilterService {

    private final EventPublisher eventPublisher;

    public DefaultShareIpFilterService(
            IdGenerator idGenerator, ShareIpFilterRepository shareIpFilterRepository, EventPublisher eventPublisher) {
        super(idGenerator, shareIpFilterRepository);
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public ShareIpFilter.DTO add(ShareIpFilter.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        ShareIpFilter.DTO saved = super.add(dto);
        eventPublisher.publish(ShareModelEvents.ipFilter(ShareIpFilter.Event.ADD, saved, null));
        return saved;
    }

    @Override
    @Transactional
    public ShareIpFilter.DTO edit(ShareIpFilter.DTO dto) {
        ShareIpFilter.DTO before = repository.getForUpdate(dto.getOid());
        ShareIpFilter.DTO saved = super.edit(dto);
        eventPublisher.publish(ShareModelEvents.ipFilter(ShareIpFilter.Event.EDIT, saved, before));
        return saved;
    }

    @Override
    @Transactional
    public ShareIpFilter.DTO remove(ShareIpFilter.DTO dto) {
        ShareIpFilter.DTO removed = super.remove(dto);
        if (removed != null) {
            eventPublisher.publish(ShareModelEvents.ipFilter(ShareIpFilter.Event.REMOVE, removed, null));
        }
        return removed;
    }
}
