package com.nowone.common.inter.abst;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.validate.Validator;
import com.nowone.cm.validate.dto.ValidParam;
import com.nowone.common.inter.ConfigInterService;
import com.nowone.common.inter.PasswordInterService;

public abstract class AbstractPasswordInterService implements PasswordInterService {
    private final Validator passwordValidator;

    protected final CryptoService cryptoService;

    protected final ConfigInterService configInterService;

    public AbstractPasswordInterService(
            Validator passwordValidator, CryptoService cryptoService, ConfigInterService configInterService) {
        this.passwordValidator = passwordValidator;
        this.cryptoService = cryptoService;
        this.configInterService = configInterService;
    }

    /**
     * 비밀번호 salt 생성
     * @return
     */
    protected String getPasswordSalt() {
        int saltLength = configInterService.getInt("password.salt.length", 32);
        return new String(cryptoService.getRandomAlphaNum(saltLength));
    }

    protected int getPasswordChangeDelayDay() {
        return configInterService.getInt("password.change.delay.day", 0);
    }

    /**
     * 비밀번호 변경기간
     * @param compOid 회사 고유 아이디
     * @return
     */
    protected int getChangePasswordPeriod() {
        return configInterService.getInt("password.change.period", 0);
    }

    @Override
    public boolean isPasswordSalt() {
        return configInterService.getBoolean("password.use.salt", true);
    }

    @Override
    public boolean isPasswordChange(long passwordChangeTime) {
        if (passwordChangeTime < 1) {
            return true;
        }

        long changePwPeriod = (long) getChangePasswordPeriod();
        // 일단위
        if (changePwPeriod > 0) {
            // 비밀번호 변경 기간이 0보다 크면 검사한다.
            long curTime = DateUtil.currentTime();

            long passChangedTime = passwordChangeTime + changePwPeriod * CmConst.MILLIS_PER_DAY;

            if (curTime > passChangedTime) {
                // 비밀번호 변경 시간이  지났으면
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean checkValidate(char[] passwordArray) {
        return passwordValidator.check(new ValidParam(passwordArray));
    }

    /** 대상 계정의 정책을 추가해 동일한 검증기를 호출한다. */
    protected boolean checkValidate(char[] passwordArray, String accountType) {
        return passwordValidator.check(
                ValidParam.builder().value(passwordArray).arg0(accountType).build());
    }
}
