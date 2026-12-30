/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-09 10:48:32
 */

package com.nowone.am.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEditEntity;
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
@Table(name = "now_am_entity_hash")
@DynamicUpdate
public class AmEntityHashEntity extends AbstractEditEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 30)
    @Column(name = "entity_type", length = 30, nullable = false)
    private String entityType;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "entity_title", length = 250, nullable = false)
    private String entityTitle;

    @Size(min = 0, max = 50)
    @Column(name = "perm_hash_oid", length = 50, nullable = true)
    private String permHashOid;
}
