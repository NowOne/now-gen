package com.nowone.approval.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(name = "now_approval_step", uniqueConstraints = @UniqueConstraint(columnNames = {"request_oid", "step_no"}))
public class ApprovalStepEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "request_oid", nullable = false)
    protected ApprovalEntity request;

    @Column(name = "step_no", nullable = false)
    protected int stepNo;

    @Column(name = "approval_rule", length = 24, nullable = false)
    protected String approvalRule;

    @Column(name = "required_count")
    protected Integer requiredCount;

    @Column(name = "rejection_rule", length = 24, nullable = false)
    protected String rejectionRule;

    @Column(name = "step_status", length = 16, nullable = false)
    protected String status;

    @Column(name = "due_at")
    protected Long dueAt;

    protected ApprovalStepEntity() {}
}
