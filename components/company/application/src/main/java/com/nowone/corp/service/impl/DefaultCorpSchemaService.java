/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 16:04:52
 */

package com.nowone.corp.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.corp.cmm.dto.CorpSchema;
import com.nowone.corp.persistence.CorpSchemaRepository;
import com.nowone.corp.service.CorpSchemaService;
import org.springframework.stereotype.Service;

@Service("defaultCorpSchemaService")
public class DefaultCorpSchemaService extends AbstractCmService<CorpSchema.DTO, String, CorpSchemaRepository>
        implements CorpSchemaService {

    public DefaultCorpSchemaService(IdGenerator idGenerator, CorpSchemaRepository corpSchemaRepository) {
        super(idGenerator, corpSchemaRepository);
    }

    /*
    @Override
    @Transactional
    public CorpSchema.DTO add(CorpSchema.DTO dto) {
        if(StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        return super.add(dto);
    }
    */
}
