package com.nowone.common.dto;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * 감사로그
 */
public class AuditLog {

    public static final String CTX_LOG_NAME = "CTX_LOG_NAME_";
    public static final String CTX_REQEUST_ID = "CTX_REQEUST_ID_";

    @Getter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DTO implements Serializable {
        private static final long serialVersionUID = 1L;

        private String requestId; // 요청 아이디

        // 이벤트 타입
        private String eventType;

        // 성공 실패 여부
        @Builder.Default
        private boolean success = true;

        private String userOid;

        private String userId;

        private String clientOid;

        private String clientId;

        private String accessIp;

        private String serverIp;

        @Builder.Default
        private long eventTime = 0L;

        // entity에 데이타 고유 아이디, 토큰 등
        private String entityData;

        private String eventNote;

        // 메세지 이름
        private String nameMsgId;

        // 다국어 메세지
        private String msgId;

        // 다국어 메세지 파라미터
        private String[] msgArgs;
    }

    /**
     * 이벤트 종류
     */
    public static class Event {
        public static final String SERVER_START = "SERVER_START";
        public static final String SERVER_STOP = "SERVER_STOP";

        public static final String USER_LOGOUT = "USER_LOGOUT"; // 사용자 로그 아웃
        public static final String ADMIN_LOGOUT = "ADMIN_LOGOUT"; // Admin 로그 아웃

        public static final String USER_AUTH = "USER_AUTH"; // 사용자 인증 (성공, 실패)
        public static final String USER_CHANGE_PW = "USER_CHANGE_PW"; // 사용자 비밀번호 변경
        public static final String USER_SESSION_EXPIRED = "USER_SESSION_EXPIRED"; // 사용자 세션 종료
        public static final String USER_LOCK = "USER_LOCK"; // 사용자 잠금(인증 실패 최대 도달 및 대응)
        public static final String USER_WAKEUP = "USER_WAKEUP"; // 휴먼 계정을 푼다.
        public static final String USER_UNLOCK = "USER_UNLOCK"; // 사용자 잠금 해제
        public static final String USER_ADD = "USER_ADD"; // 사용자 등록
        public static final String USER_EDIT = "USER_EDIT"; // 사용자 수정
        public static final String USER_REMOVE = "USER_REMOVE"; // 사용자 삭제

        public static final String ADMIN_AUTH = "ADMIN_AUTH"; // 관리자 인증 (성공, 실패)
        public static final String ADMIN_CHANGE_PW = "ADMIN_CHANGE_PW"; // 관리자 비밀번호 변경
        public static final String ADMIN_SESSION_EXPIRED = "ADMIN_SESSION_EXPIRED"; // 관리자 세션 종료
        public static final String ADMIN_LOCK = "ADMIN_LOCK"; // 관리자 점검 해제(인증 실패 최대 도달 및 대응)
        public static final String ADMIN_UNLOCK = "ADMIN_UNLOCK"; // 관리자 잠검 해제
        public static final String ADMIN_ADD = "ADMIN_ADD"; // 관리자 등록
        public static final String ADMIN_EDIT = "ADMIN_EDIT"; // 관리자 수정
        public static final String ADMIN_REMOVE = "ADMIN_REMOVE"; // 관리자 삭제
        public static final String ADMIN_ROLE_CHANGED = "ADMIN_ROLE_CHANGED"; // 권한 변경

        public static final String CSRF_TOKEN_GEN = "CSRF_TOKEN_GEN"; // 인증 토큰 생성 (성공, 실패)
        public static final String CSRF_TOKEN_VERIFY = "CSRF_TOKEN_VERIFY"; // 인증 토큰 적합성 검증 (성공, 실패)
        public static final String CSRF_TOKEN_EXPIRE = "CSRF_TOKEN_EXPIRE"; // 인증 토큰 파기 (성공, 실패)

        public static final String INTEGRITY_VERIFY = "INTEGRITY_VERIFY"; // 무결성 검증

        public static final String SYM_KEY_GEN = "SYM_KEY_GEN"; // 대칭 암호키 생성
        public static final String SYM_KEY_EXPIRE = "SYM_KEY_EXPIRE"; // 대칭 암호키 파기
        public static final String SYM_ENCRYPT = "SYM_ENCRYPT"; // 대칭키 암호화
        public static final String SYM_DECRYPT = "SYM_DECRYPT"; // 대칭키 복호화.

        public static final String PKI_KEY_GEN = "PKI_KEY_GEN"; // 비대칭 암호키 생성
        public static final String PKI_KEY_EXPIRE = "PKI_KEY_EXPIRE"; // 비대칭 암호키 파기
        public static final String PKI_ENCRYPT = "PKI_ENCRYPT"; // 비대칭키 암호화
        public static final String PKI_DECRYPT = "PKI_DECRYPT"; // 비대칭키 복호화.

        public static final String MAC_GEN = "MAC_GEN"; // 맥 생성
        public static final String MAC_VERIFY = "MAC_VERIFY"; // 맥 검증

        public static final String SIGN_GEN = "SIGN_GEN"; // 사인 생성
        public static final String SIGN_VERIFY = "SIGN_VERIFY"; // 사인 검증

        public static final String MSG_ENCRYPT = "MSG_ENCRYPT"; // Message 암호화 (api 사용시)
        public static final String MSG_DECRYPT = "MSG_DECRYPT"; // Message 복호화 (api 사용시)

        public static final String SERVER_KEY_ADD = "SERVER_KEY_ADD"; // 서버키 생성
        public static final String SERVER_KEY_ENABLED = "SERVER_KEY_ENABLED"; // 서버키 사용가능
        public static final String SERVER_KEY_EXPIRED = "SERVER_KEY_EXPIRED"; // 서버키  파기
        public static final String SERVER_KEY_SEND = "SERVER_KEY_SEND"; // 서버키  client 보냄

        public static final String SCHEDULER_EXEC = "SCHEDULER_EXEC"; // 스케줄러 실행 결과

        public static final String IP_FILTER_ADD = "IP_FILTER_ADD"; // 접근 허용 IP 등록
        public static final String IP_FILTER_EDIT = "IP_FILTER_EDIT"; // 접근 허용 IP 수정
        public static final String IP_FILTER_REMOVE = "IP_FILTER_REMOVE"; // 접근 허용 IP 삭제
        public static final String IP_FILTER_BLOCKED = "IP_FILTER_BLOCKED"; // 접근 허용 IP 삭제

        public static final String CONFIG_EDIT = "CONFIG_EDIT"; // 설정 수정

        public static final String CLIENT_VERIFY = "CLIENT_VERIFY"; // client 검정 (성공, 실패)
        public static final String CLIENT_ADD = "CLIENT_ADD"; // client(agent) 등록
        public static final String CLIENT_EDIT = "CLIENT_EDIT"; // client(agent) 수정
        public static final String CLIENT_REMOVE = "CLIENT_REMOVE"; // client(agent) 삭제
        public static final String CLIENT_CHANGE_SECRET = "CLIENT_CHANGE_SECRET"; // client secret 변경

        public static final String CLIENT_URI_ADD = "CLIENT_URI_ADD"; // client(agent) uri 등록
        public static final String CLIENT_URI_EDIT = "CLIENT_URI_EDIT"; // client(agent) uri 수정
        public static final String CLIENT_URI_REMOVE = "CLIENT_URI_REMOVE"; // client(agent) uri 삭제

        public static final String CRYPTO_LIB_TEST = "CRYPTO_LIB_TEST"; // 암호화 모듈 테스트 실행 결과

        public static final String CLIENT_API_VALID = "CLIENT_API_VALID"; // client api validate 검사
        public static final String CLIENT_API_CRYPTO_LIB_TEST =
                "CLIENT_API_CRYPTO_LIB_TEST"; // client api 암호화 모듈 테스트 실행 결과

        public static final String AUDIT_LOG_REMOVED = "AUDIT_LOG_REMOVED"; // 저장소 임계치 포화로 로그 삭제
        public static final String AUDIT_LOG_WARN = "AUDIT_LOG_WARN"; // 저장소 임계치 도달
    }
}
