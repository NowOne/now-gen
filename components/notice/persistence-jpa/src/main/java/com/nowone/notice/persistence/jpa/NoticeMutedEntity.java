package com.nowone.notice.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_notice_muted",
        uniqueConstraints = @UniqueConstraint(columnNames = {"company_oid", "recipient_oid", "importance"}))
public class NoticeMutedEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    @Column(name = "company_oid", length = 50, nullable = false)
    protected String company;

    @Column(name = "recipient_oid", length = 50, nullable = false)
    protected String recipient;

    @Column(name = "importance", length = 12, nullable = false)
    protected String importance;

    protected NoticeMutedEntity() {}
}
