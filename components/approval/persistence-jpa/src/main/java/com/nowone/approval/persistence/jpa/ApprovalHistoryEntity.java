package com.nowone.approval.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(name = "now_approval_history", uniqueConstraints = @UniqueConstraint(columnNames = {"request_oid", "event_no"}))
public class ApprovalHistoryEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "request_oid", nullable = false)
    private ApprovalEntity request;

    @Column(name = "event_no", nullable = false)
    private int eventNo;

    @Column(name = "event_type", length = 32, nullable = false)
    private String eventType;

    @Column(name = "actor_oid", length = 50)
    private String actor;

    @Column(name = "reference_oid", length = 50)
    private String reference;

    @Column(name = "occurred_at", nullable = false)
    private long occurredAt;

    protected ApprovalHistoryEntity() {}

    ApprovalHistoryEntity(
            String oid,
            ApprovalEntity request,
            int eventNo,
            String eventType,
            String actor,
            String reference,
            long now) {
        this.oid = oid;
        this.request = request;
        this.eventNo = eventNo;
        this.eventType = eventType;
        this.actor = actor;
        this.reference = reference;
        occurredAt = now;
    }
}
