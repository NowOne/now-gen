package com.nowone.cm.client;

public class ApiConfigConst {

    protected ApiConfigConst() {}

    /** sso server url */
    public static final String SERVER_URL = "server.url";

    /** agent version */
    public static final String AGENT_VERSION = "agent.version";

    /** server public key */
    public static final String SERVER_PUBLIC_KEY = "server.public.key";

    /** server public key id */
    public static final String SERVER_PUBLIC_KID = "server.public.kid";

    /** server public key algo */
    public static final String SERVER_PUBLIC_ALGO = "server.public.algo";

    /** server sign key */
    public static final String SERVER_SIGN_KEY = "server.sign.key";

    /** server sign key id */
    public static final String SERVER_SIGN_KID = "server.sign.kid";

    /** server sign algo */
    public static final String SERVER_SIGN_ALGO = "server.sign.algo";

    /** server public key */
    public static final String SERVER_PUBLIC = "server.public";

    /** oauth client id */
    public static final String CLIENT_ID = "client.id";

    /** oauth clinet secret */
    public static final String CLIENT_SECRET = "client.secret";

    /** oauth clinet enc secret  */
    public static final String CLIENT_ENC_SECRET = "client.enc.secret";

    /** oauth clinet sn bdskisv */
    public static final String CLIENT_SN_BDSKISV = "client.sn.bdskisv";

    /**  clinet info path */
    public static final String CLIENT_INFO_PATH = "client.info.path";

    /** 암호화된 secret */
    public static final String YEKST_HASH = "custapp.yeksthash";

    /** cookie domain */
    public static final String COOKIE_DOMAIN = "cookie.domain";

    /** cookie max age */
    public static final String COOKIE_MAX_AGE = "cookie.max.age";

    /** cookie path */
    public static final String COOKIE_PATH = "cookie.path";

    /** 쿠키 이름들  */
    public static final String COOKIE_NAMES = "cookie.names";

    /** connection time out */
    public static final String CONN_TIME_OUT = "connection.time.out";

    /** 대칭키 갱신 기간 */
    public static final String SYM_KEY_DURATION = "sym.key.duration";

    /** self signed ssl일 경우 ssl 처리  */
    public static final String IS_IGNORE_SSL = "is.ignore.ssl";

    /** client jdk1.6에서 server jdk1.8일 경우 Could not generate DH keypair exception 발생시 처리 */
    public static final String IS_EXCLUDED_CIPHER_SUITES = "is.excluded.cipher.suites";

    /** ssl 검사 하지 않믕(테스트 용도로 사용) */
    public static final String IS_DISABLE_SSL_VERIFICATION = "is.disable.ssl.verification";

    /** self signed시 ssl protocal */
    public static final String SSL_PROTOCOL = "ssl.protocol";

    /** self signed시 cert 파일 위치 */
    public static final String SSL_CERT_FILE_PATH = "ssl.cert.file.path";

    /** hostname 목록  sso.nowone.com, test.test.com */
    public static final String SSL_HOST_LIST = "ssl.host.list";

    /** 주고 받는 데이타 암호화 여부  */
    public static final String IS_ENCRYPT = "is.encrypt";

    /** 비동기 호출 여부  */
    public static final String IS_ASYNC = "is.async";

    /** 브라우저의  remote ip를 보낼지 여부  */
    public static final String IS_REMOTE_IP = "is.remote.ip";

    /** crypto service 종류, default, dream_java  */
    public static final String CRYPTO_SERVICE = "crypto.service";

    /** crypto service class name   */
    public static final String CRYPTO_SERVICE_CLASSNAME = "crypto.service.classname";

    /** action server가 있으면 reflect 이용   */
    public static final String ACTION_SERVICE = "action.service";

    /** action service class name   */
    public static final String ACTION_SERVICE_CLASSNAME = "action.service.classname";

    /** crypto servece 기본 인코딩 (HEX, BASE64URL, BASE64) */
    public static final String CRYPTO_ENCODING = "crypto.encoding";

    /** init key service class name   */
    public static final String INITKEY_SERVICE_CLASSNAME = "initkey.service.classname";

    /** init key algorithm */
    public static final String INITKEY_ALG = "initkey.alg";

    /** self 테스트 점검 시간(분) */
    public static final String SELF_TEST_PERIOD = "self.test.period";

    /**  client event log path */
    public static final String EVENT_LOG_PATH = "event.log.path";

    /* URL 설정  ================================= */

    /** 사용자 검사하고 정보를 되돌려 준다. */
    public static final String URL_API_CHECK_AND_USER_INFO = "url.api.check.and.userinfo";

    /** 사용자를 동기화 한다 */
    public static final String URL_API_SYNC_USER_INFO = "url.api.sync.userinfo";

    /** sso 사용할 키를  public key를 받을 주소 */
    public static final String URL_API_PUBLIC_KEY = "url.api.public.key";

    /** jwk 형식의  public key를 받을 주소  */
    public static final String URL_API_PUBLIC_JWKS = "url.api.public.jwks";

    /** 서버 유효성 검사 */
    public static final String URL_API_SERVER_VALID = "url.api.server.valid";

    /** audit log 보내주는 url */
    public static final String URL_API_AUDIT_LOG = "url.api.audit.log";

    /** gpki id 등록 */
    public static final String URL_API_REGISTER_GPKI = "url.api.register.gpki";

    /** gpki 로그인 */
    public static final String URL_API_LOGIN_GPKI = "url.api.login.gpki";

    /** 로그인 여부 검사 */
    public static final String URL_API_SSO_LOGIN_CHECK = "url.api.sso.login.check";

    /** 사용자 선택 옵션 변경 */
    public static final String URL_API_SSO_CHANGE_USER_OPT = "url.api.sso.change.user.opt";

    /** alk 사용자 등록 변경 */
    public static final String URL_API_REGISTER_ALK_USER = "url.api.register.alk.user";

    /** static crypt seed 값   */
    public static final String STATIC_CRYPTO_SEED = "static.crypto.seed";
}
