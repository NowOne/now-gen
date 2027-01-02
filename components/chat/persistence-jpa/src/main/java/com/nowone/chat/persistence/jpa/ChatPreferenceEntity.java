package com.nowone.chat.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(name = "now_chat_preference", uniqueConstraints = @UniqueConstraint(columnNames = {"user_oid", "target_oid"}))
public class ChatPreferenceEntity {
    @Id
    @Column(length = 50)
    protected String oid;

    @Column(name = "user_oid", nullable = false, length = 50)
    protected String userOid;

    @Column(name = "target_oid", nullable = false, length = 50)
    protected String scope;

    @Column(name = "alert_mode", nullable = false, length = 16)
    protected String mode;

    protected ChatPreferenceEntity() {}
}
