/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-10-13 17:58:01
 */

package com.nowone.login.persistence.jpa.entity;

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
@Table(name = "now_login_config", schema = "public_schema")
@DynamicUpdate
public class LoginConfigEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "config_id", length = 50, nullable = false)
    private String configId;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "config_group", length = 50, nullable = false)
    private String configGroup;

    @NotNull
    @Size(min = 1, max = 250)
    @Column(name = "config_title", length = 250, nullable = false)
    private String configTitle;

    @NotNull
    @Size(min = 1, max = 4000)
    @Column(name = "config_value", length = 4000, nullable = false)
    private String configValue;
}
