/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 10:43:25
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
        name = "now_login_user_info",
        schema = "public_schema",
        uniqueConstraints = @UniqueConstraint(name = "uk_login_user_user_id", columnNames = "user_id"))
@DynamicUpdate
public class LoginUserInfoEntity extends AbstractEntity {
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
    @Size(min = 1, max = 200)
    @Column(name = "user_id", length = 50, nullable = false)
    private String userId;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "pass_word", length = 250, nullable = false)
    private String password;

    @Size(min = 0, max = 100)
    @Column(name = "password_salt", length = 100, nullable = true)
    private String passwordSalt;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "login_status", length = 20, nullable = false)
    private String loginStatus;

    @Size(min = 1, max = 250)
    @Column(name = "login_enc_value", length = 250, nullable = true)
    private String loginEncValue;

    @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "two_factor_yn", length = 1, nullable = false)
    private String twoFactorYn;

    @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "locked_yn", length = 1, nullable = false)
    private String lockedYn;

    @Column(name = "hr_access_yn", length = 1)
    private String hrAccessYn;

    @Column(name = "hr_linked_yn", length = 1)
    private String hrLinkedYn;

    @Column(name = "locked_time")
    private Long lockedTime;

    @Column(name = "pass_fail_count")
    private Integer passFailCount;

    @Column(name = "pass_fail_time")
    private Long passFailTime;

    @Column(name = "pass_changed_time")
    private Long passChangedTime;

    @Column(name = "last_login_time")
    private Long lastLoginTime;

    @Column(name = "pre_login_time")
    private Long preLoginTime;

    @Column(name = "logged_count")
    private Integer loggedCount;

    @Column(name = "login_start_time")
    private Long loginStartTime;

    @Column(name = "login_end_time")
    private Long loginEndTime;
}
