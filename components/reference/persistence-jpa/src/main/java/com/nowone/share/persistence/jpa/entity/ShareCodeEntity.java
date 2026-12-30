/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-02 11:47:42
 */

package com.nowone.share.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
@Entity
@Table(name = "now_share_code")
@DynamicUpdate
public class ShareCodeEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "code_type", length = 20, nullable = false)
    private String codeType;

    @NotNull
    @Size(min = 1, max = 200)
    @Column(name = "code", length = 200, nullable = false)
    private String code;

    @NotNull
    @Size(min = 1, max = 200)
    @Column(name = "code_name", length = 200, nullable = false)
    private String codeName;

    @Size(min = 1, max = 2000)
    @Column(name = "code_note", length = 2000, nullable = true)
    private String codeNote;

    @Column(name = "sort_order")
    private Long sortOrder;

    @Transient
    private boolean versionPrepared;

    /** 기존 생성자는 저장 필드만 받으며 내부 버전 준비 여부는 외부에서 지정하지 않는다. */
    public ShareCodeEntity(String oid, String codeType, String code, String codeName, String codeNote, Long sortOrder) {
        this.oid = oid;
        this.codeType = codeType;
        this.code = code;
        this.codeName = codeName;
        this.codeNote = codeNote;
        this.sortOrder = sortOrder;
    }

    /** 저장 결과와 커밋된 버전이 같도록 잠금 후 계산한 시각을 유지한다. */
    public void prepareVersion(long version) {
        setUpdateTime(version);
        versionPrepared = true;
    }

    @PreUpdate
    @Override
    public void preUpdate() {
        if (!versionPrepared) super.preUpdate();
        versionPrepared = false;
    }
}
