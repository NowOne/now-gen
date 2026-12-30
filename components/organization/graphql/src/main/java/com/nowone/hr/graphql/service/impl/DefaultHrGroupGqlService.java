/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:03:40
 */

package com.nowone.hr.graphql.service.impl;

import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.graphql.service.HrGroupGqlService;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.HrGroupUserService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultHrGroupGqlService")
public class DefaultHrGroupGqlService extends AbstractGqlService<HrGroup.DTO, String> implements HrGroupGqlService {

    protected final HrGroupService hrGroupService;
    protected final HrGroupUserService hrGroupUserService;

    public DefaultHrGroupGqlService(HrGroupService hrGroupService, HrGroupUserService hrGroupUserService) {
        super(hrGroupService);

        this.hrGroupService = hrGroupService;
        this.hrGroupUserService = hrGroupUserService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public HrGroup.DTO changeParentOrder(String oid, String parentOid, String preOid) {
        return hrGroupService.changeParentOrder(oid, parentOid, preOid);
    }

    @Override
    public HrGroup.DTO changeUseYn(String oid, String useYn) {
        return hrGroupService.changeUseYn(oid, useYn);
    }

    @Override
    public List<KeyValueDTO<Long>> groupUserCount(String groupType) {
        return hrGroupUserService.getUserCount(groupType);
    }
}
