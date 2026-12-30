/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:03:40
 */

package com.nowone.hr.persistence.jpa.entity;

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
        name = "now_hr_group",
        indexes = {@Index(name = "idx_now_hr_group_parent_oid", columnList = "parent_oid")})
@DynamicUpdate
public class HrGroupEntity extends AbstractTreeEntity {
    private static final long serialVersionUID = 1L;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "group_type", length = 20, nullable = false)
    private String groupType;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "group_id", length = 50, nullable = false)
    private String groupId;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "group_name", length = 100, nullable = false)
    private String groupName;

    @Size(min = 0, max = 50)
    @Column(name = "owner_oid", length = 50, nullable = true)
    private String ownerOid;

    @Size(min = 0, max = 250)
    @Column(name = "group_note", length = 250, nullable = true)
    private String groupNote;

    @Size(min = 1, max = 1)
    @Column(name = "sync_yn", length = 1, nullable = true)
    private String syncYn;

    @Size(min = 0, max = 20)
    @Column(name = "sync_source", length = 20, nullable = true)
    private String syncSource;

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
