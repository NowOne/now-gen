/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-12 18:55:22
 */

package com.nowone.share.graphql.service.impl;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.cmm.dto.ShareHistory.DTO;
import com.nowone.share.graphql.service.ShareHistoryGqlService;
import com.nowone.share.service.ShareHistoryService;
import org.springframework.stereotype.Service;

@Service("defaultShareHistoryGqlService")
public class DefaultShareHistoryGqlService extends AbstractGqlService<ShareHistory.DTO, String>
        implements ShareHistoryGqlService {

    protected final ShareHistoryService shareHistoryService;

    public DefaultShareHistoryGqlService(ShareHistoryService shareHistoryService) {
        super(shareHistoryService);

        this.shareHistoryService = shareHistoryService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public DTO rollback(String oid, String reason) {
        return shareHistoryService.rollback(oid, reason);
    }

    @Override
    public ShareHistoryService.Changes changes(String oid) {
        return shareHistoryService.changes(oid);
    }

    /** 감사 기록 생성은 내부 이벤트와 복원 경로로 제한한다. */
    @Override
    public DTO add(DTO dto) {
        throw new CmException(CmErrorCode.ACCESS_DENIED);
    }
}
