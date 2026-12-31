/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-09-06 10:59:13
 */

package com.nowone.flm.persistence.jpa.entity;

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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@EqualsAndHashCode(
        of = {"oid"},
        callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "now_flm_file_asset")
@DynamicUpdate
public class FlmFileAssetEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "file_oid", length = 50, nullable = false)
    private String fileOid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "file_item_oid", length = 50, nullable = false)
    private String fileItemOid;

    @NotNull
    @Size(min = 1, max = 30)
    @Column(name = "asset_type", length = 30, nullable = false)
    private String assetType;

    @NotNull
    @Size(min = 1, max = 255)
    @Column(name = "asset_option", length = 255, nullable = false)
    private String assetOption;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "asset_status", length = 20, nullable = false)
    private String assetStatus;

    @Column(name = "page_no")
    private Integer pageNo;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "storage_type", length = 20, nullable = false)
    private String storageType;

    @Size(min = 1, max = 255)
    @Column(name = "storage_bucket", length = 255, nullable = true)
    private String storageBucket;

    @Size(min = 1, max = 1000)
    @Column(name = "storage_key", length = 1000, nullable = true)
    private String storageKey;

    @Size(min = 1, max = 255)
    @Column(name = "content_type", length = 255, nullable = true)
    private String contentType;

    @Column(name = "content_size")
    private Long contentSize;

    @Column(name = "content_text", length = Integer.MAX_VALUE)
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String contentText;

    @Column(name = "image_width")
    private Integer imageWidth;

    @Column(name = "image_height")
    private Integer imageHeight;

    @Size(min = 1, max = 20)
    @Column(name = "lang_code", length = 20, nullable = true)
    private String langCode;

    @Size(min = 1, max = 2000)
    @Column(name = "error_msg", length = 2000, nullable = true)
    private String errorMsg;
}
