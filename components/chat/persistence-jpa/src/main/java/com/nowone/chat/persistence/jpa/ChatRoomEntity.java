package com.nowone.chat.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(name = "now_chat_room", uniqueConstraints = @UniqueConstraint(columnNames = {"direct_first", "direct_second"}))
public class ChatRoomEntity {
    @Id
    @Column(name = "oid", nullable = false, length = 50)
    protected String oid;

    @Column(name = "room_type", nullable = false, length = 32)
    protected String roomType;

    @Column(name = "direct_first", length = 50)
    protected String directFirst;

    @Column(name = "direct_second", length = 50)
    protected String directSecond;

    @Column(name = "message_seq", nullable = false)
    protected long messageSeq;

    @Column(name = "change_seq", nullable = false)
    protected long changeSeq;

    protected ChatRoomEntity() {}
}
