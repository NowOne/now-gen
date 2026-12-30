/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-30 22:53:59
 */

package com.nowone.share.persistence;

import com.nowone.cm.persistence.CmTreeRepository;
import com.nowone.share.cmm.dto.ShareGroup;

/**
 * Interface
 * @Resource(name="${bean.share.group.repository:shareGroupJPAdapterRepository}")
 */
public interface ShareGroupRepository extends CmTreeRepository<ShareGroup.DTO, String> {

    /** 현재 스키마의 루트 순번 변경을 트랜잭션 종료까지 직렬화한다. 빈 트리에도 적용한다. */
    void lockRootOrder();
}
