package com.nowone.chat.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_chat_work",
        uniqueConstraints = @UniqueConstraint(columnNames = {"room_oid", "creator", "request_id"}))
public class ChatWorkEntity {
    @Id
    @Column(length = 50)
    protected String oid;

    @Column(name = "room_oid", length = 50, nullable = false)
    protected String roomOid;

    @Column(length = 50, nullable = false)
    protected String creator;

    @Column(name = "request_id", length = 128, nullable = false)
    protected String requestId;

    @Column(length = 16, nullable = false)
    protected String kind;

    @Column(length = 500, nullable = false)
    protected String title;

    @Column(length = 3000, nullable = false)
    protected String people;

    @Column(name = "due_at", nullable = false)
    protected long due;

    @Column(nullable = false)
    protected boolean done;

    protected ChatWorkEntity() {}
}
