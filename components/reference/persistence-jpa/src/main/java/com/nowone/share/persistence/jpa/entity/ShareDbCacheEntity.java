/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-12 12:17:19
 */

package com.nowone.share.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractSolidCacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "now_share_db_cache",
        indexes = {
            @Index(name = "idx_share_db_cache_expires", columnList = "expires_at"),
            @Index(name = "idx_share_db_cache_key_hash", columnList = "key_hash")
        },
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "uk_share_db_cache_key",
                    columnNames = {"cache_key"})
        })
@DynamicUpdate
public class ShareDbCacheEntity extends AbstractSolidCacheEntity {
    private static final long serialVersionUID = 1L;

    public ShareDbCacheEntity(byte[] id, Long keyHash, byte[] key, byte[] value, Long ttlMillis, String group) {
        super(id, keyHash, key, value, ttlMillis, group);
    }
}
