/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-30 22:53:59
 */

package com.nowone.share.service;

import com.nowone.cm.service.CmTreeService;
import com.nowone.share.cmm.dto.ShareGroup;

/**
 * Interface
 * @Resource(name="${bean.share.group.service:defaultShareGroupService}")
 */
public interface ShareGroupService extends CmTreeService<ShareGroup.DTO, String> {

    /** 같은 삭제 작업에 속하는 그룹만 복원한다. 원래 부모가 사라졌을 때 대체 부모를 지정한다. */
    int restore(String company, String oid, String alternative);

    enum ChildAction {
        DELETE_LEAF,
        PROMOTE,
        MOVE
    }

    /** 부모 삭제 전에 각 직계 자식에 적용할 처리와 이동 대상이다. */
    record ChildPlan(ChildAction action, String destination) {}

    /** 도메인이 직계 자식 모두를 명시한 경우에만 한 트랜잭션에서 이동·승격·말단 삭제한다. */
    ShareGroup.DTO removeWithChildren(ShareGroup.DTO dto, java.util.Map<String, ChildPlan> plan);
}
