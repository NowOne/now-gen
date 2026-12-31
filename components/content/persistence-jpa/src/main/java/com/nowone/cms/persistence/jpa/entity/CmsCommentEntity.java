package com.nowone.cms.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
        name = "now_cms_comment",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uq_now_cms_comment_cnt_oid",
                        columnNames = {"cnt_oid", "oid"}),
        indexes = @Index(name = "idx_now_cms_comment_cnt_time", columnList = "cnt_oid, insert_time, oid"))
public class CmsCommentEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @Column(name = "cnt_oid", length = 50, nullable = false, updatable = false)
    private String cntOid;

    @Column(name = "parent_oid", length = 50, updatable = false)
    private String parentOid;

    @Column(name = "body", length = 2000, nullable = false)
    private String body;
}
