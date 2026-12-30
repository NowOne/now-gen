/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:57
 */

package com.nowone.cms.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@EqualsAndHashCode(
        of = {"oid"},
        callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "now_cms_content_review")
@DynamicUpdate
public class CmsContentReviewEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "cnt_oid", length = 50, nullable = false)
    private String cntOid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "review_type", length = 20, nullable = false)
    private String reviewType;

    @Size(min = 0, max = 50)
    @Column(name = "reviewer_oid", length = 50, nullable = true)
    private String reviewerOid;

    @Size(min = 0, max = 2000)
    @Column(name = "feedback", length = 2000, nullable = true)
    private String feedback;

    @Size(min = 0, max = 20)
    @Column(name = "from_status", length = 20, nullable = true)
    private String fromStatus;

    @Size(min = 0, max = 20)
    @Column(name = "to_status", length = 20, nullable = true)
    private String toStatus;
}
