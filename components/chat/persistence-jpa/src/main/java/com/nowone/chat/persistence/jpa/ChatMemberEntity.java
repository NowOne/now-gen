package com.nowone.chat.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_chat_room_member",
        uniqueConstraints = @UniqueConstraint(columnNames = {"room_oid", "user_oid"}),
        indexes = @Index(columnList = "user_oid,room_oid"))
public class ChatMemberEntity {
    @Id
    @Column(name = "oid", nullable = false, length = 50)
    protected String oid;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "room_oid", nullable = false)
    protected ChatRoomEntity room;

    @Column(name = "user_oid", nullable = false, length = 50)
    protected String userOid;

    @Column(name = "joined_at", nullable = false)
    protected long joinedAt;

    @Column(name = "left_at")
    protected Long leftAt;

    @Column(name = "read_seq", nullable = false)
    @org.hibernate.annotations.ColumnDefault("0")
    protected long readSeq;

    @Column(name = "visible_after", nullable = false)
    @org.hibernate.annotations.ColumnDefault("0")
    protected long visibleAfter;

    @Column(name = "joined_change", nullable = false)
    @org.hibernate.annotations.ColumnDefault("0")
    protected long joinedChange;

    protected ChatMemberEntity() {}
}
