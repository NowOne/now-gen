/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:48
 */

package com.nowone.cms.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
        name = "now_cms_cnt_pub_evt",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uq_now_cms_cnt_pub_evt_cnt_oid_sched_key",
                        columnNames = {"cnt_oid", "sched_key"}),
        indexes = {
            @Index(name = "idx_now_cms_cnt_pub_evt_status_scheduled_time", columnList = "pub_status,scheduled_time"),
            @Index(
                    name = "idx_now_cms_cnt_pub_evt_cnt_status_scheduled_time",
                    columnList = "cnt_oid,pub_status,scheduled_time")
        })
@DynamicUpdate
public class CmsContentPubEventEntity extends AbstractEntity {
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
    @Size(min = 1, max = 50)
    @Column(name = "rev_oid", length = 50, nullable = false)
    private String revOid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "pub_status", length = 20, nullable = false)
    private String pubStatus;

    @Column(name = "scheduled_time")
    private Long scheduledTime;

    @Column(name = "published_time")
    private Long publishedTime;

    @Size(min = 0, max = 50)
    @Column(name = "published_user", length = 50, nullable = true)
    private String publishedUser;

    @Size(min = 0, max = 100)
    @Column(name = "error_code", length = 100, nullable = true)
    private String errorCode;

    @Size(min = 0, max = 500)
    @Column(name = "error_message", length = 500, nullable = true)
    private String errorMessage;

    @Column(name = "failed_time")
    private Long failedTime;

    @Column(name = "retry_count")
    private Integer retryCount;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "sched_key", length = 100, nullable = false)
    private String schedKey;
}
