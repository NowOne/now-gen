/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:27:28
 */

package com.nowone.share.service;

import com.nowone.cm.service.CmService;
import com.nowone.share.cmm.dto.ShareServerKey;
import java.security.KeyPair;

/**
 * Interface
 * @Resource(name="${bean.share.serverkey.service:defaultShareServerKeyService}")
 */
public interface ShareServerKeyService extends CmService<ShareServerKey.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================
    /**
     * 특정 타입의 키를 모두 사용 불가능한게 만들고, oid key를 사용 가능하게 만든다.
     * @param oid
     * @param updateUser
     * @return
     */
    ShareServerKey.DTO enable(String oid, String updateUser);

    /**
     * 키를 폐기 시킨다.
     * @param oid
     * @param updateUser 수정한 사용자
     * @return
     */
    ShareServerKey.DTO expire(String oid, String updateUser);

    /**
     * KeyPair로 변경한다.
     * @param dto
     * @return
     */
    KeyPair toKeyPair(ShareServerKey.DTO dto);
}
