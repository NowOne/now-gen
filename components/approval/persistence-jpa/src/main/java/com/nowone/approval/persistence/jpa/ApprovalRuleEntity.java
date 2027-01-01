package com.nowone.approval.persistence.jpa;

import jakarta.persistence.*;

@Entity
@Table(name = "now_approval_rule", uniqueConstraints = @UniqueConstraint(columnNames = {"action_name", "revision_no"}))
public class ApprovalRuleEntity {
    @Id
    @Column(name = "oid", length = 50)
    protected String oid;

    @Column(name = "action_name", length = 80, nullable = false)
    protected String action;

    @Column(name = "revision_no", nullable = false)
    protected long number;

    @Column(name = "base_version", length = 80, nullable = false)
    protected String baseVersion;

    @Lob
    @Column(name = "rule_value")
    protected String rule;

    @Column(name = "changed_by", length = 50, nullable = false)
    protected String editor;

    @Column(name = "changed_at", nullable = false)
    protected long changedAt;
}
