/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-06 10:08:56
 */

package com.nowone.flm.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractTreeEntity;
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
@Table(name = "now_flm_file_folder")
@DynamicUpdate
public class FlmFileFolderEntity extends AbstractTreeEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "folder_name", length = 250, nullable = false)
    private String folderName;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "folder_type", length = 50, nullable = false)
    private String folderType;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "owner_oid", length = 20, nullable = false)
    private String ownerOid;

    @Size(min = 1, max = 500)
    @Column(name = "folder_note", length = 500, nullable = true)
    private String folderNote;
}
