/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:53
 */

package com.nowone.am.graphql.service.impl;

import com.nowone.am.cmm.dto.AmPermSubjectCond;
import com.nowone.am.graphql.service.AmPermSubjectCondGqlService;
import com.nowone.am.service.AmPermSubjectCondService;
import com.nowone.am.service.AmPermSubjectService;
import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.share.inter.ShareModelInterService;
import org.springframework.stereotype.Service;

@Service("defaultAmPermSubjectCondGqlService")
public class DefaultAmPermSubjectCondGqlService extends AbstractGqlService<AmPermSubjectCond.DTO, String>
        implements AmPermSubjectCondGqlService {

    protected final AmPermSubjectService amPermSubjectService;

    protected final ShareModelInterService shareModelInterService;

    public DefaultAmPermSubjectCondGqlService(
            AmPermSubjectCondService amPermSubjectCondService,
            AmPermSubjectService amPermSubjectService,
            ShareModelInterService shareModelInterService) {
        super(amPermSubjectCondService);

        this.amPermSubjectService = amPermSubjectService;
        this.shareModelInterService = shareModelInterService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public AmPermSubjectCond.DTO add(AmPermSubjectCond.DTO dto) {
        return amPermSubjectService.addCond(dto);
    }

    @Override
    public AmPermSubjectCond.DTO remove(AmPermSubjectCond.DTO dto) {
        String oid = dto.getOid();
        return amPermSubjectService.removeCond(oid);
    }
}
