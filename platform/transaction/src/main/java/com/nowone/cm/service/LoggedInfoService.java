package com.nowone.cm.service;

import com.nowone.cm.dto.CmUserInfo;

/**
 * 현재 서버에 로그인 한 사용자 정보
 * graphql에 version 올라가면 요청쓰레드와 다른 쓰레드를 이용하여 내부적인 처리
 * (UserInfo)RequestContext.get(ParamConst.LOGIN_USER_INFO); ThreadLocal을 사용해서는 가져오지 못하여 새로운 interface 정의
 *
 * @author nowone
 *
 */
public interface LoggedInfoService {

    CmUserInfo loginUser();

    /**
     * 게이트웨이/스텁 구현에서는 항상 false.
     * 실제 로그인 도메인 구현체는 loginUser() != null 로 오버라이드할 것.
     */
    default boolean isLogin() {
        return false;
    }
}
