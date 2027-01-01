package com.nowone.hr.approval;

import jakarta.persistence.*;

/** 신청 시 저장한 HR 원문은 요청 OID로만 참조하며 결재 원장으로 복사하지 않는다. */
@Entity
@Table(name = "now_hr_profile_change", indexes = @Index(columnList = "user_oid,field_name"))
public class HrProfileChangeEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    @Column(name = "user_oid", length = 50, nullable = false, updatable = false)
    protected String userOid;

    @Column(name = "user_id", length = 200, nullable = false, updatable = false)
    protected String userId;

    @Column(name = "base_time", nullable = false, updatable = false)
    protected long baseTime;

    @Column(name = "field_name", length = 80, nullable = false, updatable = false)
    protected String fieldName;

    @Column(name = "applied_at")
    private Long appliedAt;

    @Column(name = "proposed_value", length = 200, nullable = false, updatable = false)
    protected String proposedValue;

    protected HrProfileChangeEntity() {}

    HrProfileChangeEntity(
            String oid, String userOid, String userId, long baseTime, String fieldName, String proposedValue) {
        this.oid = oid;
        this.userOid = userOid;
        this.userId = userId;
        this.baseTime = baseTime;
        this.fieldName = fieldName;
        this.proposedValue = proposedValue;
    }

    boolean applied() {
        return appliedAt != null;
    }

    void markApplied() {
        appliedAt = System.currentTimeMillis();
    }
}
