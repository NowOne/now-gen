package com.nowone.cm.graphql.constant;

public class GqlConst {

    private GqlConst() {}

    /** 권한 검사/AOP에서 사용하는 GQL path prefix. 예) {@code "GQL:AmRoleMutation.add"}. */
    public static final String PATH_PREFIX = "GQL:";

    /** Reactor Context에 저장되는 GraphQL document 키. */
    public static final String CTX_DOCUMENT = "gql.document";

    /** Reactor Context에 저장되는 GraphQL variables 키. */
    public static final String CTX_VARIABLES = "gql.variables";

    /** 처리 성공 여부 플래그. 값은 일반적으로 {@code false} (에러 응답 시). */
    public static final String SUCCESS = "success";

    /** 에러 코드 ID (예: {@code CmErrorCode.NOT_LOGIN}). */
    public static final String ERROR = "error";

    /** 다국어 처리된 에러 메시지 (HTML 인코딩 1회 적용됨). */
    public static final String MESSAGE = "message";

    /** 메시지 인자 배열 ({@link CmException#getMsgArgs()}). */
    public static final String MSG_ARGS = "msgArgs";

    /** 부가 데이터 맵 ({@link CmException#getDataMap()}). */
    public static final String DATA_MAP = "dataMap";

    /** 에러 식별자 (예: 추적용 UUID 등). */
    public static final String ERROR_ID = "errorId";
}
