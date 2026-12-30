/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-12 18:55:22
 */

package com.nowone.share.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.share.cmm.dto.ShareHistory;

/**
 * Interface
 * @Resource(name="${bean.share.history.repository:shareHistoryJPAdapterRepository}")
 */
public interface ShareHistoryRepository extends CmRepository<ShareHistory.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================
    /** 롤백 요청이 끝날 때까지 원본 행을 잠근다. 원본이 없으면 DATA_NOT_FOUND로 거부한다. */
    ShareHistory.DTO lockByOid(String oid);

    /**
     * 원본 행을 잠근 뒤 호출한다. 대상의 채번 잠금을 트랜잭션 종료까지 유지하며
     * 이미 롤백됐거나 같은 대상에 동일 또는 더 높은 버전의 다른 이력이 있는지 확인한다.
     */
    boolean hasRollbackConflict(ShareHistory.DTO original);

    /** 다음 버전의 예상값을 조회한다. 번호를 예약하지 않으며 JPA 저장 시 실제 버전을 확정한다. */
    Integer getNextTargetVersion(String targetType, String targetOid);
}
