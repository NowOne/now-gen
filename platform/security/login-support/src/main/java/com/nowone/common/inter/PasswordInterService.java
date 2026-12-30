package com.nowone.common.inter;

/**
 * Resource(name="${bean.password.service:defaultPasswordService}")
 */
public interface PasswordInterService {

    /**
     * 비밀번호 salt 사용여부
     * @return
     */
    boolean isPasswordSalt();

    /**
     * 비밀번호 변경 여부
     * @param passwordChangeTime
     * @return
     */
    boolean isPasswordChange(long passwordChangeTime);

    /**
     * 사용자 비밀번호 변경 여부
     * @param userOid
     * @return
     */
    boolean isPasswordChange(String userOid);

    /**
     * 사용자 비밀번호 변경 여부
     * @param userOid
     * @param passwordChangeTime
     * @return
     */
    boolean isPasswordChange(String userOid, long passwordChangeTime);

    /**
     * 비밀번호 문자열 유효성 검사
     * @param passwordArray
     * @return
     */
    boolean checkValidate(char[] passwordArray);

    /**
     * 비밀번호를 변경한다.
     * @param oid 사용자 고유 아이디
     * @param oldPassword
     * @param newPassword
     */
    void changePassword(String oid, char[] oldPasswordArray, char[] newPasswordArray);

    /**
     * 비밀번호를 변경하지 않고 연기
     * @param oid 사용자 고유 아이디
     */
    void delayChangePassword(String oid);

    /**
     * LoginStatus를 반드시 비밀번호 변경해야 하는 상태로 변경
     * @param userOid
     * @param updateUser 변경한 사용자
     */
    void markPasswordChangeRequired(String userOid, String updateUser);

    /**
     * 대상 계정과 소속 회사를 확인한 뒤 비밀번호를 인코딩해 초기화한다.
     * @param oid 사용자 고유 아이디
     * @param newPasswordArray 직접 입력하거나 생성한 비밀번호
     * @param updateUser 초기화를 수행한 사용자
     * @param isValidCheck 직접 입력은 true로 정책을 검사한다. fixed·random은 false로 호출하며 생성기가 강도를 책임진다.
     * @return 후처리에 사용할 원본 비밀번호 배열
     */
    char[] initPassword(String oid, char[] newPasswordArray, String updateUser, boolean isValidCheck);

    /**
     * 비밀번호를 검사한다.
     * @param oid
     * @param passwordArray
     * @return
     */
    boolean checkPassword(String oid, char[] passwordArray);

    /**
     * 비밀번호를 검사한다.
     * @param info
     * @param csPassword
     * @return
     */
    boolean checkPassword(Object info, CharSequence csPassword);
}
