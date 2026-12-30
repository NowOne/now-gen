/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:32:09
 */

package com.nowone.cms.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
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
@Table(
        name = "now_cms_webhook",
        indexes = {@Index(name = "idx_now_cms_webhook_status", columnList = "item_status")})
@DynamicUpdate
public class CmsWebhookEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "webhook_name", length = 100, nullable = false)
    private String webhookName;

    @NotNull
    @Size(min = 1, max = 500)
    @Column(name = "webhook_url", length = 500, nullable = false)
    private String webhookUrl;

    @Size(min = 0, max = 256)
    @Column(name = "webhook_secret", length = 256, nullable = true)
    private String webhookSecret;

    @Size(min = 0, max = 500)
    @Column(name = "event_types", length = 500, nullable = true)
    private String eventTypes;

    @Column(name = "retry_count")
    private Integer retryCount;

    @Column(name = "timeout_ms")
    private Integer timeoutMs;
}
