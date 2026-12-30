/*
 * Copyright 2024 ⓒNowOne S&C Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-09-04 17:19:08
 */

package com.nowone.cm.persistence;

import com.nowone.cm.dto.SolidCache;

public interface CmSolidCacheRepository<D extends SolidCache.DTO> extends CmRepository<D, byte[]> {

    /**
     * 키로 캐시 값(value)을 조회한다. 미존재 시 null.
     *
     * @param key
     * @return
     */
    byte[] getValueByKey(String key);

    /**
     * key로 cacheId를 찾는다.
     * @param key
     * @return
     */
    byte[] getIdByKey(String key);

    /**
     * 캐시 값을 저장한다.
     *
     * @param cacheId 엔트리 ID (신규 발급 시 {@code null})
     * @param key 캐시 키
     * @param valueBytes 직렬화된 값 바이트 배열
     * @param ttlMillis TTL (밀리초).
     *                 <ul>
     *                   <li>{@code > 0} → 지정 시간 후 만료</li>
     *                   <li>{@code <=0} → 영구 저장</li>
     *                 </ul>
     * @param group 그룹명. {@code null} 허용.
     */
    void saveValue(byte[] cacheId, String key, byte[] valueBytes, long ttlMillis, String group);

    /**
     * 지정한 키의 캐시 엔트리를 삭제한다.
     *
     * @param key 삭제할 캐시 키
     */
    void removeByKey(String key);

    /**
     * 그룹 전체 삭제
     * @param group
     */
    void removeByGroup(String group);

    /**
     * 가장 오래된 캐시 엔트리 {@code limit}건을 삭제한다 (FIFO).
     *
     * @param limit 삭제 상한. {@code <= 0} → 0건 처리 (no-op).
     *              {@link Integer#MAX_VALUE} 이하 권장.
     * @return 실제 삭제된 행 수 (0 이상)
     */
    int removeOldest(int limit);

    /**
     * 만료된 캐시 엔트리를 최대 {@code limit}건 삭제한다. 삭제 대상의 선택 순서는 보장하지 않는다.
     *
     * @param limit 삭제 상한. {@code <= 0} → 0건 처리 (no-op).
     * @return 실제 삭제된 행 수 (0 이상)
     */
    int removeExpiresAt(int limit);
}
