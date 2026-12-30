package com.nowone.common.service.impl;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.passwd.IPasswordEncoder;
import com.nowone.cm.passwd.PasswdConst;
import com.nowone.cm.passwd.PasswordEncoderFactory;
import com.nowone.cm.passwd.PwEncodeDTO;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.validate.Validator;
import com.nowone.common.inter.ConfigInterService;
import com.nowone.common.inter.abst.AbstractPasswordInterService;
import com.nowone.login.cmm.constant.LoginConst;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginUserInterService;
import java.nio.CharBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service("defaultPasswordInterService")
public class DefaultPasswordInterService extends AbstractPasswordInterService {

    protected final LoginUserInterService loginUserInterService;

    protected final PasswordEncoderFactory passwordEncoderFactory;

    public DefaultPasswordInterService(
            @Qualifier("defaultPasswordValidator") Validator passwordValidator,
            CryptoService cryptoService,
            ConfigInterService configInterService,
            LoginUserInterService loginUserInterService,
            PasswordEncoderFactory passwordEncoderFactory) {
        super(passwordValidator, cryptoService, configInterService);

        this.loginUserInterService = loginUserInterService;
        this.passwordEncoderFactory = passwordEncoderFactory;
    }

    /**
     * 비밀번호 인코더를 가져온다.
     * @param params
     * @return
     */
    protected IPasswordEncoder getPasswordEncoder(Map<String, Object> params) {
        PwEncodeDTO encodeDTO = new PwEncodeDTO(PasswdConst.USER_PASSWD_ENCODER, params);
        return passwordEncoderFactory.getPasswordEncoder(encodeDTO);
    }

    /**
     * 암호화된 비밀번화 salt를 생성한다. 비밀번호는 random이란 알수 없다.
     * @param params
     * @return
     */
    protected String encodePassword(char[] newPassArray, String salt, Map<String, Object> params) {
        IPasswordEncoder pwEncoder = getPasswordEncoder(params);

        CharSequence charSequence = CharBuffer.wrap(newPassArray);

        if (salt != null) {
            return pwEncoder.encode(pwEncoder.getSaltPassword(charSequence, salt));
        } else {
            return pwEncoder.encode(charSequence);
        }
    }

    @Override
    public void delayChangePassword(String oid) {
        int delayDay = getPasswordChangeDelayDay();

        loginUserInterService.delayChangePassword(oid, delayDay);
    }

    @Override
    public void markPasswordChangeRequired(String userOid, String updateUser) {
        loginUserInterService.changeLoginStatus(userOid, LoginConst.Status.CHANGE_PW, updateUser);
    }

    @Override
    public void changePassword(String oid, char[] oldPasswordArray, char[] newPasswordArray) {

        try {
            LoginUserInfo.DTO dto = getPasswordAccount(oid);

            String userId = dto.getUserId();

            if (StringCheck.isEmpty(userId)) {
                throw new CmException(CmErrorCode.USER_ID_IS_EMPTY);
            }

            if (oldPasswordArray == null || oldPasswordArray.length < 1) {
                throw new CmException(CmErrorCode.USER_PASSWORD_IS_EMPTY);
            }

            if (newPasswordArray == null || newPasswordArray.length < 1) {
                throw new CmException(CmErrorCode.USER_NEW_PASSWORD_IS_EMPTY);
            }

            if (Arrays.equals(userId.toCharArray(), newPasswordArray)) {
                throw new CmException(CmErrorCode.USER_ID_NEW_PASSWORD_IS_EQUAL);
            }

            if (Arrays.equals(oldPasswordArray, newPasswordArray)) {
                throw new CmException(CmErrorCode.USER_NEW_OLD_PASSWORD_IS_EQUAL);
            }

            CharSequence csPassword = ByteUtil.charsToCharSequence(oldPasswordArray);
            boolean isMatch = checkPassword(dto, csPassword);

            if (!isMatch) {
                throw new CmException(CmErrorCode.USER_PASSWORD_INCORRECT);
            }

            // 유호성 검사
            checkAccountPassword(newPasswordArray, dto);

            Map<String, Object> params = new HashMap<>();
            params.put("info", dto);

            String salt = null;
            if (this.isPasswordSalt()) {
                salt = this.getPasswordSalt();
            }

            String encPw = encodePassword(newPasswordArray, salt, params);
            loginUserInterService.changePassword(oid, encPw, salt, null);
        } finally {
            ClrUtil.clear(oldPasswordArray);
            ClrUtil.clear(newPasswordArray);
        }
    }

    @Override
    public char[] initPassword(String oid, char[] newPasswordArray, String updateUser, boolean isValidCheck) {
        LoginUserInfo.DTO dto = getPasswordAccount(oid);

        // 자동 생성된 비밀번호는 검사하지 않는다. 대신 만든곳에서 신뢰 있게 만들어야 한다.
        if (isValidCheck) {
            checkAccountPassword(newPasswordArray, dto);
        }

        Map<String, Object> params = new HashMap<>();
        params.put("info", dto);

        String salt = null;
        if (this.isPasswordSalt()) {
            salt = this.getPasswordSalt();
        }

        char[] encodingInput = newPasswordArray.clone();
        try {
            String encPw = encodePassword(encodingInput, salt, params);
            loginUserInterService.initPassword(oid, encPw, salt, updateUser);
        } finally {
            ClrUtil.clear(encodingInput);
        }

        return newPasswordArray;
    }

    private LoginUserInfo.DTO getPasswordAccount(String oid) {
        LoginUserInfo.DTO account = loginUserInterService.getUserInfo(oid);
        CmRequestContext context = CmScopedHelper.ctx();
        if (account == null || (context != null && !Objects.equals(context.getCompOid(), account.getCompOid()))) {
            throw new CmException(CmErrorCode.USER_NOT_REGISTER);
        }
        return account;
    }

    private void checkAccountPassword(char[] value, LoginUserInfo.DTO account) {
        if (!checkValidate(value, accountType(account))) {
            throw new CmException(CmErrorCode.USER_PASSWORD_INCORRECT);
        }
    }

    private String accountType(LoginUserInfo.DTO account) {
        return account.isStandalone() ? "standalone" : "hr-linked";
    }

    @Override
    public boolean isPasswordChange(String oid) {
        LoginUserInfo.DTO dto = loginUserInterService.getUserInfo(oid);

        if (dto == null) {
            return false;
        }

        if (LoginConst.Status.CHANGE_PW == dto.getStatus()) {
            return true;
        }

        return isPasswordChange(dto.getPassChangedTime());
    }

    /**
     * 비밀번호 변경 여부
     * @param userOid   LoginStatus 가 CHANGE_PW 인지 확인
     * @param passwordChangeTime 마지막 로그인 변경시간 확인
     * @return
     */
    @Override
    public boolean isPasswordChange(String userOid, long passwordChangeTime) {

        boolean isChangePw = isPasswordChange(passwordChangeTime);

        if (isChangePw) {
            return isChangePw;
        }

        return isPasswordChange(userOid);
    }

    /**
     * 비밀번호를 검증한다.
     * @param oid
     * @param passwordArray
     * @return
     */
    @Override
    public boolean checkPassword(String oid, char[] passwordArray) {

        LoginUserInfo.DTO loginInfo = loginUserInterService.getUserInfo(oid);

        CharSequence csPassword = ByteUtil.charsToCharSequence(passwordArray);

        return checkPassword(loginInfo, csPassword);
    }

    /**
     * 비밀번호를 검증한다.
     * @param info
     * @param csPassword
     * @return
     */
    @Override
    public boolean checkPassword(Object info, CharSequence csPassword) {

        Map<String, Object> params = new HashMap<>();
        params.put("type", "USER");
        params.put("info", info);

        IPasswordEncoder pwEncoder = getPasswordEncoder(params);

        LoginUserInfo.DTO loginInfo = (LoginUserInfo.DTO) info;

        if (StringCheck.isNotEmpty(loginInfo.getPasswordSalt())) {
            return pwEncoder.matches(csPassword, loginInfo.getPasswordSalt(), loginInfo.getPassword());
        } else {
            return pwEncoder.matches(csPassword, loginInfo.getPassword());
        }
    }
}
