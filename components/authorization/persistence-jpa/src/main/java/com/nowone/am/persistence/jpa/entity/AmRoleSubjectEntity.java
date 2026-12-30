/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-01 16:18:10
 */

package com.nowone.am.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
        name = "now_am_role_subject",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "uk_now_am_role_subject",
                    columnNames = {"role_oid", "subject_type", "subject_oid"})
        })
@DynamicUpdate
public class AmRoleSubjectEntity extends AbstractEditEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "role_oid", length = 50, nullable = false)
    private String roleOid;

    @ManyToOne
    @JoinColumn(name = "role_oid", referencedColumnName = "oid", insertable = false, updatable = false)
    private AmRoleEntity amRole;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "subject_type", length = 20, nullable = false)
    private String subjectType;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "subject_oid", length = 50, nullable = false)
    private String subjectOid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "subject_name", length = 50, nullable = false)
    private String subjectName;

    @Column(name = "start_time")
    private Long startTime;

    @Column(name = "end_time")
    private Long endTime;
}
