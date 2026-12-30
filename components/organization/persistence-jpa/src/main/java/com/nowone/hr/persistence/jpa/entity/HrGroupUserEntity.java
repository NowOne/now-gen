/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 17:45:03
 */

package com.nowone.hr.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
// 기간별 재가입을 허용한다. 활성 대표 전용 유일성은 DB별 조건부 인덱스 또는 계산 열로 적용한다.
@Table(
        name = "now_hr_group_user",
        indexes =
                @Index(
                        name = "idx_now_hr_group_user_period",
                        columnList = "user_oid, group_oid, org_yn, item_status, start_time, end_time"))
@DynamicUpdate
public class HrGroupUserEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "group_oid", length = 50, nullable = false)
    private String groupOid;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_oid", referencedColumnName = "oid", insertable = false, updatable = false)
    private HrGroupEntity hrGroup;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "user_oid", length = 50, nullable = false)
    private String userOid;

    @ManyToOne
    @JoinColumn(name = "user_oid", referencedColumnName = "oid", insertable = false, updatable = false)
    private HrUserEntity hrUser;

    @Size(min = 0, max = 50)
    @Column(name = "job_oid", length = 50, nullable = true)
    private String jobOid;

    // @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "org_yn", length = 1, nullable = true)
    private String orgYn;

    @Column(name = "sort_order")
    private Long sortOrder;

    @Size(min = 0, max = 250)
    @Column(name = "other_note", length = 250, nullable = true)
    private String otherNote;

    @Column(name = "join_time")
    private Long joinTime;

    @Column(name = "start_time")
    private Long startTime;

    @Column(name = "end_time")
    private Long endTime;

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
