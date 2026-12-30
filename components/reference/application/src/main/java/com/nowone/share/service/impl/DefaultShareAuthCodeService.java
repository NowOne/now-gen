/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-14 11:56:33
 */

package com.nowone.share.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.share.cmm.dto.ShareAuthCode;
import com.nowone.share.persistence.ShareAuthCodeRepository;
import com.nowone.share.service.ShareAuthCodeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultShareAuthCodeService")
public class DefaultShareAuthCodeService extends AbstractCmService<ShareAuthCode.DTO, String, ShareAuthCodeRepository>
        implements ShareAuthCodeService {

    public DefaultShareAuthCodeService(IdGenerator idGenerator, ShareAuthCodeRepository shareAuthCodeRepository) {
        super(idGenerator, shareAuthCodeRepository);
    }

    @Override
    @Transactional
    public ShareAuthCode.DTO add(ShareAuthCode.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        return super.add(dto);
    }
}
