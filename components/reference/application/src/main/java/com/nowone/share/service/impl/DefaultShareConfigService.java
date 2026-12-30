/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:17:47
 */

package com.nowone.share.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.cmm.dto.ShareSetting;
import com.nowone.share.persistence.ShareConfigRepository;
import com.nowone.share.service.ShareConfigService;
import com.nowone.share.service.event.ShareModelEvents;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.core.env.Environment;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultShareConfigService")
@ImportRuntimeHints(ShareConfigDefinitions.class)
public class DefaultShareConfigService extends AbstractCmService<ShareConfig.DTO, String, ShareConfigRepository>
        implements ShareConfigService {

    private final EventPublisher eventPublisher;
    private final Map<String, ShareSetting> definitions;

    public DefaultShareConfigService(
            IdGenerator idGenerator,
            ShareConfigRepository shareConfigRepository,
            EventPublisher eventPublisher,
            @Value("classpath*:" + ShareConfigDefinitions.LOCATION) Resource[] files,
            Environment environment) {
        super(idGenerator, shareConfigRepository);
        this.eventPublisher = eventPublisher;
        this.definitions = ShareConfigDefinitions.read(files, environment);
    }

    @Override
    public Map<String, ShareSetting> definitions() {
        return definitions;
    }

    private void validate(String key, String value) {
        ShareSetting definition = definitions.get(key);
        if (definition == null) {
            if (key != null && key.startsWith("ssx.")) throw new IllegalArgumentException("미등록 설정 키");
            return;
        }
        definition.validateCompanyValue(value);
    }

    @Override
    @Transactional
    public ShareConfig.DTO add(ShareConfig.DTO dto) {
        validate(dto.getConfigId(), dto.getConfigValue());
        if (definitions.containsKey(dto.getConfigId())
                && getFirst(SearchParam.builder()
                                .addColumn("configId", dto.getConfigId())
                                .build())
                        != null) {
            throw new IllegalArgumentException("중복 설정 키");
        }
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        ShareConfig.DTO saved = super.add(dto);
        eventPublisher.publish(ShareModelEvents.config(ShareConfig.Event.ADD, saved));
        return saved;
    }

    @Override
    @Transactional
    public ShareConfig.DTO edit(ShareConfig.DTO dto) {
        ShareConfig.DTO previous = get(dto.getOid());
        if (previous != null) {
            String key = previous.getConfigId();
            if (dto.getConfigId() != null
                    && !key.equals(dto.getConfigId())
                    && (key.startsWith("ssx.") || dto.getConfigId().startsWith("ssx."))) {
                throw new IllegalArgumentException("설정 키 변경 불가");
            }
            validate(key, dto.getConfigValue() == null ? previous.getConfigValue() : dto.getConfigValue());
        }
        ShareConfig.DTO saved = super.edit(dto);
        eventPublisher.publish(ShareModelEvents.config(ShareConfig.Event.EDIT, saved));
        return saved;
    }

    @Override
    @Transactional
    public ShareConfig.DTO remove(ShareConfig.DTO dto) {
        ShareConfig.DTO removed = super.remove(dto);
        if (removed != null) {
            eventPublisher.publish(ShareModelEvents.config(ShareConfig.Event.REMOVE, removed));
        }
        return removed;
    }
}
