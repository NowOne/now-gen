package com.nowone.cm.token.jwt.constant;

public class JwtConst {

    private JwtConst() {}

    public static final String JWT_TYPE_VALUE = "JWT";

    /** JWT header type 무조건 : JWT */
    public static final String JWT_TYP = "typ";

    /** sign 알고리즘 */
    public static final String JWT_ALG = "alg";

    /** 토큰 발급자 (issuer) idp url or 고유 아이디  */
    public static final String JWT_ISS = "iss";

    /** 토큰 제목 (subject) 사용자 고유번호 */
    public static final String JWT_SUB = "sub";

    /** 토큰 대상자: client id (audience) */
    public static final String JWT_AUD = "aud";

    /** 만료 시각: 초 단위 NumericDate(예: 1480849147.370). payload 필수이며 현재 시각과 같거나 이전이면 만료다. */
    public static final String JWT_EXP = "exp";

    /** 활성 시각: 초 단위 NumericDate(예: 1480849147.370). payload에 있으면 검사하며 현재 시각과 같을 때부터 활성이다. */
    public static final String JWT_NBF = "nbf";

    /** 발급 시각(issued at): 초 단위 NumericDate(예: 1480849147.370). 업무 의미와 토큰 age 검사는 상위 책임이다. */
    public static final String JWT_IAT = "iat";

    /** JWT의 고유 식별자로서, 주로 중복적인 처리를 방지하기 위하여 사용됩니다. 일회용 토큰에 사용하면 유용합니다. */
    public static final String JWT_JTI = "jti";

    //// JWK
    /** key type : RSA,  EC(Elliptic Curve)  */
    public static final String JWK_KTY = "kty";

    /** RSA modulus  */
    public static final String JWK_N = "n";

    /** RSA public exponent  */
    public static final String JWK_E = "e";

    /** EC 곡선 이름. */
    public static final String JWK_CRV = "crv";

    /** EC 공개점의 고정 폭 x 좌표. */
    public static final String JWK_X = "x";

    /** EC 공개점의 고정 폭 y 좌표. */
    public static final String JWK_Y = "y";

    /** AKP 알고리즘이 정의한 raw 공개키. */
    public static final String JWK_PUB = "pub";

    /** key 아이디,  key rolling이 일어나는 시점에는 여러개의 key들이 동시에 존재할 수 있다. 이때 각 key를 구분짓기 위해서 unique한 값으로 설정하여 사용 */
    public static final String JWK_KID = "kid";

    /** 어떤 알고리즘을 적용하는데 이 key를 사용할 것인지를 명시  */
    public static final String JWK_ALG = "alg";

    /** 퍼블릭 키가 어떤 용도로 사용되는지 명시   sig (signature)  enc (encryption)  */
    public static final String JWK_USE = "use";

    //// Open id
    /** 인증이 발생한 시간 */
    public static final String OPENID_AUTH_TIME = "auth_time";

    /** state와 비슷한 기능 (한번만 쓰고 버리는 난수(랜덤한 수)를 의미) */
    public static final String OPENID_NONCE = "nonce";

    /** 같이 발급한 access token의 hash 값 */
    public static final String OPENID_AT_HASH = "at_hash";

    /** 같이 발급한 authorization code의 hash 값 */
    public static final String OPENID_C_HASH = "c_hash";

    public static final String OPENID_EMAIL = "email";
    public static final String OPENID_EMAIL_VERIFIED = "email_verified";

    public static final String OPENID_PHONE_NUMBER = "phone_number";
    public static final String OPENID_PHONE_NUMBER_VERIFIED = "phone_number_verified";

    public static final String OPENID_PROFILE_NAME = "name";
    public static final String OPENID_PROFILE_FAMILY_NAME = "family_name";
    public static final String OPENID_PROFILE_GIVEN_NAME = "given_name";
    public static final String OPENID_PROFILE_MIDDLE_NAME = "middle_name";
    public static final String OPENID_PROFILE_NICKNAME = "nickname";
    public static final String OPENID_PROFILE_PREFERRED_USERNAME = "preferred_username";
    public static final String OPENID_PROFILE_PROFILE = "profile";
    public static final String OPENID_PROFILE_PICTURE = "picture";
    public static final String OPENID_PROFILE_WEBSITE = "website";
    public static final String OPENID_PROFILE_GENDER = "gender";
    public static final String OPENID_PROFILE_BIRTHDATE = "birthdate";
    public static final String OPENID_PROFILE_ZONEINFO = "zoneinfo";
    public static final String OPENID_PROFILE_LOCALE = "locale";
    public static final String OPENID_PROFILE_UPDATED_AT = "updated_at";

    //// Oauth2
    public static final String OAUTH_SCOPE = "scope";

    public static final String OAUTH_CLIENT_ID = "client_id";

    public static final String OAUTH_TOKEN_TYPE = "token_type";

    public static final String OAUTH_EXPIRES_IN = "expires_in";

    public static final String OAUTH_ACCESS_TYPE = "access_type";

    public static final String OAUTH_TOKEN_ACTIVE = "active";

    //// custom
    /** 검사용 ip */
    public static final String BDS_IP = "bds:ip";

    public static final String BDS_OAUTH_INFO_ID = "bds:oauth_token_id";

    public static final String BDS_TOKEN_RES_TYPE = "bds:token_res_type";

    /** 토큰 정보 공유  아이디 */
    public static final String BDS_SID = "bds:sid";

    /** 토큰 정보 공유  아이디 */
    public static final String BDS_USERID = "bds:userId";

    /** 암호호된 데이타 */
    public static final String BDS_ENCDA = "bds:encda";

    /** 이 서버에서 발행한 토큰 여부 검사 */
    public static final String BDS_CHKHS = "bds:chkhs";

    /** key salt */
    public static final String BDS_ENC_RANDOM = "bds:encrd";
}
