/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 */

package com.nowone.cms.cmm.util;

/**
 * CMS 발행 이벤트 스케줄 키 유틸.
 *
 * <p>{@code now_cms_cnt_pub_evt.sched_key}는 같은 콘텐츠에 같은 시각의 예약이
 * 중복 등록되지 않도록 하는 키다. 기본 형식은 {@code cntOid:scheduledTime}이고,
 * 예약 시각이 없는 즉시 발행은 {@code cntOid:immediate}를 사용한다.</p>
 *
 * <p>DBML의 UNIQUE 제약 {@code (cnt_oid, sched_key)}이 최종 방어선이며, 서비스 계층에서
 * 사전 검사한 결과와 DB 제약 위반을 같은 오류 코드로 수렴시킨다.</p>
 */
public final class CmsPubEventKey {

    /** DBML `sched_key VARCHAR(100)`과 일치하는 최대 길이. */
    public static final int MAX_LENGTH = 100;

    /** 예약 시각이 없는 즉시 발행에 사용하는 접미사. */
    public static final String IMMEDIATE_SUFFIX = "immediate";

    private CmsPubEventKey() {
        throw new AssertionError("No CmsPubEventKey instances");
    }

    /**
     * 스케줄 키를 생성한다.
     *
     * <p>예약 시각이 null이면 즉시 발행이므로 {@code cntOid:immediate}를 반환한다.</p>
     *
     * @param cntOid 콘텐츠 OID
     * @param scheduledTime 예약 시각 (epoch millis). null이면 즉시 발행.
     * @return 스케줄 키
     */
    public static String build(String cntOid, Long scheduledTime) {
        if (cntOid == null) {
            return null;
        }

        String suffix = scheduledTime == null ? IMMEDIATE_SUFFIX : Long.toString(scheduledTime);

        return cntOid + ":" + suffix;
    }

    /**
     * 스케줄 키 길이가 DBML 컬럼 정의 이내인지 판단한다.
     *
     * @param schedKey 스케줄 키
     * @return 길이가 {@link #MAX_LENGTH} 이내이면 true
     */
    public static boolean isValidLength(String schedKey) {
        return schedKey != null && schedKey.length() <= MAX_LENGTH;
    }
}
