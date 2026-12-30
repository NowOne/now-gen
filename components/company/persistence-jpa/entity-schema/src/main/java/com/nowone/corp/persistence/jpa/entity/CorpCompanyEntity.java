/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-05-22 11:00:24
 */

package com.nowone.corp.persistence.jpa.entity;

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
@Table(name = "now_corp_company", schema = "public_schema")
@DynamicUpdate
public class CorpCompanyEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "comp_name", length = 100, nullable = false)
    private String compName;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "comp_id", length = 50, nullable = false)
    private String compId;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "group_oid", length = 50, nullable = false)
    private String groupOid;

    @Column(name = "user_count")
    private Long userCount;

    @Size(min = 1, max = 250)
    @Column(name = "comp_note", length = 250, nullable = true)
    private String compNote;

    @Column(name = "subscribe_time")
    private Long subscribeTime;

    @Column(name = "unsubscribe_time")
    private Long unsubscribeTime;

    @Size(min = 1, max = 1)
    @Column(name = "subscribe_yn", length = 1, nullable = true)
    private String subscribeYn;

    @Size(max = 250)
    @Column(name = "first_str", length = 250, nullable = true)
    private String firstStr;

    @Size(max = 250)
    @Column(name = "second_str", length = 250, nullable = true)
    private String secondStr;

    @Size(max = 250)
    @Column(name = "third_str", length = 250, nullable = true)
    private String thirdStr;
}
