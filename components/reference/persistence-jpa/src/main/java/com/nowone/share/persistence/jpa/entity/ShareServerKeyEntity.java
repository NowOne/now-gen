/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:27:28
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
@Table(name = "now_share_server_key")
@DynamicUpdate
public class ShareServerKeyEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "key_type", length = 20, nullable = false)
    private String keyType;

    @NotNull
    @Size(min = 1, max = 2000)
    @Column(name = "public_key", length = 2000, nullable = false)
    private String publicKey;

    @NotNull
    @Size(min = 1, max = 4000)
    @Column(name = "private_key", length = 4000, nullable = false)
    private String privateKey;

    @Column(name = "key_version")
    private Integer keyVersion;

    @Size(min = 1, max = 1)
    @Column(name = "expired", length = 1, nullable = true)
    private String expired;

    @Column(name = "expired_time")
    private Long expiredTime;
}
