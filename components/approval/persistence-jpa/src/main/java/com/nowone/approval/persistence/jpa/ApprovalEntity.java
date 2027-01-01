package com.nowone.approval.persistence.jpa;

import com.nowone.approval.inter.ApprovalService.Status;
import jakarta.persistence.*;

@Entity
@Table(
        name = "now_approval_request",
        uniqueConstraints = {
            @UniqueConstraint(columnNames = {"action_name", "requester_oid", "request_key"}),
            @UniqueConstraint(columnNames = {"action_name", "target_oid", "active_slot"})
        },
        indexes = {
            @Index(columnList = "next_work_at"),
            @Index(columnList = "requester_oid,approval_status,requested_at"),
            @Index(columnList = "action_name,target_oid,approval_status")
        })
public class ApprovalEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    @Column(name = "action_name", length = 80, nullable = false)
    protected String action;

    @Column(name = "requester_oid", length = 50, nullable = false)
    protected String requester;

    @Column(name = "request_key", length = 64, nullable = false)
    protected String requestKey;

    @Column(name = "target_oid", length = 50, nullable = false)
    protected String target;

    @Column(name = "base_version", length = 80, nullable = false)
    protected String baseVersion;

    @Column(name = "rule_version", length = 80)
    protected String ruleVersion;

    @Column(name = "requested_at", nullable = false)
    protected long requestedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", length = 16, nullable = false)
    protected Status status;

    @Column(name = "request_version", nullable = false)
    protected long version;

    @Column(name = "active_slot", length = 80, nullable = false)
    protected String slot;

    @Column(name = "original_reviewer", length = 50)
    protected String originalReviewer;

    @Column(name = "edit_locked", nullable = false)
    protected boolean editLocked;

    @Lob
    @Column(name = "rule_snapshot", nullable = false)
    protected String snapshot;

    @Lob
    @Column(name = "evidence_value")
    protected String evidence;

    @Column(name = "next_work_at")
    protected Long nextWork;

    protected ApprovalEntity() {}
}
