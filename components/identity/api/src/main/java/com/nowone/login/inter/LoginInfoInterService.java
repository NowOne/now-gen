package com.nowone.login.inter;

import com.nowone.login.cmm.dto.LoginInUser;
import java.util.List;

public interface LoginInfoInterService {

    /**
     * 로그인한 사용자 정보를 가져온다.
     * @param oid
     * @return
     */
    LoginInUser.DTO getLoginInfo(String oid);

    /**
     * 로그인한 사용자 정보를 추가한다.
     * @param dto
     * @return
     */
    LoginInUser.DTO add(LoginInUser.DTO dto);

    /**
     * 사용자의 중복로그인 목록
     * @param userOid
     * @param loginDevice
     * @return
     */
    List<LoginInUser.DTO> listValid(String userOid, String loginDevice);

    /**
     * 다음 검사 시간을 변경한다.
     * @param userOid
     * @param nextExpiredTime
     * @return 시간이 변경된 oid
     */
    String changeNextExpiredTime(String userOid, Long nextExpiredTime);

    /**
     * 로그인 상태를 만료 시킨다.
     * @param userOid
     * @param expiredCause
     * @param updateUser
     * @return expired된 oid
     */
    void expire(String userOid, String expiredCause, String updateUser);

    /** 소속 회사의 모든 활성 접속을 만료시키며 이미 만료된 행은 집계에 포함하지 않는다. */
    void expireAll(String compOid, String userOid, String cause, String actor);
}
