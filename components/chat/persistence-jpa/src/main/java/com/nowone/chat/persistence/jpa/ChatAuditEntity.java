package com.nowone.chat.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(name = "now_chat_audit")
public class ChatAuditEntity {
    @Id
    @Column(length = 50)
    protected String oid;

    @Column(length = 50, nullable = false)
    protected String actor;

    @Column(length = 50, nullable = false)
    protected String company;

    @Column(name = "acted_at", nullable = false)
    protected long at;

    @Column(length = 16, nullable = false)
    protected String action;

    @Column(name = "target_scope", length = 200, nullable = false)
    protected String scope;

    @Column(nullable = false)
    protected int total;

    protected ChatAuditEntity() {}
}
