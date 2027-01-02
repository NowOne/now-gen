package com.nowone.hr.approval;

import jakarta.persistence.*;

/** 신청 원문과 반영한 버전만 기록한다. 메타 값은 복사하지 않는다. */
@Entity
@Table(
        name = "now_hr_field_change",
        uniqueConstraints = @UniqueConstraint(columnNames = {"field_key", "applied_version"}))
public class HrFieldChangeEntity {
    @Id
    @Column(length = 50)
    String oid;

    @Column(name = "field_key", nullable = false, length = 30, updatable = false)
    String fieldKey;

    @Column(name = "base_version", nullable = false, updatable = false)
    long baseVersion;

    @Column(name = "base_type", nullable = false, length = 12, updatable = false)
    String baseType;

    @Column(name = "next_type", nullable = false, length = 12, updatable = false)
    String nextType;

    @Column(name = "row_count", nullable = false, updatable = false)
    long rowCount;

    @Column(name = "applied_version")
    Long appliedVersion;

    protected HrFieldChangeEntity() {}
}
