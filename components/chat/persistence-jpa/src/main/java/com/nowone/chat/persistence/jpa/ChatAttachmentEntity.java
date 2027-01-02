package com.nowone.chat.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(name = "now_chat_attachment")
public class ChatAttachmentEntity {
    @Id
    @Column(name = "message_oid", length = 50)
    protected String messageOid;

    @MapsId
    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "message_oid")
    protected ChatMessageEntity message;

    @Column(name = "file_name", nullable = false, length = 200)
    protected String fileName;

    @Column(name = "media_type", nullable = false, length = 64)
    protected String mediaType;

    @Lob
    @Column(nullable = false)
    protected byte[] payload;

    protected ChatAttachmentEntity() {}
}
