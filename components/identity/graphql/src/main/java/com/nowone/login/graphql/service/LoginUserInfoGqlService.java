/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 10:43:25
 */

package com.nowone.login.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.login.cmm.dto.LoginUserInfo;

/**
 * Interface
 * @Resource(name="${bean.login.userinfo.gql.service:defaultLoginUserInfoGqlService}")
 */
public interface LoginUserInfoGqlService extends GqlService<LoginUserInfo.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 사용자 잠기을 푼다.
     * @param oid
     * @param updateUser
     * @return
     */
    String unlock(String oid, String updateUser);

    /**
     * 패스워드를 초기화 한다.
     * @param oid
     * @param newPassword
     * @param updateUser
     * @return
     */
    String initPassword(String oid, String newPassword, String updateUser);
}
