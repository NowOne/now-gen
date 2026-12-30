package com.nowone.cm.constant;

public class CmParam {

    protected CmParam() {}

    public static final String ERROR = "error";
    public static final String ERROR_MSG = "error_msg";
    public static final String ERROR_PARAM = "error_pm";

    public static final String CLIENT_API_INFO = "clt_api_if"; // 클라이언트 API 정보

    public static final String CORP_ID = "corpuid"; // 회사 아이디

    public static final String AUTH_METHOD = "auth_mtd"; // auth_method, IDPW, ALK
    public static final String USER_OID = "user_oid"; // userId
    public static final String USER_ID = "user_id"; // userId
    public static final String USER_PW = "pw"; // password
    public static final String USER_ID_ENC = "user_id_enc"; // userId encrypt
    public static final String USER_PW_ENC = "pw_enc"; // password encrypt
    public static final String USER_NEW_PW = "newpw"; // new password
    public static final String USER_NEW_PW_ENC = "newpw_enc";
    public static final String WITH_USER_INFO = "w_user_inf"; // true 시 userinfo 같이 돌려준다.
    public static final String TAB_ID = "p_bds_kidb"; // browser window tabid
    public static final String IS_ENC_BY_SERVER_KEY = "isencbsk"; // 공개키 암호화 여부
    public static final String LOGIN_FAIL_COUNT = "loginFailCount"; // 비밀번호 실패 횟수
    public static final String MAX_FAIL_COUNT = "maxFailCount"; // 사용자 잠김 비밀번호 실패 최대 횟수
    public static final String IS_ADMIN = "isa_dm"; // 관리자 여부

    public static final String AUTH_CHECK_ONLY = "ahck_only"; // login 성공여부만 검사 (outh_code token 관여 하지 않음 );

    public static final String REMOTE_IP = "remote_ip";
    public static final String STATE = "state";
    public static final String NONCE = "nonce";
    public static final String CLIENT_OID = "client_oid"; // client oid
    public static final String CLIENT_ID = "client_id"; // client id
    public static final String CLIENT_SECRET = "client_secret"; // client secret
    public static final String REDIRECT_URI = "redirect_uri"; // redirect_uri
    public static final String AUTH_CODE = "code"; // oath code
    public static final String PUBLIC_KEY = "rserpubk"; // public key 토큰  base64
    public static final String CSRF = "c_r_t"; // csrf 토큰 파리미터
    // PKCE(Proof Key for Code Exchange)
    public static final String CODE_VERIFIER = "code_verifier";
    public static final String CODE_CHALLENGE = "code_challenge"; // twofact id
    public static final String CODE_CHALLENGE_METHOD = "code_challenge_method"; // twofact id
    public static final String TOKEN_LOGIN_TYPE = "tkn_type"; // "normal, mobile" 두 경의  max age를 다르게 설정

    public static final String SYM_KEY = "symka"; // 대칭키 파라미터
    public static final String SYM_KEY_ALGO = "symka_ea"; // 대칭키 파라미터 알고리즘
    public static final String ENC_SYM_KEY = "encsymka"; // 암호화 된 대칭키 파라미터
    public static final String ENC_SYM_KEY_HASH = "encsymkash"; // 암호화 된 대칭키 파라미터 hash
    public static final String SYM_KEY_DURATION = "symkdue"; // 대칭키 사용기간
    public static final String ENCRYPT_DATA = "enc_d_a"; // 대칭키로 암호화된 데이타
    public static final String ENCRYPT_DATA_MAC = "enc_d_a_m"; // 대칭키로 암호화된 데이타 MAC
    public static final String ENCRYPT_PREFIX = "p_e_p"; // 서버에 저장하는 post fix
    public static final String ENCRYPT_SIGN_MSG = "encsmda"; // 암호화된 sign 문자열
    public static final String SERVER_KEY_ID = "rserkid"; // 서버키 아이디
    public static final String SERVER_SIGN_KEY_ID = "rsersnkid"; // 서버키 Sign key 아이디

    // 대체 인증
    public static final String ALK_TYPE = "alk_type"; // alk type 요청 종류
    public static final String ALK_SITE = "alk_site"; // alk site 요청 (normal. naver. google)
    public static final String ALK_ID = "alk_id"; // alk 고유 아이디
    public static final String ALK_ID_ENC = "alk_id_enc"; // alk 고유 아이디 암호화
    public static final String ALK_REQUEST = "alk_req"; // alk 요청 타입 register,

    public static final String SID = "p_sid"; // BDS 로그인 세션
    public static final String TOKEN = "token"; // id token
    public static final String ID_TOKEN = "id_token"; // id token
    public static final String ID_TOKEN_HINT = "id_token_hint"; // id token hint
    public static final String ID_TOKEN_EXPIRES_IN = "idt_expires_in";
    public static final String TOKEN_TYPE = "token_type";
    public static final String IDTOKEN_EXPIRES_IN = "idt_expires_in"; // id token을 사용자가 파라미터로 전달하는 expired time
    public static final String OAUTH_EXPIRES_IN = "expires_in";
    public static final String ONCE_ID = "onceid"; // twofact id

    public static final String SCOPE = "scope"; // scope
    public static final String ACCESS_TOKEN = "access_token"; // oauth access token
    public static final String REFRESH_TOKEN = "refresh_token";
    public static final String GRANT_TYPE = "grant_type"; // grant_type
    public static final String RESPONSE_TYPE = "response_type"; // response_type
    public static final String RESPONSE_MODE = "response_mode"; // response_mode 'form_post' or 'fragment'
    public static final String ACCESS_TYPE = "access_type"; // online, offline
    public static final String TOKEN_TYPE_HINT = "token_type_hint"; // access_token, refresh_token

    public static final String IS_CLIENT_API = "iscltapi"; // client api 호출 여부 Y, N
    public static final String GEN_TIME = "tgentme"; // 호출 시간

    public static final String TWO_FACTOR_CHECK = "tf_bol"; // 2차 인증 여부
    public static final String TWO_FACTOR_VALUE = "tf_val"; // 2차 인증 값
    public static final String TWO_FACTOR_VALUE_ENC = "tf_val_enc"; // 2차 인증 암호화 값

    public static final String PARAM_CM_CACHE_GROUP_ID = "cm_cg_id"; // cm cache의 그룹 아이디

    // otp
    public static final String OTP_CODE = "otp_code";

    // session
    public static final String SESSION_HTTP_PARAM_MAP = "ss_hpp_map"; // session에  저장 되어 있는 정보 http parameter map
    public static final String SESSION_HTTP_PARAM_MAP_TIME =
            "ss_hpp_map_time"; // session에  저장 되어 있는 정보 http parameter map 저장 시간

    public static final String CHANGE_PW = "cg_pw"; //  비밀번호 변경 여부
    public static final String REDIRECT_URL = "r_ul"; //  redirect url
    public static final String REDIRECT_URL_TYPE = "r_ul_ty"; // redirect url type
}
