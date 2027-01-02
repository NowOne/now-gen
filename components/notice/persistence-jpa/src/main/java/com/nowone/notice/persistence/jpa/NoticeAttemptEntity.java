package com.nowone.notice.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_notice_attempt",
        uniqueConstraints = @UniqueConstraint(columnNames = {"company_oid", "event_id", "recipient_oid", "attempt_no"}))
public class NoticeAttemptEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "company_oid", referencedColumnName = "company_oid", nullable = false),
        @JoinColumn(name = "event_id", referencedColumnName = "event_id", nullable = false),
        @JoinColumn(name = "recipient_oid", referencedColumnName = "recipient_oid", nullable = false)
    })
    protected NoticeOutboxEntity notice;

    @Column(name = "attempt_no", nullable = false)
    protected int attemptNo;

    @Column(name = "attempted_at", nullable = false)
    protected long attemptedAt;

    @Column(name = "state", length = 16, nullable = false)
    protected String state;

    protected NoticeAttemptEntity() {}
}
