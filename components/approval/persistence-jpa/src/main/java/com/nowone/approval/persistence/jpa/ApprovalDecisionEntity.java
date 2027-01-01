package com.nowone.approval.persistence.jpa;

import com.nowone.approval.inter.ApprovalService.Decision;
import com.nowone.approval.inter.ApprovalService.Status;
import jakarta.persistence.*;

@Entity
@Table(
        name = "now_approval_decision",
        uniqueConstraints = {
            @UniqueConstraint(columnNames = {"reviewer_oid", "decision_key"}),
            @UniqueConstraint(columnNames = {"reviewer_oid", "actor_oid", "request_version"})
        })
public class ApprovalDecisionEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_oid", nullable = false)
    private ApprovalReviewerEntity reviewer;

    @Column(name = "actor_oid", length = 50, nullable = false)
    private String actor;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision_type", length = 16, nullable = false)
    private Status type;

    @Column(name = "decision_reason", length = 500)
    private String reason;

    @Column(name = "decision_key", length = 64, nullable = false)
    private String decisionKey;

    @Column(name = "request_version", nullable = false)
    private long version;

    @Column(name = "decided_at", nullable = false)
    private long decidedAt;

    protected ApprovalDecisionEntity() {}

    ApprovalDecisionEntity(String oid, ApprovalReviewerEntity reviewer, String actor, Decision decision, long now) {
        this.oid = oid;
        this.reviewer = reviewer;
        this.actor = actor;
        type = decision.status();
        reason = decision.reason();
        decisionKey = decision.key();
        version = decision.version();
        decidedAt = now;
    }

    Decision decision() {
        return new Decision(version, type, reason, decisionKey);
    }
}
