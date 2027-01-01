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
    private int stepNo;

    @Column(name = "approval_rule", length = 24, nullable = false)
    private String approvalRule;

    @Column(name = "required_count")
    private Integer requiredCount;

    @Column(name = "rejection_rule", length = 24, nullable = false)
    private String rejectionRule;

    @Column(name = "step_status", length = 16, nullable = false)
    protected String status;

    @Column(name = "due_at")
    private Long dueAt;

    protected ApprovalStepEntity() {}

    ApprovalStepEntity(String oid, ApprovalEntity request) {
        this.oid = oid;
        this.request = request;
        stepNo = 1;
        approvalRule = "ONE";
        requiredCount = 1;
        rejectionRule = "ONE";
        status = "PENDING";
    }

    boolean single() {
        return stepNo == 1
                && "ONE".equals(approvalRule)
                && Integer.valueOf(1).equals(requiredCount)
                && "ONE".equals(rejectionRule);
    }
}
