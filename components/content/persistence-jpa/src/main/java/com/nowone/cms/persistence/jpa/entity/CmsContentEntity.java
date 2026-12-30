/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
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
        name = "now_cms_cnt",
        indexes = {
            @Index(name = "idx_now_cms_cnt_type_status_update_time", columnList = "cnt_type, cnt_status, update_time"),
            @Index(name = "idx_now_cms_cnt_status_update_time", columnList = "cnt_status, update_time"),
            @Index(name = "idx_now_cms_cnt_owner_update_time", columnList = "owner_user_oid, update_time"),
            @Index(name = "idx_now_cms_cnt_title", columnList = "cnt_title")
        })
@DynamicUpdate
public class CmsContentEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @Size(min = 0, max = 50)
    @Column(name = "draft_rev_oid", length = 50, nullable = true)
    private String draftRevOid;

    @Size(min = 0, max = 50)
    @Column(name = "live_rev_oid", length = 50, nullable = true)
    private String liveRevOid;

    @NotNull
    @Size(min = 1, max = 30)
    @Column(name = "cnt_type", length = 30, nullable = false)
    private String cntType;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "cnt_status", length = 20, nullable = false)
    private String cntStatus;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "cnt_title", length = 250, nullable = false)
    private String cntTitle;

    @Size(min = 0, max = 1000)
    @Column(name = "cnt_summary", length = 1000, nullable = true)
    private String cntSummary;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "owner_user_oid", length = 50, nullable = false)
    private String ownerUserOid;
}
