/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:49
 */

package com.nowone.cms.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@EqualsAndHashCode(
        of = {"oid"},
        callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
        name = "now_cms_cnt_rev",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uq_now_cms_cnt_rev_cnt_oid_version_no",
                        columnNames = {"cnt_oid", "version_no"}),
        indexes = {@Index(name = "idx_now_cms_cnt_rev_cnt_insert_time", columnList = "cnt_oid, insert_time")})
@DynamicUpdate
public class CmsContentRevisionEntity extends AbstractEntity {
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
    @Column(name = "version_no", nullable = false)
    private Integer versionNo;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "cnt_title", length = 250, nullable = false)
    private String cntTitle;

    @Size(min = 0, max = 1000)
    @Column(name = "cnt_summary", length = 1000, nullable = true)
    private String cntSummary;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "body_format", length = 20, nullable = false)
    private String bodyFormat;

    @NotNull
    @Column(name = "cnt_body", nullable = false, length = Integer.MAX_VALUE)
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String cntBody;

    @Column(name = "meta_json", nullable = true, length = Integer.MAX_VALUE)
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String metaJson;

    @Size(min = 0, max = 250)
    @Column(name = "seo_title", length = 250, nullable = true)
    private String seoTitle;

    @Size(min = 0, max = 500)
    @Column(name = "seo_description", length = 500, nullable = true)
    private String seoDescription;

    @Size(min = 0, max = 1000)
    @Column(name = "canonical_url", length = 1000, nullable = true)
    private String canonicalUrl;

    @Size(min = 0, max = 120)
    @Column(name = "robots", length = 120, nullable = true)
    private String robots;

    @Size(min = 0, max = 50)
    @Column(name = "og_image_media_oid", length = 50, nullable = true)
    private String ogImageMediaOid;

    @Size(min = 0, max = 500)
    @Column(name = "change_note", length = 500, nullable = true)
    private String changeNote;
}
