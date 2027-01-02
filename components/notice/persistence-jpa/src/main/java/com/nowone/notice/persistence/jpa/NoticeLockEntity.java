package com.nowone.notice.persistence.jpa;

import jakarta.persistence.*;

/** 아직 원본 행이 없는 최초 등록을 같은 업무 키끼리 직렬화한다. 스키마별 고정 64행이다. */
@Entity
@Table(name = "now_notice_lock")
public class NoticeLockEntity {
    @Id
    @Column(name = "oid", length = 50, nullable = false)
    protected String oid;

    protected NoticeLockEntity() {}
}
