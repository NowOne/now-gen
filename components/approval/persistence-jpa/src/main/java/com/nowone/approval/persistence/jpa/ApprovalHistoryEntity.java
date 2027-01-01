package com.nowone.approval.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(name = "now_approval_history", uniqueConstraints = @UniqueConstraint(columnNames = {"request_oid", "event_no"}))
public class ApprovalHistoryEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "request_oid", nullable = false)
    protected ApprovalEntity request;

    @Column(name = "event_no", nullable = false)
    protected int eventNo;

    @Column(name = "event_type", length = 32, nullable = false)
    protected String eventType;

    @Column(name = "actor_oid", length = 50)
    protected String actor;

    @Column(name = "reference_oid", length = 50)
    protected String reference;

    @Column(name = "occurred_at", nullable = false)
    protected long occurredAt;

    @Column(name = "previous_state", length = 32)
    protected String previous;

    @Column(name = "next_state", length = 32)
    protected String next;

    @Column(name = "event_reason", length = 500)
    protected String reason;

    protected ApprovalHistoryEntity() {}
}
