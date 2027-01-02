package com.nowone.notice.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_notice_template",
        uniqueConstraints =
                @UniqueConstraint(
                        columnNames = {"company_oid", "event_type", "language_tag", "channel_name", "revision"}))
public class NoticeTemplateEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    @Column(name = "company_oid", length = 50, nullable = false)
    protected String company;

    @Column(name = "event_type", length = 40, nullable = false)
    protected String eventType;

    @Column(name = "language_tag", length = 16, nullable = false)
    protected String language;

    @Column(name = "channel_name", length = 16, nullable = false)
    protected String channel;

    @Column(name = "revision", nullable = false)
    protected int revision;

    @Column(name = "title", length = 250, nullable = false)
    protected String title;

    @Column(name = "body", length = 2000, nullable = false)
    protected String body;

    protected NoticeTemplateEntity() {}
}
