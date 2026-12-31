/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:21:53
 */

package com.nowone.cms.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractTreeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
        name = "now_cms_board",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uq_now_cms_board_type_slug",
                        columnNames = {"board_type", "board_slug"}),
        indexes = {
            @Index(name = "idx_now_cms_board_parent", columnList = "parent_oid"),
            @Index(name = "idx_now_cms_board_status", columnList = "item_status"),
            @Index(name = "idx_now_cms_board_default", columnList = "default_yn"),
            @Index(name = "idx_now_cms_board_owner", columnList = "owner_user_oid")
        })
@DynamicUpdate
public class CmsBoardEntity extends AbstractTreeEntity {
    private static final long serialVersionUID = 1L;

    @Size(min = 0, max = 30)
    @Column(name = "board_type", length = 30, nullable = true)
    private String boardType;

    @Column(name = "dept_oid", length = 50)
    private String deptOid;

    @Column(name = "write_yn", length = 1)
    private String writeYn;

    @Column(name = "comment_yn", length = 1)
    private String commentYn;

    @Size(min = 0, max = 60)
    @Column(name = "board_code", length = 60, nullable = true)
    private String boardCode;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "board_name", length = 250, nullable = false)
    private String boardName;

    @Size(min = 0, max = 250)
    @Column(name = "board_slug", length = 250, nullable = true)
    private String boardSlug;

    @Size(min = 0, max = 1000)
    @Column(name = "board_desc", length = 1000, nullable = true)
    private String boardDesc;

    @Size(min = 0, max = 50)
    @Column(name = "owner_user_oid", length = 50, nullable = true)
    private String ownerUserOid;

    @Size(min = 0, max = 1)
    @Column(name = "default_yn", length = 1, nullable = true)
    private String defaultYn;
}
