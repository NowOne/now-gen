package com.nowone.approval.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_approval_reviewer",
        uniqueConstraints = @UniqueConstraint(columnNames = {"step_oid", "user_oid"}),
        indexes = @Index(columnList = "user_oid,assignment_status"))
public class ApprovalReviewerEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "step_oid", nullable = false)
    protected ApprovalStepEntity step;

    @Column(name = "user_oid", length = 50, nullable = false)
    protected String userOid;

    @Column(name = "assignment_status", length = 16, nullable = false)
    protected String status;

    @Column(name = "assigned_at", nullable = false)
    protected long assignedAt;

    @Lob
    @Column(name = "candidate_sources", nullable = false)
    protected String sources;

    protected ApprovalReviewerEntity() {}
}
