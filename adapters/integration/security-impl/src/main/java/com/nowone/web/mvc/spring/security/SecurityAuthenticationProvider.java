package com.nowone.web.mvc.spring.security;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.crypto.key.CmKeyBundle;
import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.http.service.HttpLoginFailService;
import com.nowone.cm.http.service.HttpLoginSuccessService;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.dto.Login;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.common.inter.MfaInterService;
import com.nowone.common.inter.MfaRequest;
import com.nowone.common.inter.MfaResult;
import com.nowone.common.inter.PasswordInterService;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.common.inter.TwoFactorInterService;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.web.cm.service.WebScriptCrypto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.UnsupportedEncodingException;
import java.security.PrivateKey;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * 일반 User와 Admin 구분이 필요하면 추후 처리
 *  admin 여부 속성은 남겨둠.
 */
public class SecurityAuthenticationProvider implements AuthenticationProvider {

    protected final WebScriptCrypto webScriptCrypto;

    protected final KeyPairService keyPairService;

    protected final LoginInterService loginInterService;

    protected final LoginSessionInterService loginSessionInterService;

    protected final PasswordInterService passwordService;

    protected final TwoFactorInterService twoFactorService;
    private final MfaInterService mfaInterService;

    protected final UserInfoInterService userInfoService;

    protected final HttpLoginSuccessService httpLoginSuccessService;
    protected final HttpLoginFailService httpLoginFailService;

    protected final SchemaInterService schemaInterService;

    private final CmClientResolver cmClientResolver;

    public static final String DEFAULT_ROLE_PREFIX = "ROLE_";
    protected String rolePrefix = DEFAULT_ROLE_PREFIX;

    public SecurityAuthenticationProvider(
            WebScriptCrypto webScriptCrypto,
            KeyPairService keyPairService,
            LoginInterService loginInterService,
            LoginSessionInterService loginSessionInterService,
            PasswordInterService passwordService,
            TwoFactorInterService twoFactorService,
            UserInfoInterService userInfoService,
            HttpLoginSuccessService httpLoginSuccessService,
            HttpLoginFailService httpLoginFailService,
            SchemaInterService schemaInterService,
            CmClientResolver cmClientResolver) {
        this(
                webScriptCrypto,
                keyPairService,
                loginInterService,
                loginSessionInterService,
                passwordService,
                twoFactorService,
                userInfoService,
                httpLoginSuccessService,
                httpLoginFailService,
                schemaInterService,
                cmClientResolver,
                null);
    }

    public SecurityAuthenticationProvider(
            WebScriptCrypto webScriptCrypto,
            KeyPairService keyPairService,
            LoginInterService loginInterService,
            LoginSessionInterService loginSessionInterService,
            PasswordInterService passwordService,
            TwoFactorInterService twoFactorService,
            UserInfoInterService userInfoService,
            HttpLoginSuccessService httpLoginSuccessService,
            HttpLoginFailService httpLoginFailService,
            SchemaInterService schemaInterService,
            CmClientResolver cmClientResolver,
            MfaInterService mfaInterService) {
        this.mfaInterService = mfaInterService;
        this.webScriptCrypto = webScriptCrypto;
        this.keyPairService = keyPairService;
        this.loginInterService = loginInterService;
        this.loginSessionInterService = loginSessionInterService;
        this.passwordService = passwordService;
        this.twoFactorService = twoFactorService;
        this.userInfoService = userInfoService;
        this.httpLoginSuccessService = httpLoginSuccessService;
        this.httpLoginFailService = httpLoginFailService;
        this.schemaInterService = schemaInterService;
        this.cmClientResolver = cmClientResolver;
    }

    /**
     * 2차 인증 여부
     * @param userInfo
     * @return
     */
    protected boolean isTowFactorCheck(CmUserInfo userInfo, boolean isAdmin) {

        if ("ADMIN".equalsIgnoreCase(userInfo.getUserType()) || isAdmin) {
            // return configCacheService.getBoolean("admin.login.two.factor.check", false);
        }

        return false;
    }

    /**
     * 로그인 사용자 권한 목록
     * @param userInfo
     * @return
     */
    protected List<GrantedAuthority> getGrantedAuthorityList(CmUserInfo userInfo) {

        return grantedAuthorities(userInfo, rolePrefix);
    }

    /** 일반 로그인과 SNS에서 계정이 보유한 역할만 같은 규칙으로 권한에 매핑한다. */
    public static List<GrantedAuthority> grantedAuthorities(CmUserInfo userInfo, String rolePrefix) {
        final List<GrantedAuthority> grantedAuthList = new ArrayList<>();

        if (userInfo.getRoleList() != null && !userInfo.getRoleList().isEmpty()) {
            for (String value : userInfo.getRoleList()) {
                grantedAuthList.add(new SimpleGrantedAuthority(rolePrefix + value));
            }
        }

        return grantedAuthList;
    }

    /**
     * 사용자 아이디와 비밀번호 검사후 2차 검사
     * @param userInfo
     * @param authenticationDetails
     * @return
     */
    protected boolean checkAfterAuthenticate(
            CmUserInfo userInfo, SecurityWebAuthenticationDetails authenticationDetails, boolean isAdmin) {

        String ip = authenticationDetails.getRemoteIp();
        String userId = userInfo.getUserId();

        String ipGroupType = isAdmin ? CmConst.IpGroupType.ADMIN : CmConst.IpGroupType.USER;

        boolean defaultValue = true; // ip 검사를 하지 않는 ip일 경우
        if (isAdmin) {
            defaultValue = false;
        }

        boolean isAccess = true; // cmIpFilterJPAService.isAccess(userInfo.getOid(), ipGroupType, ip, defaultValue);
        if (!isAccess) {
            // 허용하지 IP 입니다 .
            throw new CmException(CmErrorCode.IP_NOT_ALLOWED, userId);
        }

        return true;
    }

    /**
     * 관리자 여부
     * @param authenticationDetails
     * @return
     */
    protected boolean isAdmin(SecurityWebAuthenticationDetails authenticationDetails) {

        String adminStr = authenticationDetails.getParameter(CmParam.IS_ADMIN);

        return CmConst.YES.equalsIgnoreCase(adminStr);
    }

    protected PrivateKey getPrivateKey() {
        return keyPairService.getPrivateKey();
    }

    protected Map<String, byte[]> decryptLoginParam(HttpServletRequest request) {

        Map<String, byte[]> decMap = new HashMap<>();

        String symKeyEnc = request.getParameter(CmParam.ENC_SYM_KEY);

        if (symKeyEnc != null) {
            CmKeyBundle keyBundle = null;
            try {
                keyBundle = webScriptCrypto.getKeyBundle(symKeyEnc, getPrivateKey());

                String idEnc = request.getParameter(CmParam.USER_ID_ENC);
                if (StringCheck.isNotEmpty(idEnc)) {
                    byte[] idBytes = webScriptCrypto.decrypt(idEnc, keyBundle);
                    decMap.put(CmParam.USER_ID_ENC, idBytes);
                }

                String pwEnc = request.getParameter(CmParam.USER_PW_ENC);
                if (StringCheck.isNotEmpty(pwEnc)) {
                    byte[] pwBytes = webScriptCrypto.decrypt(pwEnc, keyBundle);

                    // char[] abc = ByteUtil.bytesToChars(pwBytes);
                    decMap.put(CmParam.USER_PW_ENC, pwBytes);
                }

                String tfEnc = request.getParameter(CmParam.TWO_FACTOR_VALUE_ENC);
                if (StringCheck.isNotEmpty(tfEnc)) {
                    byte[] tfBytes = webScriptCrypto.decrypt(tfEnc, keyBundle);
                    decMap.put(CmParam.TWO_FACTOR_VALUE, tfBytes);
                }

            } finally {
                if (keyBundle != null) keyBundle.destroy();
            }
        }

        return decMap;
    }

    private CmUserInfo principalFor(AuthCheck.Response authResponse, boolean isAdmin) {
        if (authResponse.isStandalone()) {
            // 시스템 계정에 요청 매개변수로 관리자 권한을 부여하지 않는다.
            return CmUserInfo.builder()
                    .oid(authResponse.getUserOid())
                    .compOid(authResponse.getCompOid())
                    .userId(authResponse.getUserId())
                    .userName(authResponse.getUserId())
                    .userType(CmConst.UserType.USER)
                    .build();
        }
        return getUserInfo(authResponse.getUserOid(), isAdmin);
    }

    protected CmUserInfo getUserInfo(String userOid, boolean isAdmin) {
        return userInfoService.get(userOid, isAdmin);
    }

    /**
     * 사용자가 유효한지 먼저 검사하고 compOid를 가져온다.
     * @param userId
     * @return
     */
    protected String getCompOidByUser(String userId) {
        Login.Request checkRequest = Login.Request.builder()
                .info(Login.Info.builder().userId(userId).build())
                .build();

        Login.Response checkResponse = loginInterService.validateUser(checkRequest);
        Login.Info loginUserInfo = checkResponse.getInfo();

        return loginUserInfo.getCompOid();
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String userId = authentication.getName();

        SecurityWebAuthenticationDetails authenticationDetails =
                (SecurityWebAuthenticationDetails) authentication.getDetails();

        Map<String, byte[]> decMap = null;

        try {
            decMap = decryptLoginParam(authenticationDetails.getRequest());

            if (decMap.containsKey(CmParam.USER_ID_ENC)) {
                try {
                    userId = new String(decMap.get(CmParam.USER_ID_ENC), "UTF-8");
                } catch (Exception e) {
                    // do nothing
                }
            }

            boolean isAdmin = isAdmin(authenticationDetails);

            // 로그 남기기 위해서
            authenticationDetails.setAttribute(CmParam.USER_ID, userId);
            authenticationDetails.setAttribute("USER_TYPE", isAdmin ? CmConst.UserType.ADMIN : CmConst.UserType.USER);
            authenticationDetails.setAttribute("AUTH_TYPE", CmConst.AuthMethod.IDPW);

            byte[] pwBytes = null;
            // 복호화
            if (decMap.get(CmParam.USER_PW_ENC) != null) {
                pwBytes = decMap.get(CmParam.USER_PW_ENC);
            } else {
                pwBytes = authentication.getCredentials().toString().getBytes("UTF-8");
            }

            String compOid = getCompOidByUser(userId);

            // 사용자에게 매핑된 schema로 변경
            String schemaId = schemaInterService.get(compOid, null);
            CmScopedHelper.ctx().setCompOid(compOid);
            CmScopedHelper.ctx().setSchemaId(schemaId != null ? schemaId : CmConst.Tenant.NO_SCHEMA);

            // 유효성 검사, 사용자 아이디 비번 검사
            AuthCheck.Response authResponse = checkAuth(userId, pwBytes, isAdmin);

            // 인증 이후 ID가 재사용되더라도 검증된 OID로 사용자를 확정한다.
            CmUserInfo userInfo = principalFor(authResponse, isAdmin);

            if (userInfo == null) {
                throw new SecurityAuthenticationException(CmErrorCode.USER_NOT_FOUND, userId);
            }

            // 로그 남기기 위해서
            authenticationDetails.setAttribute("COMP_OID", userInfo.getCompOid());
            authenticationDetails.setAttribute("USER_OID", userInfo.getOid());
            authenticationDetails.setAttribute("USER_NAME", userInfo.getUserName());

            authenticationDetails.setAttribute("COMP_OID", authResponse.getCompOid());

            // 성공시 compOid 입력
            userInfo = userInfo.toBuilder().compOid(authResponse.getCompOid()).build();

            checkAfterAuthenticate(userInfo, authenticationDetails, isAdmin);

            checkRequestedMfa(userInfo, decMap, authenticationDetails, isAdmin);

            // 비밀 번호 변경 여부
            if (authResponse.isChangePw()) {
                authenticationDetails.setAttribute(CmParam.CHANGE_PW, CmConst.YES);
            }

            String clientOid = cmClientResolver.require(userInfo.getOid(), null);
            String tabId = authenticationDetails.getParameter(CmParam.TAB_ID);
            if (tabId != null) {
                authenticationDetails.setAttribute(CmParam.TAB_ID, tabId);
            }

            if (compOid != null) {
                authenticationDetails.setSessionAttribute(CmConst.SESSION_COMPOID, compOid);
            }

            if (schemaId != null) {
                authenticationDetails.setSessionAttribute(CmConst.SESSION_SCHEMA, schemaId);
            }

            Login.Info loginInfo = Login.Info.builder()
                    .userOid(userInfo.getOid())
                    .userId(userInfo.getUserId())
                    .compOid(userInfo.getCompOid())
                    .clientOid(clientOid)
                    .authMethod(CmConst.AuthMethod.IDPW)
                    .build();

            HttpServletRequest request = authenticationDetails.getRequest();
            HttpSession session = request.getSession(false);
            if (session != null) {
                String previousSid = (String) session.getAttribute(CmParam.SID);
                if (previousSid != null) {
                    session.removeAttribute(CmParam.SID);
                    loginSessionInterService.close(previousSid);
                }
            }
            Login.Response login = loginInterService.login(
                    Login.Request.builder().loginDevice("WEB").info(loginInfo).build());
            if (login == null || !login.isValid() || StringCheck.isEmpty(login.getSid())) {
                throw new SecurityAuthenticationException(CmErrorCode.USER_NOT_FOUND, userId);
            }

            String sid = login.getSid();
            try {
                userInfo = httpLoginSuccessService.handle(userInfo, request, null, sid);
            } catch (RuntimeException failure) {
                // 세션에 저장되기 전의 접속은 인증 실패 핸들러가 SID로 찾을 수 없다.
                try {
                    loginSessionInterService.close(sid);
                } catch (RuntimeException cleanup) {
                    if (cleanup != failure) {
                        failure.addSuppressed(cleanup);
                    }
                }
                throw failure;
            }

            List<GrantedAuthority> grantedAuths = getGrantedAuthorityList(userInfo);
            UserDetails principal = new SecurityUserDetails(userInfo, "", grantedAuths);
            return new UsernamePasswordAuthenticationToken(principal, "", grantedAuths);
        } catch (SecurityAuthenticationException e) {
            httpLoginFailService.handle(e.toCmException(), authenticationDetails.getRequest(), null);

            throw e;
        } catch (CmException e) {
            SecurityAuthenticationException sae =
                    new SecurityAuthenticationException(e, userId, (String) e.getData("compOid"));

            httpLoginFailService.handle(sae.toCmException(), authenticationDetails.getRequest(), null);

            throw sae;
        } catch (Exception e) {
            SecurityAuthenticationException sae = new SecurityAuthenticationException(e, userId);

            httpLoginFailService.handle(sae.toCmException(), authenticationDetails.getRequest(), null);

            throw sae;
        } finally {
            if (decMap != null) {
                for (String key : decMap.keySet()) {
                    ClrUtil.clear(decMap.get(key));
                }
            }
        }
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return authentication.equals(UsernamePasswordAuthenticationToken.class);
    }

    /**
     * 아이디와 비밀번호를 검사한다.
     * @param userId
     * @param pw
     * @param isAdmin
     * @return
     */
    protected AuthCheck.Response checkAuth(String userId, byte[] pwBytes, boolean isAdmin) {

        AuthCheck.Request authRequest = AuthCheck.Request.builder()
                .userId(userId)
                .passBytes(pwBytes)
                .isAdmin(isAdmin)
                .build();

        return loginInterService.authenticate(authRequest);
    }

    /** 기존 로그인에서 추가 인증을 요청한 경우에만 선택한 검증 경로를 실행한다. */
    void checkRequestedMfa(
            CmUserInfo userInfo,
            Map<String, byte[]> decMap,
            SecurityWebAuthenticationDetails authenticationDetails,
            boolean isAdmin) {
        if (!isTowFactorCheck(userInfo, isAdmin)
                && !CmConst.YES.equals(authenticationDetails.getParameter(CmParam.TWO_FACTOR_CHECK))) {
            return;
        }
        // 기존 구성에서만 종전 검증기를 사용한다. 새 계약의 거절 결과를 다른 경로로 재시도하지 않는다.
        if (mfaInterService == null) {
            checkTwoFactor(userInfo, decMap, authenticationDetails, isAdmin);
            return;
        }
        MfaRequest request =
                new MfaRequest(userInfo.getCompOid(), userInfo.getOid(), isAdmin ? "admin.login" : "login");
        if (mfaInterService.request(request) != MfaResult.SUCCESS) {
            throw new SecurityAuthenticationException(CmErrorCode.TWO_FACTOR_CHECK_FAILED, userInfo.getUserId());
        }
    }

    protected void checkTwoFactor(
            CmUserInfo userInfo,
            Map<String, byte[]> decMap,
            SecurityWebAuthenticationDetails authenticationDetails,
            boolean isAdmin) {

        String twoFactorValue = null;
        if (decMap.get(CmParam.TWO_FACTOR_VALUE) != null) {
            try {
                twoFactorValue = new String(decMap.get(CmParam.TWO_FACTOR_VALUE), "UTF-8");
            } catch (UnsupportedEncodingException e) {
                // do nothing
            }
        } else if (StringCheck.isNotEmpty(authenticationDetails.getParameter(CmParam.TWO_FACTOR_VALUE))) {

            twoFactorValue = authenticationDetails.getParameter(CmParam.TWO_FACTOR_VALUE);
        }

        if (StringCheck.isEmpty(twoFactorValue)) {
            // two factor 검사 실패
            throw new SecurityAuthenticationException(CmErrorCode.TWO_FACTOR_CHECK_FAILED, userInfo.getUserId());
        }

        String userOid = userInfo.getOid();
        String userId = userInfo.getUserId();

        CmmDTO.Holder twoFactorRequest = CmmDTO.Holder.builder()
                .data(CmParam.USER_OID, userOid)
                .data(CmParam.USER_ID, userId)
                .data(CmParam.TWO_FACTOR_VALUE, twoFactorValue)
                .data(CmParam.IS_ADMIN, isAdmin)
                .build();

        boolean isValid = twoFactorService.checkValue(twoFactorRequest);

        if (!isValid) {
            // two factor 검사 실패
            throw new SecurityAuthenticationException(CmErrorCode.TWO_FACTOR_CHECK_FAILED, userId);
        }
    }
}
