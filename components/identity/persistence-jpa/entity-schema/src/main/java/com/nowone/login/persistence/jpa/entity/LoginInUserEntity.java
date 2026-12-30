/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 11:45:01
 */

package com.nowone.login.persistence.jpa.entity;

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
@Table(name = "now_login_in_user", schema = "public_schema")
@DynamicUpdate
public class LoginInUserEntity extends AbstractEntity {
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
    @Size(min = 1, max = 50)
    @Column(name = "user_oid", length = 50, nullable = false)
    private String userOid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "client_oid", length = 50, nullable = false)
    private String clientOid;

    @Size(min = 1, max = 60)
    @Column(name = "login_ip", length = 60, nullable = true)
    private String loginIp;

    @Size(min = 1, max = 20)
    @Column(name = "auth_method", length = 20, nullable = true)
    private String authMethod;

    @Size(min = 1, max = 20)
    @Column(name = "login_device", length = 20, nullable = true)
    private String loginDevice;

    @Size(min = 1, max = 100)
    @Column(name = "once_id", length = 100, nullable = true)
    private String onceId;

    @Size(min = 1, max = 100)
    @Column(name = "session_id", length = 100, nullable = true)
    private String sessionId;

    @Size(min = 1, max = 100)
    @Column(name = "device_id", length = 100, nullable = true)
    private String deviceId;

    @Size(min = 1, max = 250)
    @Column(name = "bws_enc_value", length = 250, nullable = true)
    private String bwsEncValue;

    @Size(min = 1, max = 1000)
    @Column(name = "login_param", length = 1000, nullable = true)
    private String loginParam;

    @Size(min = 1, max = 1)
    @Column(name = "expired_yn", length = 1, nullable = true)
    private String expiredYn;

    @Column(name = "expired_time")
    private Long expiredTime;

    @Size(min = 0, max = 250)
    @Column(name = "expired_cause", length = 250, nullable = true)
    private String expiredCause;

    @Column(name = "start_time")
    private Long startTime;

    @Column(name = "next_age")
    private Integer nextAge;

    @Column(name = "next_expired_time")
    private Long nextExpiredTime;

    @Column(name = "max_expired_time")
    private Long maxExpiredTime;

    @Column(name = "last_conn_time")
    private Long lastConnTime;

    @Size(min = 1, max = 250)
    @Column(name = "first_str", length = 250, nullable = true)
    private String firstStr;

    @Size(min = 1, max = 250)
    @Column(name = "second_str", length = 250, nullable = true)
    private String secondStr;

    @Size(min = 1, max = 250)
    @Column(name = "third_str", length = 250, nullable = true)
    private String thirdStr;

    @Size(min = 1, max = 250)
    @Column(name = "fourth_str", length = 250, nullable = true)
    private String fourthStr;

    @Size(min = 1, max = 250)
    @Column(name = "fifth_str", length = 250, nullable = true)
    private String fifthStr;

    @Size(min = 1, max = 2000)
    @Column(name = "custom_info", length = 2000, nullable = true)
    private String customInfo;
}
