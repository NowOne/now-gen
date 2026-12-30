/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-05 13:53:51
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
@Table(name = "now_am_perm")
@DynamicUpdate
public class AmPermEntity extends AbstractEntity {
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
    @Column(name = "client_oid", length = 50, nullable = false)
    private String clientOid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "res_type", length = 20, nullable = false)
    private String resType;

    @NotNull
    @Size(min = 0, max = 20)
    @Column(name = "perm_action", length = 20, nullable = false)
    private String permAction;

    @NotNull
    @Size(min = 0, max = 20)
    @Column(name = "perm_scope", length = 20, nullable = false)
    private String permScope;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "perm_name", length = 100, nullable = false)
    private String permName;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "perm_code", length = 100, nullable = false)
    private String permCode;

    @Size(min = 0, max = 250)
    @Column(name = "perm_note", length = 250, nullable = true)
    private String permNote;

    @Size(min = 0, max = 50)
    @Column(name = "ext_id", length = 50, nullable = true)
    private String extId;

    @Size(min = 0, max = 250)
    @Column(name = "first_str", length = 250, nullable = true)
    private String firstStr;

    @Size(min = 0, max = 250)
    @Column(name = "second_str", length = 250, nullable = true)
    private String secondStr;

    @Size(min = 0, max = 250)
    @Column(name = "third_str", length = 250, nullable = true)
    private String thirdStr;
}
