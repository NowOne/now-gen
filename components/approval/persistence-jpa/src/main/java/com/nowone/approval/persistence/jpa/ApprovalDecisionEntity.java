package com.nowone.approval.persistence.jpa;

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
    protected ApprovalReviewerEntity reviewer;

    @Column(name = "actor_oid", length = 50, nullable = false)
    protected String actor;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision_type", length = 16, nullable = false)
    protected Status type;

    @Column(name = "decision_reason", length = 500)
    protected String reason;

    @Column(name = "decision_key", length = 64, nullable = false)
    protected String decisionKey;

    @Column(name = "request_version", nullable = false)
    protected long version;

    @Column(name = "decided_at", nullable = false)
    protected long decidedAt;

    protected ApprovalDecisionEntity() {}
}
