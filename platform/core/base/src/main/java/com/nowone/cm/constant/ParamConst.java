/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.constant;

public class ParamConst {

    protected ParamConst() {}

    /*
    	public static final String PARAM_ERROR = "error";
    	public static final String PARAM_ERROR_DESCRIPTION = "error_description";
    	public static final String PARAM_ERROR_PARAM = "errorParam";
    	public static final String PARAM_IS_ERROR_PAGE = "is_err_p"; // request.getRequestUri 가 아이날 에러 페이지로 보낸다.

    	public static final String PARAM_ERROR_TO_AFTER_LOGIN = "err_taln"; // error 발생시 after login으로
    	public static final String PARAM_REDIRECT_URI = "redirect_uri"; // redirect uri
    	public static final String PARAM_POST_LOGOUT_REDIRECT_URI = "post_logout_redirect_uri"; // logout redirect uri
    	public static final String PARAM_ONCE_ID = "onceid"; // twofact id

    	// PKCE(Proof Key for Code Exchange)
    	public static final String PARAM_CODE_VERIFIER = "code_verifier";
    	public static final String PARAM_CODE_CHALLENGE = "code_challenge"; // twofact id
    	public static final String PARAM_CODE_CHALLENGE_METHOD = "code_challenge_method"; // twofact id

    	public static final String PARAM_LOGIN_OID ="lgn_oid"; // 로그인한 사용자 아이디 ";
    	public static final String PARAM_HTTP_METHOD ="htp_mtd"; // http method "GET, POST .. ";
    	public static final String PARAM_IS_ADMIN ="isa_dm"; // 관리자 여부
        public static final String PARAM_STATE = "state";
        public static final String PARAM_NONCE = "nonce";
        public static final String PARAM_PROMPT = "prompt"; // none, login, consent, select_account
        public static final String PARAM_USER_ID = "user_id"; // userId
        public static final String PARAM_USER_ADMIN_ID = "adm_user_id"; // admin userId
        public static final String PARAM_USER_PW = "pw"; // password
        public static final String PARAM_USER_ID_ENC = "user_id_enc"; // userId encrypt
        public static final String PARAM_USER_PW_ENC = "pw_enc"; // password encrypt
        public static final String PARAM_USER_NEW_PW = "newpw"; // new password
        public static final String PARAM_USER_NEW_PW_ENC = "newpw_enc"; // new password  encrypt
        public static final String PARAM_CHANGE_PW_DELAY = "pw_dly"; // change password delay
        public static final String PARAM_REMOTE_IP = "remote_ip"; // remoteIP
        public static final String PARAM_CLIENT_ID = "client_id"; // client id
        public static final String PARAM_CLIENT_SECRET = "client_secret"; // client secret
        public static final String PARAM_REDIRECT_CLIENT_PARAMETER = "rd_c_p"; // clinet redirect 추가 파라미터
        public static final String PARAM_CLIENT_RANDOM = "p_cnt_rd"; // client random
        public static final String PARAM_SERVER_RANDOM = "p_svr_rd"; // server random
        public static final String PARAM_TOKEN = "token"; // header authorization token (sso token or access token 등등 )
        public static final String PARAM_WITH_USER_INFO = "w_user_inf"; // true 시 userinfo 같이 돌려준다.
        public static final String PARAM_LOGIN_CHECK = "ln_chk"; // 로그인 검사 url
        public static final String PARAM_USER_OPT = "p_uer_opt"; // 사용자 option 값
        public static final String PARAM_TAB_ID = "p_bds_kidb"; // browser window tabid
        public static final String PARAM_RESPONSE_MODE = "response_mode"; // response_mode 'form_post' or 'fragment'
        public static final String PARAM_TOKEN_LOGIN_TYPE = "tkn_type"; // "normal, mobile" 두 경의  max age를 다르게 설정
        public static final String PARAM_REDIRECT_URI_CHECK = "rdir_uri_chk"; // redirect uri 검사 여부

        public static final String PARAM_PW_CHANGE_REQUIRED ="p_c_r"; // 비밀번호 변경 필요

        public static final String PARAM_IS_ENC_BY_SERVER_KEY ="isencbsk"; // 공개키 암호화 여부


        public static final String PARAM_SYM_KEY = "symka"; // 대칭키 파라미터
        public static final String PARAM_ENC_SYM_KEY = "encsymka"; // 암호화 된 대칭키 파라미터
        public static final String PARAM_ENC_SYM_KEY_HASH = "encsymkash"; // 암호화 된 대칭키 파라미터 hash
    	public static final String PARAM_SYM_KEY_DURATION = "symkdue"; // 대칭키 사용기간
        public static final String PARAM_ENCRYPT_DATA = "enc_d_a"; // 대칭키로 암호화된 데이타
        public static final String PARAM_ENCRYPT_DATA_MAC = "enc_d_a_m"; // 대칭키로 암호화된 데이타 MAC
        public static final String PARAM_ENCRYPT_PREFIX = "p_e_p"; //서버에 저장하는 post fix
        public static final String PARAM_ENCRYPT_SIGN_MSG = "encsmda"; // 암호화된 sign 문자열
        public static final String PARAM_SERVER_KEY_ID = "rserkid"; // 서버키 아이디
        public static final String PARAM_SERVER_SIGN_KEY_ID = "rsersnkid"; // 서버키 Sign key 아이디

        public static final String PARAM_TWO_FACTOR_CHECK ="tf_bol"; // 2차 인증 여부
        public static final String PARAM_TWO_FACTOR_VALUE ="tf_val"; // 2차 인증 값
        public static final String PARAM_TWO_FACTOR_VALUE_ENC ="tf_val_enc"; // 2차 인증 암호화 값

        public static final String PARAM_ASYNC = "_b_asyn_"; // Async 시작
        public static final String PARAM_AUDIT_LOG ="adt_log"; // 감사 로그

        public static final String PARAM_CM_CACHE_GROUP_ID = "cm_cg_id"; // cm cache의 그룹 아이디

        public static final String PARAM_USER_AUTH_TYPE = "u_auth_ty"; // 사용자 로그인 방법(id pw, gpki)
        public static final String PARAM_GPKI_ID = "gpki_id"; // GPKI ID 정보

        public static final String PARAM_CLIENT_API_INFO = "clt_api_if"; // 클라이언트 API 정보

        public static final String PARAM_CORP_ID = "corpuid"; // 회사 아이디
        public static final String RESULT_USER_ID ="userId"; // 사용자 아이디
        public static final String RESULT_VALID ="valid"; // 유효한지 여부
        public static final String RESULT_USER_INFO ="userInfo"; // 사용자 정보 결과 이름
        public static final String RESULT_PW_CHANGE_REQUIRED ="p_c_r"; // 비밀번호 변경 필요
        public static final String RESULT_PW_CHANGE_URL ="p_c_r_url"; // 비밀번호 변경 필요 url
        public static final String RESULT_TWO_FACTOR_CHECK ="tf_bol"; // 2차 인증 여부
        public static final String RESULT_TWO_FACTOR_REQUIRED ="tf_c_r"; // 비밀번호 변경 필요
        public static final String RESULT_TWO_FACTOR_CHECK_URL ="tf_url"; // 2차 인증 검증 url
        public static final String RESULT_LOGIN_FAIL_COUNT ="loginFailCount"; // 로그인 실패 횟수
        public static final String RESULT_ENC_SYM_KEY = "encsymka"; // 암호화 된 대칭키 파라미터

        public static final String RESULT_SERVER_SIGN_DATA = "s_s_d"; // server sign data

        public static final String RESULT_SERVER_RANDOM = "p_svr_rd"; // server random
        public static final String RESULT_SERVER_PUBLIC_KEY = "rserpubk"; // 서버 공개키
        public static final String RESULT_SERVER_KEY_ID = "rt_rserkid"; // 서버키 아이디
        public static final String RESULT_SERVER_SIGN_KEY = "rsersink"; // 서버 Sing
        public static final String RESULT_SERVER_SIGN_KEY_ID = "rt_rsersinkid"; // Sign키 아이디
        public static final String RESULT_SERVER_SIGN_ALG = "rt_rsersinkalg"; // Sign키 알고리즘
        public static final String RESULT_JWK = "jwk"; // server 공개키 jwk

        public static final String RESULT_CLINET_VALID_CHECK_TIME = "rt_clt_vd_tm"; // client에서 서버 검사 주기(분)

        // cookie 설정
        public static final String RESULT_COOKIE_DOMAIN = "rt_cki_dn"; // 쿠키 도메인
        public static final String RESULT_COOKIE_PATH = "rt_cki_ph"; // 쿠키 path
        public static final String RESULT_COOKIE_MAXAGE = "rt_cki_ma"; // 쿠키 max age

        // cache 에 저장할 대칭키
        public static final String CACHE_SYM_KEY = "sym_k_a"; // 대칭키

        public static final String CACHE_SERVER_PUBLIC_KEY = "serpubk"; // 서버 공개키
        public static final String CACHE_SERVER_PRIVATE_KEY = "serprik"; // 서버 개인키
        public static final String CACHE_SERVER_ENCODE_TYPE = "serecot"; // 서버 인코딩 타입
        public static final String CACHE_SERVER_KEY_ID = "ch_rserkid"; // 서버키 아이디

        public static final String PARAM_IS_CLIENT_API = "iscltapi"; // client api 호출 여부 Y, N
        public static final String PARAM_GEN_TIME = "tgentme"; // 호출 시간

        public static final String SESSION_INFO_MAP = "ss_inf_map"; // session에 저장 되어 있는 정보 map

        public static final String SESSION_HTTP_PARAM_MAP = "ss_hpp_map"; // session에  저장 되어 있는 정보 http parameter map

        public static final String REQUEST_PARAM_MAP = "req_pr_map__"; // request parameter map

        public static final String SESSION_REDIRECT_URL = "ss_r_ul"; // session에 저장 되어 있는 redirect url
        public static final String SESSION_REDIRECT_URL_TYPE = "ss_r_ul_ty"; // session에 저장 되어 있는 redirect url type

        public static final String SESSION_AFTER_LOGIN_URL = "ss_afl_ul"; // session에 저장 되는 login 후에 redirect url

        public static final String SESSION_SCRIPT_KEY_PAIR = "ss_s_key_pair"; // 세션에 저장된 공개키 비밀키
        public static final String SESSION_SCRIPT_KEY_PAIR_PUBLIC_STRING = "ss_s_key_pair_pub_str"; // 세션에 저장된 공개키 문자열

        public static final String SESSION_CHANGE_PW = "ss_cg_pw"; // 비밀번호 변경 여부


        public static final String LOGIN_USER_INFO = "login_userinfo_"; // 로그인한 사용자 정보

        public static final String CURRENT_USE = "cur_use"; // 쓰레드 로컬  사용여부
        public static final String CURRENT_LOCALE = "cur_local_"; // 현재 로케일 정보

        public static final String HEADER_CSRF = "X-BDS-CSRF-TOKEN";// csrf 토큰  header 파리미터
        public static final String HEADER_PUBLIC_KEY = "X-BDS-PUBLIC-KEY";// public key 토큰  header 파리미터
        public static final String PARAM_PUBLIC_KEY = "rserpubk";// public key 토큰  header 파리미터
        public static final String PARAM_CSRF = "c_r_t";		// csrf 토큰 파리미터
    	public static final String SESSION_CSRF_TOKEN = "ses_csrf_tn"; // csrf 토큰 세션

    	public static final String REQUEST_ATTR_IS_LOGIN = "_is_chk_lgn";  // 로그인 검사 여부
    	public static final String REQUEST_ATTR_USER_ID = "_at_user_id";   // 로그인한 사용자
    	public static final String REQUEST_ATTR_CHECK_TOKEN = "_at_chk_tkn"; // 토큰 검사

    	public static final String REQUEST_LOGIN_TYPE = "_req_lgn_ty"; // 로그인 타입

    	// alk type 요청 종류
        public static final String PARAM_ALK_TYPE="alk_type";

    	// alk site 요청 (normal. naver. google)
    	public static final String PARAM_ALK_SITE = "alk_site";

    	// alk 고유 아이디
    	public static final String PARAM_ALK_ID = "alk_id";

    	public static final String PARAM_ALK_ID_ENC = "alk_id_enc";

    	// alk  session 요청 종류 ( "register"
        public static final String PARAM_ALK_REQUEST="alk_req";

    	// sns 요청 state
    	public static final String PARAM_SESSION_SNS_STATE = "sns_state_";

    	// sns 요청 nonce
    	public static final String PARAM_SESSION_SNS_NONCE = "sns_nonce_";

        // custom 을 위한 attribute
        public static final String PARAM_ATTRIBUTE_RESPONSE_INFO = "req_attr_response_info";
    	public static final String PARAM_ATTRIBUTE_RESPONSE_DTO = "req_attr_response_dto";
        public static final String PARAM_ATTRIBUTE_REDIRECT_TYPE = "req_attr_redirect_type";
        public static final String PARAM_ATTRIBUTE_REDIRECT_URL = "req_attr_redirect_url";
        public static final String PARAM_ATTRIBUTE_REDIRECT_PROCESS_LOCAL = "req_attr_redirect_process_local";
    */
}
