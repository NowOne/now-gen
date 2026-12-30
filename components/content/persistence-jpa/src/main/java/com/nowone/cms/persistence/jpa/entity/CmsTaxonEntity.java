/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:50
 */

package com.nowone.cms.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractTreeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
        name = "now_cms_taxon",
        indexes = {
            @Index(name = "idx_now_cms_taxon_type_slug", columnList = "taxon_type,taxon_slug"),
            @Index(name = "idx_now_cms_taxon_parent", columnList = "parent_oid"),
            @Index(name = "idx_now_cms_taxon_parent_sort", columnList = "parent_oid,sort_order"),
            @Index(name = "idx_now_cms_taxon_status", columnList = "item_status")
        })
@DynamicUpdate
public class CmsTaxonEntity extends AbstractTreeEntity {
    private static final long serialVersionUID = 1L;

    @Size(min = 0, max = 30)
    @Column(name = "taxon_type", length = 30, nullable = true)
    private String taxonType;

    @Size(min = 0, max = 60)
    @Column(name = "taxon_code", length = 60, nullable = true)
    private String taxonCode;

    @Size(min = 0, max = 250)
    @Column(name = "taxon_name", length = 250, nullable = true)
    private String taxonName;

    @Size(min = 0, max = 250)
    @Column(name = "taxon_slug", length = 250, nullable = true)
    private String taxonSlug;
}
