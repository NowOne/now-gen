/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-21 14:34:57
 */

package com.nowone.flm.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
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
@Table(name = "now_flm_attach")
@DynamicUpdate
public class FlmAttachEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "biz_type", length = 20, nullable = false)
    private String bizType;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "biz_oid", length = 50, nullable = false)
    private String bizOid;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "biz_title", length = 250, nullable = false)
    private String bizTitle;

    @Column(name = "file_count")
    private Integer fileCount;

    @Column(name = "file_size")
    private Long fileSize;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "item_status", length = 20, nullable = false)
    private String itemStatus;

    @Size(min = 1, max = 50)
    @Column(name = "delete_user", length = 50, nullable = true)
    private String deleteUser;

    @Column(name = "delete_time")
    private Long deleteTime;
}
