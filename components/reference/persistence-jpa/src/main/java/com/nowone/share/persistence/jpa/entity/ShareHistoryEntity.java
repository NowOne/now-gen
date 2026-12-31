/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-12 18:55:22
 */

package com.nowone.share.persistence.jpa.entity;

import com.nowone.cm.util.DateUtil;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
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
@Table(name = "now_share_history")
@DynamicUpdate
public class ShareHistoryEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "session_id", length = 100, nullable = false)
    private String sessionId;

    @NotNull
    @Size(min = 1, max = 100)
    @Column(name = "request_id", length = 100, nullable = false)
    private String requestId;

    @Column(name = "request_seq")
    private Integer requestSeq;

    @Size(min = 0, max = 50)
    @Column(name = "client_oid", length = 50, nullable = true)
    private String clientOid;

    @Column(name = "event_time")
    private Long eventTime;

    @Size(min = 0, max = 50)
    @Column(name = "actor_user_oid", length = 50, nullable = true)
    private String actorUserOid;

    @Size(min = 0, max = 50)
    @Column(name = "actor_client_ip", length = 50, nullable = true)
    private String actorClientIp;

    @Size(min = 0, max = 250)
    @Column(name = "actor_user_agent", length = 250, nullable = true)
    private String actorUserAgent;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "action_type", length = 50, nullable = false)
    private String actionType;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "target_type", length = 50, nullable = false)
    private String targetType;

    @Size(min = 0, max = 50)
    @Column(name = "target_oid", length = 50, nullable = true)
    private String targetOid;

    @Size(min = 0, max = 250)
    @Column(name = "target_key1", length = 250, nullable = true)
    private String targetKey1;

    @Size(min = 0, max = 250)
    @Column(name = "target_key2", length = 250, nullable = true)
    private String targetKey2;

    @Column(name = "target_version")
    private Integer targetVersion;

    @Size(min = 0, max = 500)
    @Column(name = "hist_summary", length = 500, nullable = true)
    private String histSummary;

    @Size(min = 0, max = 500)
    @Column(name = "hist_reason", length = 500, nullable = true)
    private String histReason;

    @Column(name = "hist_before", length = Integer.MAX_VALUE)
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String histBefore;

    @Column(name = "hist_after", length = Integer.MAX_VALUE)
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    private String histAfter;

    @Size(min = 0, max = 20)
    @Column(name = "hist_system", length = 20, nullable = true)
    private String histSystem;

    @NotNull
    @Size(min = 0, max = 100)
    @Column(name = "hist_checksum", length = 100, nullable = false)
    private String histChecksum;

    @Size(min = 1, max = 50)
    @Column(name = "rollback_oid", length = 50, nullable = true)
    private String rollbackOid;

    @Size(min = 1, max = 250)
    @Column(name = "first_str", length = 250, nullable = true)
    private String firstStr;

    @Size(min = 1, max = 250)
    @Column(name = "second_str", length = 250, nullable = true)
    private String secondStr;

    @Size(min = 1, max = 250)
    @Column(name = "third_str", length = 250, nullable = true)
    private String thirdStr;

    /** 입력자 */
    @Column(name = "insert_user", length = 100)
    protected String insertUser;

    /** 생성 시간 */
    @Column(name = "insert_time")
    protected Long insertTime = DateUtil.currentTime();
}
