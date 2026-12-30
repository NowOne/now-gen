/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-12 18:55:22
 */

package com.nowone.share.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.service.ShareHistoryService;

/**
 * Interface
 * @Resource(name="${bean.share.history.gql.service:defaultShareHistoryGqlService}")
 */
public interface ShareHistoryGqlService extends GqlService<ShareHistory.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 원본 이력의 OID와 사유로 롤백을 요청하고 원본 이력을 반환한다.
     * 기본 구현은 체크섬이 일치하고 아직 롤백하지 않은 HrUser 최신 수정 이력만 허용한다. 사용자 수정은 커밋 후 처리한다.
     */
    ShareHistory.DTO rollback(String oid, String reason);

    ShareHistoryService.Changes changes(String oid);
}
