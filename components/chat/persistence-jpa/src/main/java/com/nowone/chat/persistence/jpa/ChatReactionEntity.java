package com.nowone.chat.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(name = "now_chat_reaction", uniqueConstraints = @UniqueConstraint(columnNames = {"message_oid", "user_oid"}))
public class ChatReactionEntity {
    @Id
    @Column(name = "oid", nullable = false, length = 50)
    protected String oid;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "message_oid", nullable = false)
    protected ChatMessageEntity message;

    @Column(name = "user_oid", nullable = false, length = 50)
    protected String userOid;

    protected ChatReactionEntity() {}
}
