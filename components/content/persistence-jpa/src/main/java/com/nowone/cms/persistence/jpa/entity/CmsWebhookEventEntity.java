/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:59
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@EqualsAndHashCode(
        of = {"oid"},
        callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(
        name = "now_cms_webhook_event",
        indexes = {
            @Index(name = "idx_now_cms_webhook_event_delivery", columnList = "webhook_oid,status,scheduled_time"),
            @Index(name = "idx_now_cms_webhook_event_pending", columnList = "status,scheduled_time")
        })
@DynamicUpdate
public class CmsWebhookEventEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "webhook_oid", length = 50, nullable = false)
    private String webhookOid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "event_type", length = 50, nullable = false)
    private String eventType;

    @Column(name = "payload", nullable = true, length = Integer.MAX_VALUE)
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String payload;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "retry_count")
    private Integer retryCount;

    @Column(name = "response_status_code")
    private Integer responseStatusCode;

    @Column(name = "response_body", nullable = true, length = Integer.MAX_VALUE)
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String responseBody;

    @Size(min = 0, max = 1000)
    @Column(name = "error_message", length = 1000, nullable = true)
    private String errorMessage;

    @Column(name = "scheduled_time")
    private Long scheduledTime;

    @Column(name = "delivered_time")
    private Long deliveredTime;
}
