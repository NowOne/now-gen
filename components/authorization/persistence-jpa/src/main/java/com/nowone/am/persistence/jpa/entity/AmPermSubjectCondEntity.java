/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:53
 */

package com.nowone.am.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractInsertEntity;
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
@Table(name = "now_am_perm_subject_cond")
@DynamicUpdate
public class AmPermSubjectCondEntity extends AbstractInsertEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "perm_subject_oid", length = 50, nullable = false)
    private String permSubjectOid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "cond_type", length = 20, nullable = false)
    private String condType;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "cond_oid", length = 50, nullable = false)
    private String condOid;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "cond_name", length = 100, nullable = false)
    private String condName;
}
