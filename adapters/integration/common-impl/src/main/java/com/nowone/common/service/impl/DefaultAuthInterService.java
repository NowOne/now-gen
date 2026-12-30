package com.nowone.common.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.inter.AuthInterService;
import com.nowone.common.inter.PasswordInterService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.inter.HrUserInfoInterService;
import com.nowone.login.cmm.constant.LoginConst;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginUserInterService;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service("defaultAuthInterService")
public class DefaultAuthInterService implements AuthInterService {

    protected final LoginUserInterService loginUserInterService;

    protected final PasswordInterService passwordService;

    private final HrUserInfoInterService hrUserInfoInterService;

    public DefaultAuthInterService(
            LoginUserInterService loginUserInterService,
            PasswordInterService passwordService,
            HrUserInfoInterService hrUserInfoInterService) {
        this.loginUserInterService = loginUserInterService;
        this.passwordService = passwordService;
        this.hrUserInfoInterService = hrUserInfoInterService;
    }

    protected LoginUserInfo.DTO getUserInfo(AuthCheck.Request request) {

        LoginUserInfo.DTO loginInfoDTO = null;
        if (request.isAlk()) {
            // passbyte 복호화된 alkId byte[]이 들어 있다. sha256 hex 소문자로 변경
            String alkId = request.getAlkId();

            // 없으면 기본값 normal
            String alkSite = StringCheck.isNotEmpty(request.getAlkSite()) ? request.getAlkSite() : "normal";
            loginInfoDTO = loginUserInterService.getUserInfoByAlk(request.getAlkType(), alkSite, alkId);

        } else {
            loginInfoDTO = loginUserInterService.getUserInfoByLoginId(request.getUserId());
        }

        if (loginInfoDTO == null) {
            throw CmException.builder().errorCode(CmErrorCode.USER_NOT_FOUND).build();
        }

        long lockPeriod = request.getLockPeriod();
        if (loginInfoDTO.isLocked()
                && lockPeriod > 0
                && loginInfoDTO.getLockedTime() != null
                && loginInfoDTO.getLockedTime() > 0
                && Objects.equals(loginInfoDTO.getLockedTime(), loginInfoDTO.getPassFailTime())) {
            long lockPd = loginInfoDTO.getLockedTime() + lockPeriod * 1000;

            if (DateUtil.currentTime() > lockPd) {
                // 이미 lock 시간이 지났으면 unlock을 하고 그 정보를 돌려준다.
                return loginUserInterService.unlock(loginInfoDTO.getOid(), loginInfoDTO.getUpdateUser());
            }
        }

        return loginInfoDTO;
    }

    /**
     * @TODO 문자열로 된 비밀번호는 암호화 되어 있어 반드시 복호화 해주어야한다.
     * @param ecnPasswd
     * @return
     */
    protected CharSequence decryptPasswd(String ecnPasswd) {

        return ecnPasswd;
    }

    /**
     * 비밀번호를 검증한다.
     * @param request
     * @return
     */
    protected boolean checkPassword(AuthCheck.Request request, LoginUserInfo.DTO loginInfo) {
        CharSequence csPassword = null;

        try {

            if (request.getPassBytes() != null) {
                csPassword = ByteUtil.bytesToCharSequence(request.getPassBytes(), true);
            } else {
                csPassword = decryptPasswd(request.getPassword());
            }

            return passwordService.checkPassword(loginInfo, csPassword);
        } finally {
            ClrUtil.clear(csPassword);
        }
    }

    @Override
    public boolean validateUser(LoginUserInfo.DTO loginInfo) {
        long curTime = DateUtil.currentTime();

        String compOid = loginInfo.getCompOid();
        if (compOid == null || compOid.isBlank()) {
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }
        if (!loginInfo.isUse()) {
            // 사용 불가능
            throw CmException.builder()
                    .errorCode(CmErrorCode.NOT_USED)
                    .data("userId", loginInfo.getUserId())
                    .data("compOid", compOid)
                    .build();

        } else if (loginInfo.isLocked()) {
            // 사용자 locked
            throw CmException.builder()
                    .errorCode(CmErrorCode.USER_ACCOUNT_IS_LOCKED)
                    .data("userId", loginInfo.getUserId())
                    .data("compOid", compOid)
                    .build();

        } else if (0 < loginInfo.getLoginStartTime() && loginInfo.getLoginStartTime() > curTime) {
            // 시작 시간이 지나지 않았음
            throw CmException.builder()
                    .errorCode(CmErrorCode.START_TIME_NOT_PASSED)
                    .data("userId", loginInfo.getUserId())
                    .data("compOid", compOid)
                    .build();

        } else if (0 < loginInfo.getLoginEndTime() && loginInfo.getLoginEndTime() < curTime) {
            // 종료 시간이 지났음
            throw CmException.builder()
                    .errorCode(CmErrorCode.END_TIME_PASSED)
                    .data("userId", loginInfo.getUserId())
                    .data("compOid", compOid)
                    .build();

        } else if (LoginConst.Status.SLEEPER.isEqual(loginInfo.getLoginStatus())) {
            // 휴먼 계정 TODO 상태 정보
            throw CmException.builder()
                    .errorCode(CmErrorCode.USER_ACCOUNT_IS_SLEEPER)
                    .data("userId", loginInfo.getUserId())
                    .data("compOid", compOid)
                    .build();

        } else if (!(loginInfo.getStatus().isValid())) {
            // ACTIVE나 CHANGE_PW 상태가 아니면 (valid 상태가 아니면)
            throw CmException.builder()
                    .errorCode(CmErrorCode.USER_STATUS_NOT_ACTIVE)
                    .data("userId", loginInfo.getUserId())
                    .data("compOid", compOid)
                    .build();
        }

        return true;
    }

    @Override
    public void validateSession(LoginUserInfo.DTO loginInfo) {
        validateUser(loginInfo);
        validateHrUser(loginInfo);
    }

    private void validateHrUser(LoginUserInfo.DTO loginInfo) {
        if (loginInfo.isStandalone()) {
            return;
        }
        HrUser.DTO hrUser = hrUserInfoInterService.getForAuthentication(loginInfo.getOid());
        // 현재 연결 모델은 로그인과 HR이 같은 OID를 사용한다. ID까지 확인해 이전 매핑을 거부한다.
        if (hrUser == null || !Objects.equals(loginInfo.getUserId(), hrUser.getUserId())) {
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }
        if (!HrLoginAccessListener.isAllowed(hrUser)) {
            throw new CmException(CmErrorCode.NOT_USED);
        }
    }

    /**
     * 사용자가 유효한지 검사한다.
     * @param request
     * @param loginInfo
     * @return
     */
    protected Boolean checkAuth(AuthCheck.Request request, LoginUserInfo.DTO loginInfo) {
        long curTime = DateUtil.currentTime();

        validateSession(loginInfo);

        if (request.isAlk()) {
            // alk는 이미 검사 완료
            return true;
        } else {

            boolean result = checkPassword(request, loginInfo);

            if (!result) {
                // 비밀번호가 맞지 않으면
                Integer maxFailCount = request.getMaxFailCount();
                Integer savedFailCount = loginInfo.getPassFailCount();

                if (savedFailCount == null) {
                    savedFailCount = Integer.valueOf(0);
                }

                Integer passfailCount = savedFailCount + 1;

                if (passfailCount >= maxFailCount) {

                    // 이전에 lock이 걸려 있지 않고 이번에 비밀번호가 틀려 lock이 발생했을 경우
                    LoginUserInfo.DTO editDTO = LoginUserInfo.DTO
                            .builder()
                            .oid(loginInfo.getOid())
                            .updateTime(curTime)
                            .lockedYn(CmConst.YES)
                            .lockedTime(curTime)
                            .passFailCount(passfailCount)
                            .passFailTime(curTime)
                            .build();

                    loginUserInterService.edit(editDTO);

                    throw CmException.builder()
                            .errorCode(CmErrorCode.USER_ACCOUNT_IS_LOCKED)
                            .data("compOid", loginInfo.getCompOid())
                            .data("thisLocked", CmConst.YES)
                            .data("userId", loginInfo.getUserId())
                            .data(CmParam.LOGIN_FAIL_COUNT, passfailCount + "")
                            .data(CmParam.MAX_FAIL_COUNT, maxFailCount + "")
                            .build();

                } else {
                    // 비밀번호 실패
                    LoginUserInfo.DTO editDTO = LoginUserInfo.DTO
                            .builder()
                            .oid(loginInfo.getOid())
                            .updateTime(curTime)
                            .passFailCount(passfailCount)
                            .passFailTime(curTime)
                            .build();

                    loginUserInterService.edit(editDTO);

                    throw CmException.builder()
                            .errorCode(CmErrorCode.USER_PASSWORD_INCORRECT)
                            .data("compOid", loginInfo.getCompOid())
                            .data("userId", loginInfo.getUserId())
                            .data("passFailCount", passfailCount + "")
                            .data("maxFailCount", maxFailCount + "")
                            .build();
                }
            }

            // 검사 성공시
            return true;
        }
    }

    /**
     * 인증 성공시 후처리
     * @param request
     * @param loginInfo
     * @return
     */
    protected AuthCheck.Response processSuccess(AuthCheck.Request request, LoginUserInfo.DTO loginInfo) {
        if (request.isAuthCheckOnly()) {
            // 오직 인증 여부만 검사할 경우
            return AuthCheck.Response.builder()
                    .valid(true)
                    .userOid(loginInfo.getOid())
                    .compOid(loginInfo.getCompOid())
                    .authMethod(request.getAuthMethod())
                    .userId(loginInfo.getUserId())
                    .standalone(loginInfo.isStandalone())
                    .build();
        }

        // 인증 성공후 뒤처리를 한다.

        long curTime = DateUtil.currentTime();

        String userOid = loginInfo.getOid();
        LoginUserInfo.DTO editDTO = LoginUserInfo.DTO
                .builder()
                .oid(userOid)
                .updateTime(curTime)
                .passFailCount(0)
                .lastLoginTime(curTime)
                .preLoginTime(loginInfo.getLastLoginTime())
                .build();

        LoginUserInfo.DTO savedDTO = loginUserInterService.edit(editDTO);

        // 비밀번호 변경 여부
        boolean isChangePw = this.passwordService.isPasswordChange(userOid, savedDTO.getPassChangedTime());

        return AuthCheck.Response.builder()
                .valid(true)
                .compOid(savedDTO.getCompOid())
                .userOid(savedDTO.getOid())
                .userId(savedDTO.getUserId())
                .standalone(savedDTO.isStandalone())
                .authMethod(request.getAuthMethod())
                .twoFactorYn(savedDTO.getTwoFactorYn())
                .isChangePw(isChangePw)
                .passChangedTime(savedDTO.getPassChangedTime())
                .lastLoginTime(savedDTO.getLastLoginTime())
                .preLoginTime(savedDTO.getPreLoginTime())
                .loggedCount(savedDTO.getLoggedCount())
                .build();
    }

    /**
     * 마지막에 무조건 실행
     * @param s
     * @param request
     */
    protected void processFinally(AuthCheck.Request request) {
        request.clear();
    }

    @Override
    public AuthCheck.Response authenticate(AuthCheck.Request request) {

        try {
            // 알 수 없는 인증 수단을 기본 비밀번호 검사로 대체하지 않는다.
            if (!request.isIdPw() && !request.isAlk()) {
                throw new CmException("authMethod", CmErrorCode.NOT_SUPPORTED_METHOD);
            }
            LoginUserInfo.DTO loginInfoDTO = getUserInfo(request);

            checkAuth(request, loginInfoDTO);

            return processSuccess(request, loginInfoDTO);

        } finally {
            processFinally(request);
        }
    }
}
