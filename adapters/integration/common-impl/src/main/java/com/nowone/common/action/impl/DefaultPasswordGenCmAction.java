package com.nowone.common.action.impl;

import com.nowone.cm.action.CmDataMap;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.common.action.PasswordGenCmAction;
import com.nowone.common.inter.UserInfoInterService;
import java.security.SecureRandom;

/**
 * 가장 기본적인 구현체
 * 정책에 따라 PasswordGenCmAction을 구현 하여 사용
 */
public class DefaultPasswordGenCmAction implements PasswordGenCmAction {

    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";
    private static final String SPECIAL = "!@#$%^&*()-_=+";
    private static final String ALL_CHARS = UPPER + LOWER + DIGITS + SPECIAL;

    private static final SecureRandom RANDOM = new SecureRandom();

    // 사용자 정보 값이 필요한 경우
    protected final UserInfoInterService userInfoInterService;

    public DefaultPasswordGenCmAction(UserInfoInterService userInfoInterService) {
        this.userInfoInterService = userInfoInterService;
    }

    /**
     * 안전한 임시 비밀번호 생성
     * @param length
     * @return
     */
    protected char[] generateTempPassword(int length) {
        if (length < 20) {
            length = 20;
        }

        char[] password = new char[length];

        // 1. 각 문자군에서 최소 1개씩 필수 배치
        password[0] = UPPER.charAt(RANDOM.nextInt(UPPER.length()));
        password[1] = LOWER.charAt(RANDOM.nextInt(LOWER.length()));
        password[2] = DIGITS.charAt(RANDOM.nextInt(DIGITS.length()));
        password[3] = SPECIAL.charAt(RANDOM.nextInt(SPECIAL.length()));

        // 2. 나머지 자리는 전체 문자군에서 무작위 선택
        for (int i = 4; i < length; i++) {
            password[i] = ALL_CHARS.charAt(RANDOM.nextInt(ALL_CHARS.length()));
        }

        // 3. 피셔-예이츠(Fisher-Yates) 셔플로 배열 내부에서 직접 섞기
        for (int i = length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char temp = password[i];
            password[i] = password[j];
            password[j] = temp;
        }

        return password;
    }

    @Override
    public char[] perform(CmDataMap param) {
        String type = param.getString("type", "random");

        if ("fixed".equals(type)) {
            // 예제 규칙이다. 어떻게 할지는 정책을 새워 적용한다.
            String oid = param.getString("oid");

            CmUserInfo userInfo = userInfoInterService.get(oid);

            if (userInfo == null) {
                throw new CmException(CmErrorCode.USER_NOT_REGISTER);
            }

            String fixedValue = param.getString("fixedValue", "_");

            String prifex = "_".equals(fixedValue) ? DateUtil.toYMD() : fixedValue;

            String value = prifex + userInfo.getUserId();

            return value.toCharArray();
        }

        return generateTempPassword(20);
    }
}
