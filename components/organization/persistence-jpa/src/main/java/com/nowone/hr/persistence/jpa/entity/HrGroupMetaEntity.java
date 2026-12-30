/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:06:51
 */

package com.nowone.hr.persistence.jpa.entity;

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
@Table(name = "now_hr_group_meta")
@DynamicUpdate
public class HrGroupMetaEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "group_oid", length = 50, nullable = false)
    private String groupOid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "meta_type", length = 20, nullable = false)
    private String metaType;

    @NotNull
    @Size(min = 1, max = 4000)
    @Column(name = "meta_value", length = 4000, nullable = false)
    private String metaValue;

    @Size(min = 1, max = 50)
    @Column(name = "type_oid", length = 50, nullable = true)
    private String typeOid;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "meta_name", length = 250, nullable = false)
    private String metaName;
}
