package com.nowone.notice.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_notice_outbox",
        uniqueConstraints = @UniqueConstraint(columnNames = {"company_oid", "event_id", "recipient_oid"}),
        indexes = {
            @Index(columnList = "company_oid,state,next_at"),
            @Index(columnList = "company_oid,recipient_oid,state,delivered_at"),
            @Index(columnList = "company_oid,state,ack_required,ack_at,escalated_at,ack_due_at")
        })
public class NoticeOutboxEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    @Column(name = "company_oid", length = 50, nullable = false)
    protected String company;

    @Column(name = "event_id", length = 128, nullable = false)
    protected String eventId;

    @Column(name = "recipient_oid", length = 50, nullable = false)
    protected String recipient;

    @Column(name = "importance", length = 12, nullable = false)
    protected String importance;

    @Column(name = "title", length = 250, nullable = false)
    protected String title;

    @Column(name = "body", length = 2000, nullable = false)
    protected String body;

    @Column(name = "due_at", nullable = false)
    protected long dueAt;

    @Column(name = "next_at", nullable = false)
    protected long nextAt;

    @Column(name = "attempts", nullable = false)
    protected int attempts;

    @Column(name = "state", length = 16, nullable = false)
    protected String state;

    @Column(name = "delivered_at")
    protected Long deliveredAt;

    @Column(name = "ack_required", nullable = false)
    protected boolean ackRequired;

    @Column(name = "ack_due_at")
    protected Long ackDueAt;

    @Column(name = "read_at")
    protected Long readAt;

    @Column(name = "ack_at")
    protected Long ackAt;

    @Column(name = "escalated_at")
    protected Long escalatedAt;

    protected NoticeOutboxEntity() {}
}
