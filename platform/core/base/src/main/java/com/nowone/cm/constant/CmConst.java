package com.nowone.cm.constant;

import java.util.List;

/**
 * 프로그램 내부에서 사용하는 문자열 상수
 */
public class CmConst {

    protected CmConst() {}

    // Y/N 플래그
    public static final String YES = "Y";
    public static final String NO = "N";

    // true/false 문자열
    public static final String TRUE = "true";
    public static final String FALSE = "false";

    // 시간 관련
    public static final long MILLIS_PER_DAY = 86_400_000L;
    public static final long INITIAL_TIME = 0L;

    // MDC Log Key
    public static final String MDC_KEY = "_MDC_KEY_";
    public static final String MDC_REQUEST_ID = "REQUEST_ID";
    public static final String MDC_SESSION_ID = "SESSION_ID";
    public static final String MDC_REMOTE_IP = "REMOTE_IP";
    public static final String MDC_COMP_OID = "COMP_OID";
    public static final String MDC_USER_OID = "USER_OID";
    public static final String MDC_USER_ID = "USER_ID";
    public static final String MDC_CLIENT_OID = "CLIENT_OID";
    public static final String MDC_CLIENT_ID = "CLIENT_ID";
    public static final String MDC_SERVER_NAME = "SERVER_NAME";
    public static final String MDC_REQUEST_URL = "REQUEST_URL"; // url
    public static final String MDC_REQUEST_METHOD = "REQUEST_METHOD"; // GET, POST ...
    public static final String MDC_SERVER_IP = "SERVER_IP";

    // Client 관련
    public static final String CT_AUTH_URL = "AUTH_URL"; // client auth url
    public static final String CT_AUTH_RESULT = "AUTH_RESULT"; // client auth result

    public static final String CACHE_COMMON_GROUP = "_COMMON_GROUP_";

    public static final String FORM_KEY_PAIR = "FORM_KEY_PAIR";
    public static final String FORM_PUBLIC_KEY = "PUBK";
    public static final String FORM_PRIVATE_KEY = "PRIK";

    public static final String AUTH_QUERY_PARAM = "AUTH_QUERY"; // auth url query parameter 저장
    public static final String CORP_CONFIG = "CORP_CONFIG"; // 회사별 설정
    public static final String CORP_COMP_OID = "CORP_COMP_OID"; // 회사별 oid
    public static final String CORP_MODEL = "CORP_MODEL"; // 회사 model

    // RequestContext
    public static final String HEADER = "X-Tenant-Id";
    // public static final String DEFAULT_SCHEMA = "DEFAULT_SCHEMA";
    public static final String SESSION_COMPOID = "SESS_COMP_OID";
    public static final String SESSION_SCHEMA = "SESS_SCHEMA_ID";

    /**
     * 테넌트 설정 값
     * @author nowone
     *
     */
    public static class Tenant {
        public static final String NO_SCHEMA = "__NO_SCHEMA__";

        public static final String NO_TENANT = "__NO_TENANT__";

        public static boolean isNoSchema(String s) {
            return s == null || s.isBlank() || NO_SCHEMA.equals(s);
        }
    }

    /**
     * 에러 메세지 타입
     * @author nowone
     *
     */
    public static class ErrorMsgType {
        public static final String DEFAULT = "DEFAULT";
        public static final String SIMPLE = "SIMPLE";
    }

    public List<String> allErrorMsgType() {
        return List.of(ErrorMsgType.DEFAULT, ErrorMsgType.SIMPLE);
    }

    /**
     * 아이템의 상태
     * @author nowone
     *
     */
    public static class ItemStatus {
        public static final String ENABLED = "ENABLED"; // 사용가능
        public static final String DISABLED = "DISABLED"; // 사용 불가능
        public static final String TRASHED = "TRASHED"; // 휴지통
        public static final String DELETED = "DELETED"; // 삭제됨

        public static String fromUseYn(String useYn) {
            return CmConst.YES.equals(useYn) ? ItemStatus.ENABLED : ItemStatus.DISABLED;
        }

        public static List<String> listUseYn(String useYn) {
            return CmConst.YES.equals(useYn) ? listUseY() : listUseN();
        }

        public static List<String> listUseY() {
            return List.of(ItemStatus.ENABLED);
        }

        public static List<String> listUseN() {
            return List.of(ItemStatus.DISABLED, ItemStatus.TRASHED, ItemStatus.DELETED);
        }

        /**
         * itemStatus 문자열이 문자열 상수 값이 있는지 여부
         * @param itemStatus
         * @return
         */
        public static boolean isExist(String itemStatus) {
            if (itemStatus == null) {
                return false;
            }

            if (ItemStatus.ENABLED.equals(itemStatus)
                    || ItemStatus.DISABLED.equals(itemStatus)
                    || ItemStatus.TRASHED.equals(itemStatus)
                    || ItemStatus.DELETED.equals(itemStatus)) {
                return true;
            }

            return false;
        }
    }

    public static List<String> allItemStatus() {
        return List.of(ItemStatus.ENABLED, ItemStatus.DISABLED, ItemStatus.TRASHED, ItemStatus.DELETED);
    }

    // 사용자 타입
    public static class UserType {
        public static final String USER = "USER"; // 일반 사용자
        public static final String ADMIN = "ADMIN"; // 관리자
    }

    /**
     * 전체 사용자 유형 목록을 반환한다.
     *
     * @return 일반 사용자와 관리자 유형을 각각 한 번씩 담은 목록
     */
    public List<String> allUserType() {
        return List.of(UserType.USER, UserType.ADMIN);
    }

    // auth code 발급 구분
    public static class AuthCodeType {
        public static final String TOKEN = "TOKEN"; // 토큰 발행
        public static final String CSRF = "CSRF"; // CSRF 검증
        public static final String ONCE_ID = "ONCE_ID"; // 로그인 확인 아이디
    }

    public List<String> allAuthCodeType() {
        return List.of(AuthCodeType.TOKEN, AuthCodeType.CSRF, AuthCodeType.ONCE_ID);
    }

    // 변수에 들어 갈수 있는 상수 값
    public static class LoginType {
        public static final String SSO = "SSO";
        public static final String OIDC = "OIDC";
        public static final String OAUTH = "OAUTH";
        public static final String SAML = "SAML";
    }

    public List<String> allLoginType() {
        return List.of(LoginType.SSO, LoginType.OIDC, LoginType.OAUTH, LoginType.SAML);
    }

    /**
     * public key type
     */
    public static class KeyPairType {
        public static final String DEFAULT = "DEFAULT"; // 기본 암호화
        public static final String SIGN = "SIGN"; // 사인
        public static final String WEB_FORM = "WEB_FORM"; // Form에서 암호화
    }

    public List<String> allKeyPairType() {
        return List.of(KeyPairType.DEFAULT, KeyPairType.SIGN, KeyPairType.WEB_FORM);
    }

    // authenticate method
    public static class AuthMethod {
        public static final String IDPW = "IDPW";
        public static final String ALK = "ALK";
        public static final String SNS = "SNS";
        public static final String LOGOUT = "LOGOUT";
    }

    public List<String> allAuthMethod() {
        return List.of(AuthMethod.IDPW, AuthMethod.ALK, AuthMethod.SNS, AuthMethod.LOGOUT);
    }

    // 변수에 들어 갈수 있는 상수 값
    public static class HrCodeType {
        public static final String GRADE = "GRADE"; // 직급 (9급 3호봉, 4호봉)
        public static final String POSITION = "POSITION"; // 직위 (사원, 과장, 부장 ...)
        public static final String JOB = "JOB"; // 직책, 직무  (파트장 실장 본부장, CFO, CEO)
        public static final String USER_TYPE = "USER_TYPE";
    }

    public List<String> allHrCodeType() {
        return List.of(HrCodeType.GRADE, HrCodeType.POSITION, HrCodeType.JOB, HrCodeType.USER_TYPE);
    }

    // authenticate method
    public static class IpGroupType {
        public static final String CLIENT = "CLIENT";
        public static final String COMMON = "COMMON";
        public static final String USER = "USER";
        public static final String ADMIN = "ADMIN";
    }

    public List<String> allIpGroupType() {
        return List.of(IpGroupType.CLIENT, IpGroupType.COMMON, IpGroupType.USER, IpGroupType.ADMIN);
    }

    /**
     * 상수 정의
     * @author nowone
     *
     */
    public static class Date {
        public static final long START_TIME = 0L;
        public static final long END_TIME = 4102441199000L; // 2099-12-31 23:59:59.000
    }

    public static class Event {
        public static final String ADD = "ADD"; // 입력
        public static final String EDIT = "EDIT"; // 수정
        public static final String REMOVE = "REMOVE"; // 삭제
        public static final String ROLLBACK = "ROLLBACK"; // 삭제
        public static final String SYNC = "SYNC"; // 동기화

        public static final String PATH_CHANGE = "PATH_CHANGE"; // 패스 변경
        public static final String USE_YN_CHANGE = "USE_YN_CHANGE"; // 사용여부 변경
    }

    /**
     * Entity
     */
    public static class Entity {
        public static final String RESOURCE = "RESOURCE";
        public static final String FOLDER = "FOLDER";
    }
}
