package com.nowone.chat.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_chat_revision",
        uniqueConstraints = {
            @UniqueConstraint(columnNames = {"message_oid", "request_id"}),
            @UniqueConstraint(columnNames = {"room_oid", "previous_seq"})
        })
public class ChatRevisionEntity {
    @Id
    @Column(length = 50)
    protected String oid;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "message_oid", nullable = false)
    protected ChatMessageEntity message;

    @Column(name = "room_oid", nullable = false, length = 50)
    protected String roomOid;

    @Column(name = "request_id", nullable = false, length = 128)
    protected String requestId;

    @Column(nullable = false, length = 50)
    protected String actor;

    @Column(name = "changed_at", nullable = false)
    protected long at;

    @Column(nullable = false, length = 12)
    protected String action;

    @Column(name = "previous_seq", nullable = false)
    protected long previous;

    @Column(name = "next_seq", nullable = false)
    protected long version;

    @Column(length = org.hibernate.Length.LONG32)
    protected String body;

    protected ChatRevisionEntity() {}
}
