/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:09
 */

package com.nowone.ct.persistence.jpa.entity;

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
@Table(name = "now_ct_client", schema = "public_schema")
@DynamicUpdate
public class CtClientEntity extends AbstractEntity {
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
    @Column(name = "group_oid", length = 50, nullable = false)
    private String groupOid;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "client_id", length = 250, nullable = false)
    private String clientId;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "client_secret", length = 250, nullable = false)
    private String clientSecret;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "client_name", length = 250, nullable = false)
    private String clientName;

    @Size(min = 1, max = 250)
    @Column(name = "client_app", length = 250, nullable = true)
    private String clientApp;

    @Size(min = 1, max = 250)
    @Column(name = "client_type", length = 250, nullable = true)
    private String clientType;

    @Size(min = 1, max = 250)
    @Column(name = "grant_types", length = 250, nullable = true)
    private String grantTypes;

    @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "check_uri_yn", length = 1, nullable = false)
    private String checkUriYn;

    @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "check_ip_yn", length = 1, nullable = false)
    private String checkIpYn;

    @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "check_user_yn", length = 1, nullable = false)
    private String checkUserYn;

    @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "two_factor_yn", length = 1, nullable = false)
    private String twoFactorYn;

    @Column(name = "client_valid_time")
    private Long clientValidTime;

    @Column(name = "max_login_count")
    private Integer maxLoginCount;

    @Column(name = "next_age")
    private Integer nextAge;

    @Column(name = "max_age")
    private Integer maxAge;

    @Column(name = "start_time")
    private Long startTime;

    @Column(name = "end_time")
    private Long endTime;

    @Column(name = "sort_order")
    private Long sortOrder;

    @Size(min = 1, max = 1)
    @Column(name = "eam_yn", length = 1, nullable = true)
    private String eamYn;

    @Size(min = 1, max = 250)
    @Column(name = "http_link", length = 250, nullable = true)
    private String httpLink;

    @Size(min = 1, max = 100)
    @Column(name = "custom_type", length = 100, nullable = true)
    private String customType;

    @Size(min = 1, max = 250)
    @Column(name = "first_str", length = 250, nullable = true)
    private String firstStr;

    @Size(min = 1, max = 250)
    @Column(name = "second_str", length = 250, nullable = true)
    private String secondStr;

    @Size(min = 1, max = 100)
    @Column(name = "third_str", length = 100, nullable = true)
    private String thirdStr;

    @Size(min = 1, max = 100)
    @Column(name = "fourth_str", length = 100, nullable = true)
    private String fourthStr;

    @Size(min = 1, max = 50)
    @Column(name = "fifth_str", length = 50, nullable = true)
    private String fifthStr;

    @Size(min = 1, max = 50)
    @Column(name = "sixth_str", length = 50, nullable = true)
    private String sixthStr;
}
