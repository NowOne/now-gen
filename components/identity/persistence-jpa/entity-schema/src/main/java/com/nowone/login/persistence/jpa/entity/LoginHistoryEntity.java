/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-30 11:49:21
 */

package com.nowone.login.persistence.jpa.entity;

import com.nowone.cm.constant.CmConst;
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
@Table(name = "now_login_history", schema = "public_schema")
@DynamicUpdate
public class LoginHistoryEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @Size(min = 1, max = 50)
    @Column(name = "comp_oid", length = 50, nullable = false)
    private String compOid;

    @Size(min = 1, max = 50)
    @Column(name = "user_oid", length = 50, nullable = true)
    private String userOid;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "user_id", length = 100, nullable = false)
    private String userId;

    @Size(min = 1, max = 250)
    @Column(name = "user_name", length = 250, nullable = true)
    private String userName;

    @Size(min = 1, max = 50)
    @Column(name = "client_oid", length = 50, nullable = true)
    private String clientOid;

    @Size(min = 1, max = 250)
    @Column(name = "client_id", length = 250, nullable = true)
    private String clientId;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "login_ip", length = 50, nullable = false)
    private String loginIp;

    @Size(min = 1, max = 250)
    @Column(name = "session_id", length = 250, nullable = true)
    private String sessionId;

    /** 성공여부 */
    @Column(name = "success_yn", length = 1)
    private String successYn = CmConst.YES;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "user_type", length = 50, nullable = false)
    private String userType;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "auth_type", length = 50, nullable = false)
    private String authType;

    @Size(min = 1, max = 2000)
    @Column(name = "message", length = 2000, nullable = true)
    private String message;

    @Size(min = 1, max = 250)
    @Column(name = "first_str", length = 250, nullable = true)
    private String firstStr;

    @Size(min = 1, max = 250)
    @Column(name = "second_str", length = 250, nullable = true)
    private String secondStr;

    @Size(min = 1, max = 2000)
    @Column(name = "custom_info", length = 2000, nullable = true)
    private String customInfo;
}
