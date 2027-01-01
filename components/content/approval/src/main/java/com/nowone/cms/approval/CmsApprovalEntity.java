package com.nowone.cms.approval;

import jakarta.persistence.*;

@Entity
@Table(
        name = "now_cms_approval",
        indexes = @Index(columnList = "cnt_oid"),
        uniqueConstraints = @UniqueConstraint(columnNames = "active_cnt_oid"))
public class CmsApprovalEntity {
    @Id
    @Column(name = "request_oid", length = 50)
    String oid;

    @Column(name = "cnt_oid", length = 50, nullable = false)
    String content;

    @Column(name = "active_cnt_oid", length = 50)
    String active;

    @Column(name = "rev_oid", length = 50, nullable = false)
    String revision;

    @Column(name = "event_oid", length = 50)
    String event;

    @Column(name = "scheduled_time")
    Long time;

    @Column(name = "submit_review_oid", length = 50)
    String submission;

    @Column(name = "decision_review_oid", length = 50)
    String decision;
}
