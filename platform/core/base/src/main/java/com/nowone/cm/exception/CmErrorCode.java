/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.exception;

public enum CmErrorCode implements ErrorCode {

    // CommonErrorCode에 정의 되지 않은 에러
    COMMON_ERROR("error.common"),

    // 유효시간이 지남
    TIME_EXPIRED("error.time.expired"),

    // 아직 유효해질 시간이 되지 않음
    TIME_NOT_YET_VALID("error.time.not.yet.valid"),

    // http connection error
    HTTP_CONNECT("error.http.connect"),

    // license 파일이 유효하지 않습니다.
    LICENSE_INVALID("error.license.invalid"),

    // license 파일이 없습니다.
    LICENSE_NOT_FOUND("error.license.not.found"),

    // license가 기간이 지났습니다.
    LICENSE_EXPIRED("error.license.expired"),

    // license의 서버 ip가 유효하지 않습니다.
    LICENSE_IP_INVALID("error.license.ip.invalid"),

    // license의 허가 되지 않음 client 입니다
    LICENSE_CLIENT_NOT_ALLOWED("error.license.client.not.allowed"),

    // self test 에러
    SELF_TEST_ERROR("error.self.test.error"),

    // 지원되지 않는 기능 입니다.
    UNSUPPORTED_OPERATION("error.unsupported.operation"),

    // client Api 초기화 하지 않음.
    CLIENT_API_NOT_INIT("error.client.api.not.init"),

    // null point error
    NULL_ERROR("error.null"),

    // 필수 입니다.
    REQUIRED_ERROR("error.required"),

    // 올바르지 않은 상태입니다.
    INVALID_STATUS("error.invalid.status"),

    // entity data validate error
    DATA_VALIDATE_ERROR("error.data.validate.error"),

    // entity key null error
    ENTITY_KEY_NULL_ERROR("error.entity.key.null"),

    // not found
    NOT_FOUND("error.not.found"),

    // data not found
    DATA_NOT_FOUND("error.data.not.found"),

    // param not found
    PARAM_NOT_FOUND("error.param.not.found"),

    // type이 일치 하지 않습니다.
    TYPE_MISMATCH("error.type.mismatch"),

    // json 구문 에러
    JSON_SYNTAX_ERROR("error.json.syntax"),

    // 서버 에러 발생
    SERVER_ERROR("error.server"),

    // pkce invalid
    PKCE_INVALID("error.pkce_invalid"),

    // 파일이 없습니다.
    FILE_NOT_FOUND("error.file.not.found"),

    //  http code 404
    HTTP_FILE_NOT_FOUND("error.http.file.not.found"),

    // http client call 에러
    HTTP_CLIENT_CALL_ERROR("error.http.client.call"),

    // spring security 중복 로그인으로 강제 로그 아웃 되었을 경우
    LOGOUT_BY_FORCED_EXPIRED("error.logout.by.forced.expired"),

    // 이미 등록 되어 있는 값입니다.
    ALREADY_REGISTERED_VALUE("error.already.registered.value"),

    // 동일한 이름이 있습니다.
    ALREADY_NAME_EXIST("error.already.name.exist"),

    // ===== crypto
    // 암호화 에러
    CRYPTO_ERROR("error.crypto"),

    // mac 유효성 검증 실패
    VERIFY_MAC_INVALID("error.verify.mac.invalid"),

    // hash 코드가 일치 하지 않음
    HASH_CODE_NOT_EQUAL("error.hash.code.not.equal"),

    // client 보낸 시간이 초과 되었으면  (5분 )
    HTTP_CALL_TIME_OUT("error.http.call.time.out"),

    // 지원하지 않은 HttpMethod
    NOT_SUPPORTED_METHOD("error.http.not.support.method"),

    // 메세지 발송 에러
    MESSAGE_SENDER("error.message.sender"),

    // 시작 시간에 도착하지 않음
    START_TIME_NOT_PASSED("error.start.time.not.passed"),

    // 기간이 지났음
    TIME_PASSED("error.time.passed"),

    // 사용 기간이 지났음
    END_TIME_PASSED("error.end.time.passed"),

    // ======== key

    // 폐기된 서버 키
    SERVER_KEY_EXPIRED("error.server.key.expired"),

    // 사용 중인 키를 폐기 시킬 수 없습니다. 사용 중지후 폐지 해 주세요.
    SERVER_KEY_NOT_EXPIRE_USING_KEY("error.server.key.not.expire.using.key"),

    // 서버키가 없습니다.
    SERVER_KEY_NOT_FOUND("error.server.key.not.found"),

    // 서버키가 사인 키가 없습니다.
    SERVER_SIGN_KEY_NOT_FOUND("error.server.sign.key.not.found"),

    // 메세지의 대칭키가 없습니다.
    MSG_SYN_KEY_IS_NULL("error.msg.syn.key.is.null"),

    // 서버 사인 에러
    SERVER_SIGN_FAILED("error.server.sign.failed"),

    // 서버가 유효하지 않음
    SERVER_INVALID("error.server.invalid"),

    // sso server referer  is empty!
    SERVER_REFERER_IS_EMPTY("error.server.referer.is.empty"),

    // 서버가 유효하지 않음  referer is invalid!
    SERVER_REFERER_IS_INVALID("error.server.referer.is.invalid"),

    // 접근이 거부 되었습니다.
    ACCESS_DENIED("error.access.denied"),

    // csrf token이 없습니다.
    CSRF_TOKEN_MISSING("error.csrf.token.missing"),

    // session에 csrf token이 없습니다.
    CSRF_TOKEN_SESSION_MISSING("error.csrf.token.session.missing"),

    // csrf token이 유효하지 않습니다.
    CSRF_TOKEN_IS_INVALID("error.csrf.token.is.invalid"),

    // 로그인 되지 않았습니다.
    NOT_LOGIN("error.not.login"),

    // 사용 불가 설정
    NOT_USED("error.not.used"),

    // 허용 되지 않는   IP 입니다.
    IP_NOT_ALLOWED("error.ip.not.allowed"),

    // 거부된  IP 입니다.
    IP_DENIED("error.ip.denied"),

    // IP 입력 개수 초과
    IP_COUNT_EXCEEDED("error.ip.count.exceeded"),

    // ======== user
    // 관리자 로그인 중 에러
    ADMIN_LOGIN_ERROR("error.admin.login.error"),

    // 관리자 로그인 할 수 있는 사람이 1명 밖에 없을 경우 수정및 삭제 금지
    ADMIN_ACTIVE_COUNT_INVALID("error.admin.active.count.invalid"),

    // 로그인  실패 했습니다.
    USER_LOGIN_ERROR("error.user.login.error"),

    // 사용자 상태가 활성화 도지 않음
    USER_STATUS_NOT_ACTIVE("error.user.status.not.active"),

    // 중복 로그인 입니다.
    USER_LOGIN_DUPLICATED("error.user.login.duplicate"),

    // admin 사용자가 아님
    USER_IS_NOT_ADMIN("error.user.is.not.admin"),

    // 사용자 아이디가 비어 있습니다.
    USER_ID_IS_EMPTY("error.user.id.is.empty"),

    // 사용자 아이디가 동일하지 않습니다.
    USER_ID_NOT_EQUAL("error.user.id.not.equal"),

    // 사용자를 발견할 수 없습니다.
    USER_NOT_FOUND("error.user.not.found"),

    // 사용자 비밀번호가 비어 있습니다.
    USER_PASSWORD_IS_EMPTY("error.user.password.is.empty"),

    // 사용자 새로운 비밀번호가 비어 있습니다.
    USER_NEW_PASSWORD_IS_EMPTY("error.user.new.password.is.empty"),

    // 새로운 비밀번호와 기존 비밀번호가 동일합니다.
    USER_NEW_OLD_PASSWORD_IS_EQUAL("error.user.new.old.password.is.equal"),

    // 아이디와 비밀번호가 동일합니다.
    USER_ID_NEW_PASSWORD_IS_EQUAL("error.user.id.new.password.is.equal"),

    // 사용자 계정이 잠겨 있습니다.
    USER_ACCOUNT_IS_LOCKED("error.user.account.is.locked"),

    // 휴먼 계정 입니다.
    USER_ACCOUNT_IS_SLEEPER("error.user.account.is.sleeper"),

    // 사용자 비밀번호가 맞지 않습니다.
    USER_PASSWORD_INCORRECT("error.user.password.incorrect"),

    // 사용자 아이디 중복
    USER_ID_DUPLICATED("error.user.id.duplicated"),

    // 이전에 변경한 비밀번호 이력중에 같은 비밀번호가 있습니다.
    USER_PASSWORD_HISTORY_MATCH("error.user.password.history.match"),

    // IP가 비어 있습니다.
    USER_REMOTE_IP_IS_EMPTY("error.user.remote.ip.is.empty"),

    // 사용자가 허용하지 않는 IP
    USER_IP_NOT_ALLOWED("error.user.ip.not.allowed"),

    // 비밀번호 변경을 실패 했습니다.
    PASSWORD_CHANGE_ERROR("error.password.change.error"),

    // 패스워드 수정 후 최소 사용 기간이 경과되었습니다.패스워드 변경바랍니다.
    PASSWORD_CHANGE_REQUIRED("error.password.change.required"),

    // Config password fixed value를 입력하세요.
    PASSWORD_FIXED_NOT_INIT("error.password.fixed.not.init"),

    // 비밀번호 사용기간이 만료되었습니다. 비밀번호를 변경해 주세요
    USER_PASSWORD_EXPIRED("error.user.password.expired"),

    // 등록되지 않은 사용자 아이디입니다.
    USER_NOT_REGISTER("error.user.not.register"),

    // 이미 등록되지 있는 사용자 아이디입니다.
    USER_ALREADY_REGISTER("error.user.already.register"),

    // alk가 등록되지 않았습니다.
    ALK_NOT_REGISTER("error.alk.not.register"),

    // alk id가 없음
    ALK_ID_IS_EMPTY("error.alk.id.is.empty"),

    // gpki가 등록되지 않았습니다.
    GPKI_NOT_REGISTER("error.gpki.not.register"),

    // gpki id가 없음
    GPKI_ID_IS_EMPTY("error.gpki.id.is.empty"),

    // AUTHCODE가 발견 되지 않았습니다.
    AUTHCODE_NOT_FOUND("error.authcode.not.found"),

    // AUTHCODE 만료 되었습니다.
    AUTHCODE_EXPIRED("error.authcode.expired"),

    // AUTHCODE 기간이 지났음
    AUTHCODE_TIME_PASSED("error.authcode.time.passed"),

    // client id가 없음.
    CLIENT_ID_IS_EMPTY("error.client.id.is.empty"),

    // client secret가 없음.
    CLIENT_SECRET_IS_EMPTY("error.client.secret.is.empty"),

    // client 아이디가 존재하지 않습니다.
    CLIENT_NOT_EXISTED("error.client.not.existed"),

    // client 아이디가 유효하지 않습니다.
    CLIENT_INVALID("error.client.invalid"),

    // client 유효기간 말료
    CLIENT_EXPIRED("error.client.expired"),

    // client 아이디가 지원되지 않는  grant type 입니다.
    CLIENT_NOT_SUPPORTED_GRANT_TYPE("error.client.not.supported.grant.type"),

    // client의  ip가 없음
    CLIENT_IP_IS_EMPTY("error.client.ip.is.empty"),

    // client의  ip가 일치 하지 않음
    CLIENT_IP_NOT_ALLOWED("error.client.ip.not.allowed"),

    // client의  ip가 거절
    CLIENT_IP_DENIED("error.client.ip.denied"),

    // client의  referer 없음
    CLIENT_REFERER_URL_IS_EMPTY("error.client.referer.url.is.empty"),

    // client의  referer를 허용하지 않습니다.
    CLIENT_REFERER_URL_NOT_ALLOWED("error.client.referer.url.not.allowed"),

    // client의 redirect uri를 허용하지 않습니다.
    CLIENT_REDIRECT_URI_NOT_ALLOWED("error.client.redirect.uri.not.allowed"),

    // client의 redirect uri의 값이 없습니다.
    CLIENT_REDIRECT_URI_NULL("error.client.redirect.uri.null"),

    // client에 허용되지 않은 사용자
    CLIENT_USER_NOT_ALLOWED("error.client.user.not.allowed"),

    // 토큰이 없습니다.
    TOKEN_NOT_FOUND("error.token.not.found"),

    // 토큰이 유효하지 않습니다.
    TOKEN_INVALID("error.token.invalid"),

    // 토큰이 사인이 유효 않습니다.
    TOKEN_SIGN_INVALID("error.token.sign.invalid"),

    // 토큰이 만료 되었습니다.
    TOKEN_EXPIRED("error.token.expired"),

    // 토큰이 이미  만료 되었습니다.
    TOKEN_ALREADY_EXPIRED("error.token.already.expired"),

    // 토큰이 사용 불가능 합니다.
    TOKEN_NOT_USE("error.token.not.use"),

    // 토큰이 다음 시간이 만료 되었습니다.
    TOKEN_NEXT_TIME_EXPIRED("error.token.next.time.expired"),

    // 토큰의 ip가 허용되지 않습니다.
    TOKEN_IP_NOT_ALLOWED("error.token.ip.not.allowed"),

    // 토큰의 발행자가 일치 하지 않습니다.
    TOKEN_PROVIDER_NOT_EQUAL("error.token.provider.not.equal"),

    // ======== 2차 인증 (two factor)
    // 2차 인증에 실패 했습니다.
    TWO_FACTOR_ERROR("error.two.factor.error"),

    // 2차 인증이 필요합니다.
    TWO_FACTOR_CHECK("error.two.factor.check"),

    // 2차 인증  검증에 실패 했습니다.
    TWO_FACTOR_CHECK_FAILED("error.two.factor.check.failed"),

    // 2차 인증 검사 url값이 없습니다.
    TWO_FACTOR_CHECK_URL_NOT_FOUND("error.two.factor.check.url.not.found"),

    // 2차 인증 값이 없습니다.
    TWO_FACTOR_INFO_NOT_FOUND("error.two.factor.info.not.found"),

    // 2차 인증 시간 만료
    TWO_FACTOR_IS_EXPIRED("error.two.factor.is.expired"),

    // SNS 지원하지 않는 SNS 사이트
    SNS_SITE_NOT_SUPPORTED("error.sns.site.not.supported"),

    // SNS 연결 실패
    SNS_FAILED("error.sns.failed"),

    // SNS 정보를 sso에 등록되지 않았습니다.
    SNS_NOT_REGISTER("error.sns.not.register"),

    // nonce 정보가 올바르지 않습니다.
    SNS_NONCE_INVALID("error.sns.nonce.invalid"),

    SMS_SEND_FAILED("error.sms.send.failed"),

    // sid expired
    SID_ALREADY_EXPIRED("error.sid.already.expired"),

    // 다음 검사 시간 지남
    SID_NEXT_TIME_EXPIRED("error.sid.next.time.expired"),

    // 최대 유효 시간 지남
    SID_MAX_TIME_EXPIRED("error.sid.max.time.expired"),

    // ip 검사가 필요한 사용자 인데 보내준 아이피가 없음
    SID_REMOTE_IP_IS_EMPTY("error.sid.remote.ip.is.empty"),

    // ip가 일치 하지 않음
    SID_IP_NOT_EQUAL("error.sid.ip.not.equal"),

    // 중복 로그인 초과 에러
    LOGIN_DUP_COUNT_EXCEEDED("error.login.dup.count.exceeded"),

    // rest Error
    REST_ERROR("error.rest.error"),

    // rsocke Error
    RSOCKET_ERROR("error.rsocket.error"),

    // rsocket 호출 에
    RSOCKET_RETRIES_ERROR("error.rsocket.retries.error"),

    // 회사 정보 없음
    COMPANY_NOT_FOUND("error.company.not.found"),

    // repository get 에러
    REPOSITORY_GET_ERROR("error.repository.get"),

    // repository add 에러
    REPOSITORY_ADD_ERROR("error.repository.add"),

    REPOSITORY_ADDALL_ERROR("error.repository.addall"),

    // repository edit 에러
    REPOSITORY_EDIT_ERROR("error.repository.edit"),

    // repository remove에러
    REPOSITORY_REMOVE_ERROR("error.repository.remove"),

    // repository 에러
    REPOSITORY_ERROR("error.repository"),

    // persistence 에러
    PERSISTENCE_ERROR("error.persistence"),

    // tree 자식 있음
    HAS_CHILDREN("error.has.children"),

    // cache 쓰기 실패
    CACHE_WRITE_FAILED("error.cache.write.failed"),

    // oidc state
    INVALID_STATE("error.invalid.state"),

    // 웹 오류 문구를 해석할 수 없을 때 사용하는 공개 메시지 키
    PUBLIC_ERROR_FALLBACK("error.public.fallback");

    private String msgId;

    private CmErrorCode(String msgId) {
        this.msgId = msgId;
    }

    @Override
    public String getErrorId() {
        return this.name();
    }

    @Override
    public String getMsgId() {
        return msgId;
    }

    @Override
    public boolean isEqual(String errorId) {
        return this.getErrorId().equals(errorId);
    }
}
