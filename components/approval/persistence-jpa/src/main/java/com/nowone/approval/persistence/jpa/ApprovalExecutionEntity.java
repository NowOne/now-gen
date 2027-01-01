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
    private ApprovalEntity request;

    @Column(name = "attempt_no", nullable = false)
    private int attempt;

    @Column(name = "execution_key", length = 80, nullable = false)
    private String executionKey;

    @Column(name = "execution_mode", length = 16, nullable = false)
    private String mode;

    @Column(name = "execution_status", length = 16, nullable = false)
    private String status;

    @Column(name = "scheduled_at")
    private Long scheduledAt;

    @Column(name = "started_at")
    private Long startedAt;

    @Column(name = "finished_at")
    private Long finishedAt;

    @Column(name = "result_ref", length = 100)
    private String resultRef;

    @Column(name = "error_code", length = 80)
    private String errorCode;

    protected ApprovalExecutionEntity() {}

    ApprovalExecutionEntity(String oid, ApprovalEntity request, long now) {
        this.oid = oid;
        this.request = request;
        attempt = 1;
        executionKey = request.oid;
        mode = "IMMEDIATE";
        status = "RUNNING";
        startedAt = now;
    }

    void succeeded(long now, String target) {
        if (!"RUNNING".equals(status)) throw new IllegalStateException("실행 중인 결재가 아닙니다.");
        status = "SUCCEEDED";
        finishedAt = now;
        resultRef = target;
    }
}
