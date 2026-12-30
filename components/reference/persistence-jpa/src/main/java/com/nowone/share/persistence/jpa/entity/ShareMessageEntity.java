package com.nowone.share.persistence.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.io.Serializable;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "now_share_message")
@IdClass(ShareMessageEntity.Key.class)
@Getter
@NoArgsConstructor
public class ShareMessageEntity {
    public record Key(String company, String language, String messageKey) implements Serializable {}

    @Id
    @Column(name = "comp_oid", length = 50, nullable = false)
    private String company;

    @Id
    @Column(name = "language_code", length = 8, nullable = false)
    private String language;

    @Id
    @Column(name = "message_key", length = 100, nullable = false)
    private String messageKey;

    @Column(name = "message_text", length = 500, nullable = false)
    private String messageText;

    @Version
    @Column(name = "version_no", nullable = false)
    private long version;

    public ShareMessageEntity(Key id, String text) {
        this.company = id.company();
        this.language = id.language();
        this.messageKey = id.messageKey();
        this.messageText = text;
    }

    public void changeText(String text) {
        this.messageText = text;
    }
}
