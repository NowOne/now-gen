package com.nowone.cm.passwd;

import com.nowone.cm.crypto.constant.CryptoEnum;

public class PasswdConst {

    private PasswdConst() {}

    // 지원 가능 알고리즘
    public static final String MD5 = CryptoEnum.MD_MD5;
    public static final String SHA_1 = CryptoEnum.MD_SHA1;
    public static final String SHA_256 = CryptoEnum.MD_SHA256;
    public static final String SHA_384 = CryptoEnum.MD_SHA384;
    public static final String SHA_512 = CryptoEnum.MD_SHA512;
    public static final String NONE = "NONE";

    public static final String HEX = "HEX";
    public static final String BASE64 = "BASE64";
    public static final String BASE64URL = "BASE64URL";

    public static final String DEFAULT_PASSWD_ENCODER = "_DEFAULT_PW_ENCODER_";
    public static final String USER_PASSWD_ENCODER = "_USER_PW_ENCODER_";
    public static final String ADMIN_PASSWD_ENCODER = "_ADMIN_PW_ENCODER_";
}
