/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-30 22:53:59
 */

package com.nowone.share.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractTreeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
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
        name = "now_share_group",
        indexes = {@Index(name = "idx_now_share_group_parent_oid", columnList = "parent_oid")})
@DynamicUpdate
public class ShareGroupEntity extends AbstractTreeEntity {
    @Column(name = "deletion_id", length = 36)
    private String deletionId;

    @Column(name = "prior_status", length = 20)
    private String priorStatus;

    private static final long serialVersionUID = 1L;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "group_type", length = 50, nullable = false)
    private String groupType;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "group_name", length = 100, nullable = false)
    private String groupName;

    @Size(min = 1, max = 50)
    @Column(name = "group_id", length = 50, nullable = true)
    private String groupId;

    @Size(min = 0, max = 250)
    @Column(name = "group_note", length = 250, nullable = true)
    private String groupNote;

    @Column(name = "sort_order")
    private Long sortOrder;

    @Size(min = 0, max = 250)
    @Column(name = "first_str", length = 250, nullable = true)
    private String firstStr;

    @Size(min = 0, max = 250)
    @Column(name = "second_str", length = 250, nullable = true)
    private String secondStr;

    @Size(min = 0, max = 250)
    @Column(name = "third_str", length = 250, nullable = true)
    private String thirdStr;
}
