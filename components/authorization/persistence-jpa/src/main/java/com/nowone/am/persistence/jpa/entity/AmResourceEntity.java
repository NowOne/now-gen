/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:45:55
 */

package com.nowone.am.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractTreeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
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
@Table(name = "now_am_resource")
@DynamicUpdate
public class AmResourceEntity extends AbstractTreeEntity {
    private static final long serialVersionUID = 1L;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "client_oid", length = 50, nullable = false)
    private String clientOid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "res_type", length = 20, nullable = false)
    private String resType;

    @NotNull
    @Size(min = 0, max = 50)
    @Column(name = "res_id", length = 50, nullable = false)
    private String resId;

    @Size(min = 0, max = 50)
    @Column(name = "owner_user_oid", length = 50, nullable = true)
    private String ownerUserOid;

    @Size(min = 0, max = 50)
    @Column(name = "owner_group_oid", length = 50, nullable = true)
    private String ownerGroupOid;

    @Size(min = 0, max = 50)
    @Column(name = "perm_hash_oid", length = 50, nullable = true)
    private String permHashOid;

    @Size(min = 0, max = 100)
    @Column(name = "res_name", length = 100, nullable = true)
    private String resName;

    @Size(min = 0, max = 250)
    @Column(name = "res_url", length = 250, nullable = true)
    private String resUrl;

    @Size(min = 0, max = 50)
    @Column(name = "res_icon", length = 50, nullable = true)
    private String resIcon;

    @Size(min = 0, max = 50)
    @Column(name = "res_i18n", length = 50, nullable = true)
    private String resI18n;
}
