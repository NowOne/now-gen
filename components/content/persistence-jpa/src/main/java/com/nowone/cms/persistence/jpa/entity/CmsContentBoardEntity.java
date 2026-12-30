/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:29:42
 */

package com.nowone.cms.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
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
        name = "now_cms_cnt_board",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uq_now_cms_cnt_board_cnt_board",
                        columnNames = {"cnt_oid", "board_oid"}),
        indexes = {
            @Index(name = "idx_now_cms_cnt_board_board_sort", columnList = "board_oid,sort_order"),
            @Index(name = "idx_now_cms_cnt_board_cnt_primary", columnList = "cnt_oid,primary_yn")
        })
@DynamicUpdate
public class CmsContentBoardEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "cnt_oid", length = 50, nullable = false)
    private String cntOid;

    @ManyToOne
    @JoinColumn(name = "cnt_oid", referencedColumnName = "oid", insertable = false, updatable = false)
    private CmsContentEntity cmsContent;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "board_oid", length = 50, nullable = false)
    private String boardOid;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "board_oid", referencedColumnName = "oid", insertable = false, updatable = false)
    private CmsBoardEntity cmsBoard;

    @Column(name = "sort_order")
    private Long sortOrder;

    @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "primary_yn", length = 1, nullable = false)
    private String primaryYn;
}
