package com.nowone.common.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.dto.Login;
import com.nowone.common.dto.LoginCheck;
import com.nowone.common.dto.Logout;
import com.nowone.common.inter.AuthInterService;
import com.nowone.common.inter.ConfigInterService;
import com.nowone.common.inter.LoginInterService;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.inter.CtModelInterService;
import com.nowone.login.cmm.dto.LoginInUser;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginInfoInterService;
import com.nowone.login.inter.LoginUserInterService;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultLoginInterService")
public class DefaultLoginInterService implements LoginInterService {

    private static final int DEFAULT_SESSION_AGE = 7200;

    protected final LoginUserInterService loginUserInterService;

    protected final LoginInfoInterService loginInfoInterService;

    public final AuthInterService authService;

    private final ConfigInterService configInterService;
    private final CtModelInterService ctModelInterService;

    public DefaultLoginInterService(
            LoginUserInterService loginUserInterService,
            LoginInfoInterService loginInfoInterService,
            AuthInterService authService,
            ConfigInterService configInterService,
            CtModelInterService ctModelInterService) {
        this.loginUserInterService = loginUserInterService;
        this.loginInfoInterService = loginInfoInterService;
        this.authService = authService;
        this.configInterService = configInterService;
        this.ctModelInterService = ctModelInterService;
    }

    /**
     * 로그인 여부 검사
     * @param request
     * @param loginInfo
     * @return
     */
    protected boolean checkLogin(LoginCheck.Request request, LoginInUser.DTO loginInUser) {

        if (loginInUser.isExpired()) {
            // 이미 만료됨
            throw CmException.builder()
                    .errorCode(CmErrorCode.SID_ALREADY_EXPIRED)
                    .data("sid", request.getSid())
                    .build();
        }

        if (!loginInUser.isUse()) {
            // 사용 불가
            throw CmException.builder()
                    .errorCode(CmErrorCode.NOT_USED)
                    .data("sid", request.getSid())
                    .build();
        }

        long curTime = DateUtil.currentTime();

        if (loginInUser.getNextExpiredTime() == null || loginInUser.getNextExpiredTime() <= curTime) {
            // 다음 유효 시간이 0보가 크고 다음 유효시간이 현재 시간 보다 작으면

            String expiredCause = CmErrorCode.SID_NEXT_TIME_EXPIRED.getErrorId();
            String updateUser = loginInUser.getOid();

            loginInfoInterService.expire(loginInUser.getOid(), expiredCause, updateUser);

            throw CmException.builder()
                    .errorCode(CmErrorCode.SID_NEXT_TIME_EXPIRED)
                    .build();
        }

        if (loginInUser.getMaxExpiredTime() == null || loginInUser.getMaxExpiredTime() <= curTime) {

            String expiredCause = CmErrorCode.SID_MAX_TIME_EXPIRED.getErrorId();
            String updateUser = loginInUser.getOid();

            loginInfoInterService.expire(loginInUser.getOid(), expiredCause, updateUser);

            throw CmException.builder()
                    .errorCode(CmErrorCode.SID_MAX_TIME_EXPIRED)
                    .build();
        }

        // 로그인 되어 있으면
        if (curTime >= loginInUser.getLastConnTime() + 60000) {
            Long nextExpiredTime = getNextExpiredTime(request, loginInUser);

            // 1분 이후에 접속 했으면  nextExpiredTime을 변경한다.
            loginInfoInterService.changeNextExpiredTime(loginInUser.getOid(), nextExpiredTime);
        }

        return true;
    }

    /**
     * 중복 로그인 초과시 Logout 처리
     * @param userOid
     * @param loginDevice
     * @param duplicateMethod
     * @return
     */
    protected List<String> processDuplicateLogout(String userOid, String loginDevice) {

        List<LoginInUser.DTO> list = loginInfoInterService.listValid(userOid, loginDevice);

        List<String> expiredList = new ArrayList<>();
        int validCount = list.size();
        int allowCount = getAllowCount(loginDevice);
        if (allowCount <= 0) {
            throw new CmException(CmErrorCode.LOGIN_DUP_COUNT_EXCEEDED);
        }

        if (validCount < allowCount) {
            return expiredList;
        }

        // 차이보가 하나더 expired 시켜야 로그인한 정보를 넣을 수 있다.
        int delCount = validCount - allowCount + 1;

        for (int i = 0; i < delCount; i++) {
            LoginInUser.DTO dto = list.get(i);
            loginInfoInterService.expire(
                    dto.getOid(), CmErrorCode.LOGIN_DUP_COUNT_EXCEEDED.getErrorId(), dto.getUpdateUser());

            expiredList.add(dto.getOid());
        }

        return expiredList;
    }

    /**
     * 중복 로그인 초과시 예외 처리
     * @param userOid
     * @param loginDevice
     * @param duplicateMethod
     * @return
     */
    protected void processDuplicateException(String userOid, String loginDevice) {

        List<LoginInUser.DTO> list = loginInfoInterService.listValid(userOid, loginDevice);

        int validCount = list.size();
        int allowCount = getAllowCount(loginDevice);

        if (validCount < allowCount) {
            return;
        }

        throw CmException.builder()
                .errorCode(CmErrorCode.LOGIN_DUP_COUNT_EXCEEDED)
                .build();
    }

    private int getAllowCount(String loginDevice) {
        int defaultCount = configInterService.getInt("login.duplicate.count", 2);
        if (StringCheck.isEmpty(loginDevice, true)) {
            return defaultCount;
        }
        return configInterService.getInt(
                "login.duplicate.count." + loginDevice.trim().toLowerCase(Locale.ROOT), defaultCount);
    }

    private int getSessionAge(Integer clientAge, String configKey) {
        if (clientAge != null && clientAge > 0) {
            return clientAge;
        }
        int configuredAge = configInterService.getInt(configKey, DEFAULT_SESSION_AGE);
        return configuredAge > 0 ? configuredAge : DEFAULT_SESSION_AGE;
    }

    /**
     * 다음 검사 시간
     * @param request
     * @param loginInUser
     * @return
     */
    protected Long getNextExpiredTime(LoginCheck.Request request, LoginInUser.DTO loginInUser) {

        Long nextExpiredTime = DateUtil.currentTime() + loginInUser.getNextAge() * 1000L;
        if (nextExpiredTime > loginInUser.getMaxExpiredTime()) {
            nextExpiredTime = loginInUser.getMaxExpiredTime();
        }
        return nextExpiredTime;
    }

    @Override
    public LoginCheck.Response isLogin(LoginCheck.Request request) {
        LoginInUser.DTO loginInUserDTO = loginInfoInterService.getLoginInfo(request.getSid());
        return isLogin(request, loginInUserDTO);
    }

    @Override
    public LoginCheck.Response isLogin(LoginCheck.Request request, LoginInUser.DTO loginInUser) {
        if (loginInUser == null || !Objects.equals(request.getSid(), loginInUser.getOid())) {
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }
        checkLogin(request, loginInUser);

        LoginCheck.Response response =
                LoginCheck.Response.builder().sid(request.getSid()).valid(true).build();

        return response;
    }

    protected void processAfterLogin() {

        /*
              long curTime = DateUtil.currentTime();

        // 이전 마지막 로그인 시간을 pre 시간에 넣는다.
        long preLoginTime = entity.getLastLoginTime();

        entity.setFailCount(0);
        entity.setPreLoginTime(preLoginTime);
        entity.setLastLoginTime(curTime);
        entity.setUpdateTime(curTime);
        */
    }

    @Override
    @Transactional
    public Login.Response login(Login.Request request) {
        Login.Info loginInfo = request.getInfo();
        LoginUserInfo.DTO account = loginUserInterService.lockAccount(loginInfo.getUserOid());
        if (account == null
                || !Objects.equals(account.getCompOid(), loginInfo.getCompOid())
                || (loginInfo.getUserId() != null && !Objects.equals(account.getUserId(), loginInfo.getUserId()))) {
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }
        authService.validateSession(account);

        CtClient.DTO client = ctModelInterService.getClient(loginInfo.getClientOid());
        if (client == null) {
            throw new CmException(CmErrorCode.CLIENT_INVALID);
        }
        int maxAge = getSessionAge(client.getMaxAge(), "login.max.age");
        int nextAge = getSessionAge(client.getNextAge(), "login.next.age");

        boolean exceedDuplicate = false;
        List<String> expiredList = null;
        String duplicateMethod = configInterService.get("login.duplicate.exceed.method", "LOGOUT");
        if ("LOGOUT".equalsIgnoreCase(duplicateMethod)) {
            expiredList = processDuplicateLogout(loginInfo.getUserOid(), request.getLoginDevice());
            exceedDuplicate = !expiredList.isEmpty();
        } else {
            // 초과시 에러 발생
            processDuplicateException(loginInfo.getUserOid(), request.getLoginDevice());
        }

        long now = DateUtil.currentTime();
        long maxExpiredTime = now + maxAge * 1000L;
        long nextExpiredTime = Math.min(now + nextAge * 1000L, maxExpiredTime);
        LoginInUser.DTO loginInUserDTO = LoginInUser.DTO
                .builder()
                .userOid(loginInfo.getUserOid())
                .compOid(loginInfo.getCompOid())
                .clientOid(loginInfo.getClientOid())
                .authMethod(loginInfo.getAuthMethod())
                .loginDevice(request.getLoginDevice())
                .expiredYn(CmConst.NO)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(now)
                .nextAge(nextAge)
                .maxExpiredTime(maxExpiredTime)
                .nextExpiredTime(nextExpiredTime)
                .lastConnTime(now)
                .build();

        LoginInUser.DTO savedLoginInUser = loginInfoInterService.add(loginInUserDTO);

        return Login.Response.builder()
                .valid(true)
                .sid(savedLoginInUser.getOid())
                .exceedDuplicate(exceedDuplicate)
                .info(loginInfo)
                .expiredList(expiredList)
                .build();
    }

    @Override
    public Logout.Response logout(Logout.Request request) {
        LoginInUser.DTO loginInUserDTO = loginInfoInterService.getLoginInfo(request.getSid());

        if (loginInUserDTO.isExpired()) {
            // 이미 만료되었으면
            return new Logout.Response(true, request.getSid());
        } else {
            String expiredCause = "LOGOUT";
            String updateUser = null;

            loginInfoInterService.expire(loginInUserDTO.getOid(), expiredCause, updateUser);

            return new Logout.Response(true, request.getSid());
        }
    }

    @Override
    public AuthCheck.Response authenticate(AuthCheck.Request request) {
        return authService.authenticate(request);
    }

    protected LoginUserInfo.DTO getLoginUserInfo(Login.Request request) {
        Login.Info loginInfo = request.getInfo();

        String userOid = loginInfo.getUserOid();
        String userId = loginInfo.getUserId();

        LoginUserInfo.DTO dto = null;

        if (userOid != null) {
            dto = loginUserInterService.getUserInfo(userOid);
        } else {
            dto = loginUserInterService.getUserInfoByLoginId(userId);
        }

        return dto;
    }

    @Override
    public Login.Response validateUser(Login.Request request) {

        LoginUserInfo.DTO dto = getLoginUserInfo(request);

        if (dto == null) {
            // 정보가 없음
            throw CmException.builder().errorCode(CmErrorCode.USER_NOT_FOUND).build();
        }

        // 유효성 검사
        authService.validateUser(dto);

        Login.Info info = Login.Info.builder()
                .userOid(dto.getOid())
                .userId(dto.getUserId())
                .compOid(dto.getCompOid())
                .build();

        return Login.Response.builder().valid(true).info(info).build();
    }
}
