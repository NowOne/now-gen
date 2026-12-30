/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-01 13:05:07
 */

package com.nowone.am.persistence.jpa.entity;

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
@Table(name = "now_am_role")
@DynamicUpdate
public class AmRoleEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @Size(min = 0, max = 50)
    @Column(name = "group_oid", length = 50, nullable = true)
    private String groupOid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "role_id", length = 50, nullable = false)
    private String roleId;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "role_name", length = 100, nullable = false)
    private String roleName;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "role_cate", length = 20, nullable = false)
    private String roleCate;

    @Size(min = 1, max = 1)
    @Column(name = "delegate_yn", length = 1, nullable = true)
    private String delegateYn;

    @Size(min = 0, max = 250)
    @Column(name = "role_note", length = 250, nullable = true)
    private String roleNote;

    @Column(name = "security_level")
    private Integer securityLevel;
}
