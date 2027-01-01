package com.nowone.approval.persistence.jpa;

import com.nowone.approval.inter.ApprovalService.Status;
import com.nowone.approval.persistence.ApprovalRepository.Entry;
import jakarta.persistence.*;

@Entity
@Table(
        name = "now_approval_request",
        uniqueConstraints = @UniqueConstraint(columnNames = {"action_name", "requester_oid", "request_key"}),
        indexes = {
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
    private String ruleVersion;

    @Column(name = "requested_at", nullable = false)
    private long requestedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", length = 16, nullable = false)
    protected Status status;

    @Version
    @Column(name = "request_version", nullable = false)
    protected long version;

    protected ApprovalEntity() {}

    ApprovalEntity(Entry entry, long now) {
        oid = entry.oid();
        action = entry.action();
        requester = entry.requester();
        requestKey = entry.requestKey();
        target = entry.subject().target();
        baseVersion = entry.subject().version();
        status = Status.PENDING;
        requestedAt = now;
    }
}
