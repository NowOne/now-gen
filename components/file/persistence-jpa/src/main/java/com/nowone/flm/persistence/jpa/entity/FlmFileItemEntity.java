/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:02:25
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
@Table(name = "now_flm_file_item")
@DynamicUpdate
public class FlmFileItemEntity extends AbstractEntity {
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
    @Column(name = "version_no", nullable = false)
    private Integer versionNo;

    @NotNull
    @Size(min = 1, max = 500)
    @Column(name = "item_name", length = 500, nullable = false)
    private String itemName;

    @Size(min = 1, max = 50)
    @Column(name = "item_ext", length = 50, nullable = true)
    private String itemExt;

    @Size(min = 1, max = 255)
    @Column(name = "content_type", length = 255, nullable = true)
    private String contentType;

    @Column(name = "file_size")
    private Long fileSize;

    @Size(min = 1, max = 64)
    @Column(name = "file_hash", length = 64, nullable = true)
    private String fileHash;

    @Size(max = 1000)
    @Column(name = "thumbnail_path", length = 1000, nullable = true)
    private String thumbnailPath;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "source_type", length = 20, nullable = false)
    private String sourceType;

    @Size(max = 500)
    @Column(name = "source_id", length = 500, nullable = true)
    private String sourceId;

    @Size(max = 500)
    @Column(name = "source_version", length = 500, nullable = true)
    private String sourceVersion;

    @Size(max = 1000)
    @Column(name = "source_uri", length = 1000, nullable = true)
    private String sourceUri;

    /** 소드 변경 시간 */
    @Column(name = "source_modified_time")
    protected Long sourceModifiedTime;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "storage_type", length = 20, nullable = false)
    private String storageType;

    @Size(min = 1, max = 255)
    @Column(name = "storage_bucket", length = 255, nullable = true)
    private String storageBucket;

    @NotNull
    @Size(min = 1, max = 1000)
    @Column(name = "storage_key", length = 1000, nullable = false)
    private String storageKey;

    @Column(name = "text_content", length = Integer.MAX_VALUE)
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String textContent;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "upload_status", length = 20, nullable = false)
    private String uploadStatus;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "scan_status", length = 20, nullable = false)
    private String scanStatus;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "parse_status", length = 20, nullable = false)
    private String parseStatus;

    @Column(name = "image_width")
    private Integer imageWidth;

    @Column(name = "image_height")
    private Integer imageHeight;

    @Column(name = "video_duration")
    private Long videoDuration;

    @Column(name = "page_count")
    private Integer pageCount;
}
