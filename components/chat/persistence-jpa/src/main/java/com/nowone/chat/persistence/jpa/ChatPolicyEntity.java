package com.nowone.chat.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(name = "now_chat_policy")
public class ChatPolicyEntity {
    @Id
    @Column(length = 50)
    protected String oid;

    @Column(name = "keep_days", nullable = false)
    protected int days;

    @Column(name = "include_files", nullable = false)
    protected boolean files;

    @Column(length = 50, nullable = false)
    protected String stamp;

    protected ChatPolicyEntity() {}
}
