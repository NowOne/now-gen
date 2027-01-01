package com.nowone.approval.persistence;

import com.nowone.approval.inter.ApprovalAdministration.*;
import com.nowone.approval.inter.ApprovalService.Box;
import java.util.*;

public interface ApprovalRepository {
    /** 실제 연결의 스키마가 인증된 회사 문맥과 일치해야 한다. */
    void requireSchema(String schema);
    /** 요청자·동작·신청 키가 모두 일치하는 기존 신청을 찾는다. */
    Optional<Ledger> previous(String action, String requester, String key);
    /** 동작까지 일치할 때만 반환한다. 변경 시 원장을 먼저 잠근다. */
    Optional<Ledger> get(String action, String oid, boolean lock);
    /** 같은 대상과 변경 단위에 진행 중인 요청이 있는지 확인한다. 빈 필드는 전체 편집이다. */
    boolean occupied(String action, String target, String field, boolean editing);
    /** 결재함 후보를 조회한 뒤 서비스에서 현재 권한과 소속을 다시 확인한다. */
    List<Ledger> page(Box box, String user, int offset, int limit);
    /** 기한 도래 또는 예약된 작업만 가져온다. */
    List<Work> due(long now, int limit);

    /** 지정 업무의 변경 이력을 최신 순으로 조회한다. */
    List<Revision> rules(String action, int limit);
    /** 동일 버전에 대한 동시 저장은 DB의 유일 제약으로 한 건만 허용한다. */
    void appendRule(String oid, String action, Revision revision);

    /** 조회 이후 변경되지 않은 실패 건만 기존 기한 도래 건 뒤로 옮긴다. */
    void defer(Work work, long now);

    record Work(String action, String oid, long version, long due) {}
    /** 신규 원장 또는 잠근 원장을 연관 행과 함께 저장한다. */
    void save(Ledger ledger);
}
