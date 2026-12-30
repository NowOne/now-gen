package com.nowone.common.inter;

import com.nowone.cm.dto.CmUserInfo;

/**
 * 로그인한 세션 관리 서비스
 */
public interface LoginSessionInterService {

    /** 현재 계정·회사와 접속의 연결 및 아직 사용 가능한지 확인한다. */
    void verify(CmUserInfo user, String sid);

    /** 서버 세션에 연결된 접속 한 건만 종료한다. */
    void close(String sid);

    /** 해당 회사의 인증된 사용자 접속만 전체 종료한다. */
    void closeAll(CmUserInfo user);
}
