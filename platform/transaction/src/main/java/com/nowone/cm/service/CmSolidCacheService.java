/*
 * Copyright 2024 ⓒNowOne Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-09-04 17:19:08
 */

package com.nowone.cm.service;

import com.nowone.cm.dto.SolidCache;

public interface CmSolidCacheService<D extends SolidCache.DTO> extends CmService<D, byte[]> {

    /**
     * oid 문자열 DTO 가져온다.
     * @param oid
     * @return
     */
    SolidCache.DTO get(String oid);

    void remove(String oid);

    String getValueByKey(String key);

    void saveValue(String key, String value);

    void saveValue(String key, String value, long ttlMillis, String group);

    /**
     * 캐시 제거
     * @param key
     */
    void removeByKey(String key);

    /**
     * 그룹으로 제거
     * @param group
     */
    void removeByGroup(String group);
}
