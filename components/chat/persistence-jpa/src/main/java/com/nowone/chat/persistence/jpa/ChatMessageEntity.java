package com.nowone.chat.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_chat_message",
        uniqueConstraints = {
            @UniqueConstraint(columnNames = {"room_oid", "message_seq"}),
            @UniqueConstraint(columnNames = {"room_oid", "change_seq"}),
            @UniqueConstraint(columnNames = {"room_oid", "sender_oid", "request_id"}),
            @UniqueConstraint(columnNames = {"room_oid", "oid"})
        })
public class ChatMessageEntity {
    @Id
    @Column(name = "oid", nullable = false, length = 50)
    protected String oid;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "room_oid", nullable = false)
    protected ChatRoomEntity room;

    @Column(name = "sender_oid", nullable = false, length = 50)
    protected String senderOid;

    // 방과 발신자가 같은 참여 행에 속하는지 DB에서도 검사한다.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
        @JoinColumn(name = "room_oid", referencedColumnName = "room_oid", insertable = false, updatable = false),
        @JoinColumn(name = "sender_oid", referencedColumnName = "user_oid", insertable = false, updatable = false)
    })
    protected ChatMemberEntity sender;

    @Column(name = "request_id", nullable = false, length = 128)
    protected String requestId;

    @Column(name = "message_seq", nullable = false)
    protected long messageSeq;

    @Column(name = "change_seq", nullable = false)
    protected long changeSeq;

    @Column(name = "content_type", nullable = false, length = 64)
    protected String contentType;

    @Column(name = "content_version", nullable = false)
    protected int contentVersion;

    @Column(name = "sent_at")
    protected Long sentAt;

    @Column(name = "reply_to", length = 50)
    protected String replyTo;

    @Column(name = "forwarded_from", length = 50)
    protected String forwardedFrom;

    // PostgreSQL의 OID 대신 문자 열을 사용해 본문 검색과 구간 조회가 같은 값을 읽게 한다.
    @Column(name = "body", nullable = false, length = org.hibernate.Length.LONG32)
    protected String body;

    protected ChatMessageEntity() {}
}
