package com.nowone.login.inter;

import com.nowone.login.cmm.constant.LoginConst;
import com.nowone.login.cmm.dto.LoginAlk;
import com.nowone.login.cmm.dto.LoginUserInfo;

public interface LoginUserInterService {

    LoginUserInfo.DTO getUserInfo(String userOid);

    LoginUserInfo.DTO getUserInfoByLoginId(String loginId);

    LoginAlk.DTO getAlk(String alkType, String alkSite, String alkId);

    LoginUserInfo.DTO getUserInfoByAlk(String alkType, String alkSite, String alkId);

    LoginUserInfo.DTO unlock(String userOid, String updateUser);

    LoginUserInfo.DTO edit(LoginUserInfo.DTO editDTO);

    void delayChangePassword(String userOid, int delayDay);

    /**
     * 비밀번호를 초기화 시킨다.
     * @param userOid
     * @param password
     * @param salt
     * @param updateUser
     */
    void initPassword(String userOid, String password, String salt, String updateUser);

    /**
     * 비밀번호를 변경한다.
     * @param userOid
     * @param password
     * @param salt
     * @param updateUser
     */
    void changePassword(String userOid, String password, String salt, String updateUser);

    /**
     * 사용자 Login 상태를 변경 시킨다.
     * @param userOid
     * @param loginStatus
     * @param updateUser
     */
    void changeLoginStatus(String userOid, LoginConst.Status loginStatus, String updateUser);

    /**
     * SNS 정보를 이용한 로그인 정보 등록
     * @param loginInfoDTO
     * @return
     */
    LoginUserInfo.DTO registerLoginInfo(LoginUserInfo.DTO loginInfoDTO);

    /** 회사와 이전 ID가 일치하는 계정을 같은 OID로 보관하고 인증을 차단한다. */
    void releaseRetiredLoginId(String oid, String compOid, String expectedId, String archivedId);

    /**
     * SNS 정보를 이용한 로그인 정보 등록
     * @param alkDTO
     * @return
     */
    LoginUserInfo.DTO registerAlk(LoginAlk.DTO alkDTO);

    /**
     * 소셜 연결을 기존 소유자 불변의 create-only 계약으로 등록하고 해당 소유자의 로그인 정보를 조회한다.
     *
     * <p>같은 키/같은 소유자는 기존 연결을 수정하지 않고, 다른 소유자의 연결은 오류로 거부한다.
     * 신규 계약을 구현하지 않은 교체 구현체는 명시적 미지원으로 실패하며 기존 {@link #registerAlk(LoginAlk.DTO)}
     * upsert 경로로 대체하지 않는다. 저장소의 동시 unique 경합을 여기서 성공으로 바꾸거나 재시도하지 않는다.
     *
     * @param alkDTO 공백이 아닌 연결 타입·사이트·외부 ID 및 내부 소유자 OID를 가진 입력
     * @return 안전한 연결 등록 성공 뒤 조회한 소유자의 로그인 정보
     * @throws UnsupportedOperationException 교체 구현체가 안전한 create-only 등록을 지원하지 않는 경우
     */
    default LoginUserInfo.DTO registerAlkIfAbsent(LoginAlk.DTO alkDTO) {
        throw new UnsupportedOperationException("소유자 불변 연결 등록을 지원하지 않습니다.");
    }

    /** 계정 관련 접속 갱신을 직렬화하기 위해 호출 트랜잭션에서 계정 행을 잠근다. */
    LoginUserInfo.DTO lockAccount(String oid);
}
