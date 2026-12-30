package com.nowone.web.http.action;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.common.inter.PasswordInterService;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

/** 비밀번호 변경 중 복호화한 필드의 생명주기를 관리한다. */
public final class PasswordChange {
    private PasswordChange() {}

    /** 요청에서 암호문 두 개만 고르고 키가 있을 때만 솔루션의 복호화기를 호출한다. */
    public static Map<String, byte[]> decrypt(
            Function<String, String> parameter,
            BiFunction<Map<String, String>, String, Map<String, byte[]>> decryptor) {
        String key = parameter.apply(CmParam.ENC_SYM_KEY);
        if (StringCheck.isEmpty(key)) return Collections.emptyMap();

        Map<String, String> fields = new HashMap<>();
        fields.put(CmParam.USER_PW_ENC, parameter.apply(CmParam.USER_PW_ENC));
        fields.put(CmParam.USER_NEW_PW_ENC, parameter.apply(CmParam.USER_NEW_PW_ENC));
        return decryptor.apply(fields, key);
    }

    /** 성공·실패와 관계없이 호출자가 넘긴 평문 바이트와 변환한 문자를 모두 지운다. */
    public static void apply(PasswordInterService passwordInterService, CmUserInfo user, Map<String, byte[]> fields) {
        Objects.requireNonNull(fields, "fields");
        char[] current = null;
        char[] next = null;
        try {
            current = ByteUtil.bytesToChars(fields.get(CmParam.USER_PW_ENC));
            next = ByteUtil.bytesToChars(fields.get(CmParam.USER_NEW_PW_ENC));
            passwordInterService.changePassword(user.getOid(), current, next);
        } finally {
            ClrUtil.clear(current);
            ClrUtil.clear(next);
            fields.values().forEach(ClrUtil::clear);
        }
    }
}
