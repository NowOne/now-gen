/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 13:09:56
 */

package com.nowone.login.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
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

@Getter
@Setter
@EqualsAndHashCode(
        of = {"oid"},
        callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
        name = "now_login_alk",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "uk_now_login_alk_type_site_id",
                    columnNames = {"alk_type", "alk_site", "alk_id"})
        },
        schema = "public_schema")
@DynamicUpdate
public class LoginAlkEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "comp_oid", length = 50, nullable = false)
    private String compOid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "alk_type", length = 20, nullable = false)
    private String alkType;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "alk_site", length = 20, nullable = false)
    private String alkSite;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "alk_id", length = 250, nullable = false)
    private String alkId;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "user_oid", length = 50, nullable = false)
    private String userOid;

    @Size(min = 0, max = 50)
    @Column(name = "user_id", length = 50, nullable = true)
    private String userId;

    @Size(min = 0, max = 250)
    @Column(name = "alk_note", length = 250, nullable = true)
    private String alkNote;

    @Size(min = 0, max = 250)
    @Column(name = "first_str", length = 250, nullable = true)
    private String firstStr;

    @Size(min = 0, max = 250)
    @Column(name = "second_str", length = 250, nullable = true)
    private String secondStr;

    @Size(min = 0, max = 250)
    @Column(name = "third_str", length = 250, nullable = true)
    private String thirdStr;

    @Size(min = 0, max = 250)
    @Column(name = "fourth_str", length = 250, nullable = true)
    private String fourthStr;

    @Size(min = 0, max = 250)
    @Column(name = "fifth_str", length = 250, nullable = true)
    private String fifthStr;

    @Size(min = 0, max = 2000)
    @Column(name = "custom_info", length = 2000, nullable = true)
    private String customInfo;
}
