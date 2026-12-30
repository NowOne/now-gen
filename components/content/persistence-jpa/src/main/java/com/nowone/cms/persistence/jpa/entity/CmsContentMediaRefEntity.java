/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:37
 */

package com.nowone.cms.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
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
@Table(
        name = "now_cms_cnt_media_ref",
        indexes = {
            @Index(name = "idx_now_cms_cnt_media_ref_rev_sort", columnList = "cnt_oid,rev_oid,sort_order"),
            @Index(name = "idx_now_cms_cnt_media_ref_media", columnList = "media_oid"),
            @Index(name = "idx_now_cms_cnt_media_ref_field", columnList = "field_key")
        })
@DynamicUpdate
public class CmsContentMediaRefEntity extends AbstractEntity {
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
    @Size(min = 1, max = 50)
    @Column(name = "rev_oid", length = 50, nullable = false)
    private String revOid;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "field_key", length = 100, nullable = false)
    private String fieldKey;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "media_oid", length = 50, nullable = false)
    private String mediaOid;

    @Column(name = "sort_order")
    private Long sortOrder;
}
