/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-14 11:56:33
 */

package com.nowone.share.persistence.jpa.entity;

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
@Table(name = "now_share_auth_code")
@DynamicUpdate
public class ShareAuthCodeEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @Size(min = 1, max = 50)
    @Column(name = "user_oid", length = 50, nullable = true)
    private String userOid;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "user_id", length = 100, nullable = false)
    private String userId;

    @Size(min = 1, max = 50)
    @Column(name = "client_oid", length = 50, nullable = true)
    private String clientOid;

    @Size(min = 1, max = 250)
    @Column(name = "client_id", length = 250, nullable = true)
    private String clientId;

    @Size(min = 1, max = 100)
    @Column(name = "sid", length = 100, nullable = true)
    private String sid;

    @Size(min = 1, max = 2000)
    @Column(name = "query_string", length = 2000, nullable = true)
    private String queryString;

    @Size(min = 1, max = 4000)
    @Column(name = "custom_info", length = 4000, nullable = true)
    private String customInfo;

    @Size(min = 1, max = 1)
    @Column(name = "expired", length = 1, nullable = true)
    private String expired;

    @Column(name = "max_expired_time")
    private Long maxExpiredTime;

    @Column(name = "expired_time")
    private Long expiredTime;
}
