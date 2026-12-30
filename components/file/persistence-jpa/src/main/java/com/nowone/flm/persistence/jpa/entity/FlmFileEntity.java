/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:31:42
 */

package com.nowone.flm.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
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
@Table(name = "now_flm_file")
@DynamicUpdate
public class FlmFileEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "folder_oid", length = 50, nullable = false)
    private String folderOid;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "file_name", length = 250, nullable = false)
    private String fileName;

    @Size(min = 1, max = 10)
    @Column(name = "file_ext", length = 10, nullable = true)
    private String fileExt;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "file_type", length = 20, nullable = false)
    private String fileType;

    @Size(min = 1, max = 250)
    @Column(name = "content_type", length = 250, nullable = true)
    private String contentType;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "current_item_oid", length = 50, nullable = false)
    private String currentItemOid;

    /**
     * 현재 대표 파일 버전.
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_item_oid", referencedColumnName = "oid", insertable = false, updatable = false)
    private FlmFileItemEntity currentItem;

    @Column(name = "current_version_no")
    private Integer currentVersionNo;

    @Column(name = "file_size")
    private Long fileSize;

    @Size(max = 1000)
    @Column(name = "thumbnail_path", length = 1000, nullable = true)
    private String thumbnailPath;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "file_status", length = 20, nullable = false)
    private String fileStatus;

    @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "lock_yn", length = 1, nullable = false)
    private String lockYn;

    @Size(min = 1, max = 50)
    @Column(name = "lock_user_oid", length = 50, nullable = true)
    private String lockUserOid;

    @Column(name = "lock_time")
    private Long lockTime;

    @Size(max = 2000)
    @Column(name = "file_desc", length = 2000, nullable = true)
    private String fileDesc;

    @Size(max = 2000)
    @Column(name = "tag_text", length = 2000, nullable = true)
    private String tagText;

    @Column(name = "down_count")
    private Long downCount;
}
