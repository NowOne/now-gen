/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:41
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
        name = "now_cms_route",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uq_now_cms_route_locale_path",
                        columnNames = {"cnt_locale", "cnt_path"}),
        indexes = {@Index(name = "idx_now_cms_route_cnt_locale_primary", columnList = "cnt_oid, cnt_locale, primary_yn")
        })
@DynamicUpdate
public class CmsRouteEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 10)
    @Column(name = "cnt_locale", length = 10, nullable = false)
    private String cntLocale;

    @NotNull
    @Size(min = 1, max = 300)
    @Column(name = "cnt_path", length = 300, nullable = false)
    private String cntPath;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "cnt_oid", length = 50, nullable = false)
    private String cntOid;

    @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "primary_yn", length = 1, nullable = false)
    private String primaryYn;
}
