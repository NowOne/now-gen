/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-04 18:27:07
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
@Table(name = "now_share_ip_filter")
@DynamicUpdate
public class ShareIpFilterEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @Size(min = 0, max = 50)
    @Column(name = "entity_oid", length = 50, nullable = true)
    private String entityOid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "entity_type", length = 20, nullable = false)
    private String entityType;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "ip_title", length = 250, nullable = false)
    private String ipTitle;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "ip_value", length = 100, nullable = false)
    private String ipValue;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "ip_type", length = 20, nullable = false)
    private String ipType;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "access_type", length = 20, nullable = false)
    private String accessType;
}
