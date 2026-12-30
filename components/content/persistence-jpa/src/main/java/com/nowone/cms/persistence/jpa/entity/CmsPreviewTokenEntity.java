/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:27
 */

package com.nowone.cms.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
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
@Table(
        name = "now_cms_preview_token",
        indexes = {
            @Index(name = "uq_now_cms_preview_token_hash", columnList = "token_hash", unique = true),
            @Index(
                    name = "idx_now_cms_preview_token_scope_active",
                    columnList = "cnt_oid,cnt_locale,cnt_path,item_status"),
            @Index(name = "idx_now_cms_preview_token_expire_time", columnList = "expire_time"),
            @Index(name = "idx_now_cms_preview_token_status_update_time", columnList = "item_status,update_time")
        })
@DynamicUpdate
public class CmsPreviewTokenEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "cnt_oid", length = 50, nullable = false)
    private String cntOid;

    @NotNull
    @Size(min = 1, max = 10)
    @Column(name = "cnt_locale", length = 10, nullable = false)
    private String cntLocale;

    @NotNull
    @Size(min = 1, max = 300)
    @Column(name = "cnt_path", length = 300, nullable = false)
    private String cntPath;

    @NotNull
    @Size(min = 1, max = 128)
    @Column(name = "token_hash", length = 128, nullable = false)
    private String tokenHash;

    @NotNull
    @Column(name = "expire_time")
    private Long expireTime;
}
