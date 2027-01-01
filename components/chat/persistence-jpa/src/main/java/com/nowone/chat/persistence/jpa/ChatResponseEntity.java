package com.nowone.chat.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_chat_card_response",
        uniqueConstraints = {
            @UniqueConstraint(columnNames = {"message_oid", "responder_oid"}),
            @UniqueConstraint(columnNames = {"room_oid", "change_seq"})
        })
public class ChatResponseEntity {
    @Id
    @Column(name = "oid", nullable = false, length = 50)
    protected String oid;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumns({
        @JoinColumn(name = "room_oid", referencedColumnName = "room_oid", nullable = false),
        @JoinColumn(name = "message_oid", referencedColumnName = "oid", nullable = false)
    })
    protected ChatMessageEntity message;

    @Column(name = "responder_oid", nullable = false, length = 50)
    protected String responderOid;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
        @JoinColumn(name = "room_oid", referencedColumnName = "room_oid", insertable = false, updatable = false),
        @JoinColumn(name = "responder_oid", referencedColumnName = "user_oid", insertable = false, updatable = false)
    })
    protected ChatMemberEntity responder;

    @Column(name = "response_value", nullable = false, length = 128)
    protected String responseValue;

    @Column(name = "change_seq", nullable = false)
    protected long changeSeq;

    protected ChatResponseEntity() {}
}
