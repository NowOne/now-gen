package com.nowone.approval.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_approval_execution",
        uniqueConstraints = @UniqueConstraint(columnNames = {"request_oid", "attempt_no"}),
        indexes = @Index(columnList = "execution_status,scheduled_at"))
public class ApprovalExecutionEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "request_oid", nullable = false)
    protected ApprovalEntity request;

    @Column(name = "attempt_no", nullable = false)
    protected int attempt;

    @Column(name = "execution_key", length = 80, nullable = false)
    protected String executionKey;

    @Column(name = "execution_mode", length = 16, nullable = false)
    protected String mode;

    @Column(name = "execution_status", length = 16, nullable = false)
    protected String status;

    @Column(name = "scheduled_at")
    protected Long scheduledAt;

    @Column(name = "started_at")
    protected Long startedAt;

    @Column(name = "finished_at")
    protected Long finishedAt;

    @Column(name = "result_ref", length = 100)
    protected String resultRef;

    @Column(name = "error_code", length = 80)
    protected String errorCode;

    protected ApprovalExecutionEntity() {}
}
