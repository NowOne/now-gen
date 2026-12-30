/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:41
 */

package com.nowone.am.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEditEntity;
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
@Table(name = "now_am_perm_subject")
@DynamicUpdate
public class AmPermSubjectEntity extends AbstractEditEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "perm_oid", length = 50, nullable = false)
    private String permOid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "subject_type", length = 20, nullable = false)
    private String subjectType;

    /** '정책 효과 (ALLOW / DENY)' */
    @NotNull
    @Size(min = 1, max = 10)
    @Column(name = "effect_type", length = 10, nullable = false)
    private String effectType;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "subject_oid", length = 50, nullable = false)
    private String subjectOid;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "subject_name", length = 100, nullable = false)
    private String subjectName;

    @Size(min = 1, max = 1)
    @Column(name = "cascade_yn", length = 1, nullable = true)
    private String cascadeYn;

    @Column(name = "cond_count")
    private Integer condCount;

    @Column(name = "start_time")
    private Long startTime;

    @Column(name = "end_time")
    private Long endTime;
}
