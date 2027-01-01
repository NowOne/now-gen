/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-12 18:55:22
 */

package com.nowone.share.service;

import com.nowone.cm.data.retention.RetentionPolicy;
import com.nowone.cm.service.CmService;
import com.nowone.share.cmm.dto.ShareHistory;
import java.util.Optional;

/**
 * Interface
 * @Resource(name="${bean.share.history.service:defaultShareHistoryService}")
 */
public interface ShareHistoryService extends CmService<ShareHistory.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /** 현재 회사의 감사 이력 한 건을 이벤트 시각 기준으로 모의 판정한다. 이력 내용은 반환하지 않는다. */
    Optional<RetentionPolicy.Target> previewRetention(String oid, RetentionPolicy policy, long at);

    /** 다음 버전의 예상값을 조회한다. 번호를 예약하지 않으며 JPA 저장 시 실제 버전을 확정한다. */
    Integer getNextTargetVersion(String targetType, String targetOid);

    /**
     * 원본을 참조하는 롤백 이력을 추가하고 복원 요청을 발행 구현에 전달한다.
     * 기본 구현은 변경 전 사용자 OID가 대상과 일치하는 HrUser 수정 이력만 허용한다.
     * 저장된 체크섬이 일치하고 같은 대상의 최신 버전이 원본 하나일 때만 복원한다.
     * 커밋 전 발행 중 발생한 런타임 예외는 그대로 전파하며 이력 저장이 취소되면 재시도할 수 있다.
     * 커밋 후 사용자 수정 실패로는 이력이 취소되지 않는다. 이미 처리한 원본이나 롤백 이력은 다시 사용할 수 없다.
     *
     * @param oid 원본 이력의 OID
     * @param reason 롤백 사유 (선택)
     * @throws com.nowone.cm.exception.CmException 원본이 없거나 복원할 수 없는 이력인 경우
     * @return 원본 이력. 반환값만으로 업무 데이터의 복원 여부를 알 수 없다.
     */
    ShareHistory.DTO rollback(String oid, String reason);
    /** 버전 1의 이전 버전은 존재하지 않는다. 원문은 노출하지 않는다. */
    record Changes(Integer previousVersion, Integer version, java.util.List<String> fields) {}

    Changes changes(String oid);
}
