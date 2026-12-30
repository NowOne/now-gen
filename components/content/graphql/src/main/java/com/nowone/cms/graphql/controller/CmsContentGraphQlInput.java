package com.nowone.cms.graphql.controller;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContent;
import java.util.Objects;

/**
 * CMS 콘텐츠 GraphQL 입력 위조 검사.
 *
 * <p>회사와 사용자 정보는 서버 소유 값이므로 요청에서 받지 않고 로그인 컨텍스트에서만 얻는다.
 * 상태·서비스중 포인터·감사 값처럼 서버가 결정해야 하는 값이 요청으로 들어오면 거부한다.</p>
 *
 * <p>{@code draftRevOid} 는 예외적으로 수정 요청에서만 받는다. 편집 시작 시점의 작업중 리비전
 * 식별자로서 동시 수정 충돌 검사에만 쓰이고, 저장 결과는 서버가 결정한다. 최초 저장에는 선행
 * draft 가 없으므로 존재하면 거부한다.</p>
 *
 * <p>회사 비교는 소유권 정합성 확인이며 테넌트 격리 필터가 아니다. 테넌트 격리는 Schema-per-Tenant
 * 방식으로 공통 인프라가 처리한다.</p>
 */
final class CmsContentGraphQlInput {

    /** 로그인 컨텍스트에서 얻은 회사·사용자. */
    record Actor(String company, String user) {}

    private CmsContentGraphQlInput() {}

    /**
     * 로그인 컨텍스트에서 회사·사용자를 얻는다.
     *
     * @param logged 로그인 정보 서비스
     * @return 서버 소유 값
     */
    static Actor actor(LoggedInfoService logged) {
        if (!logged.isLogin()) {
            throw new CmException(CmErrorCode.NOT_LOGIN);
        }

        CmRequestContext request = CmScopedHelper.ctx();
        CmUserInfo user = logged.loginUser();

        if (request == null
                || blank(request.getCompOid())
                || blank(request.getSchemaId())
                || user == null
                || blank(user.getOid())
                || !Objects.equals(user.getCompOid(), request.getCompOid())) {
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        }

        return new Actor(request.getCompOid(), user.getOid());
    }

    /**
     * 최초 저장 명령을 만든다.
     *
     * <p>새 콘텐츠에는 선행 draft 가 없으므로 콘텐츠 OID 와 {@code draftRevOid} 가 있으면
     * 거부한다.</p>
     *
     * @param input 요청 입력
     * @param actor 서버 소유 값
     * @return 저장 명령
     */
    static CmsContent.DTO createCommand(CmsContent.Input input, Actor actor) {
        requireInput(input);

        if (!blank(input.getOid())) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"oid"});
        }

        if (!blank(input.getDraftRevOid())) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"draftRevOid"});
        }

        // 최초 저장에서만 소유자를 확인한다. 수정은 서비스가 기존 소유자를 보존한다.
        optional(input.getOwnerUserOid(), actor.user());

        return command(input, actor);
    }

    /**
     * 수정 저장 명령을 만든다.
     *
     * <p>{@code draftRevOid} 는 편집 시작 시점의 작업중 리비전 식별자로서 기대값으로 보존된다.
     * 저장 결과는 서버가 결정한다.</p>
     *
     * @param input 요청 입력
     * @param actor 서버 소유 값
     * @return 저장 명령
     */
    static CmsContent.DTO updateCommand(CmsContent.Input input, Actor actor) {
        requireInput(input);

        if (blank(input.getOid())) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"oid"});
        }

        return command(input, actor);
    }

    /**
     * 저장 명령을 만든다.
     *
     * @param input 요청 입력
     * @param actor 서버 소유 값
     * @return 서버 소유 값이 적용된 저장 명령
     */
    private static CmsContent.DTO command(CmsContent.Input input, Actor actor) {
        validate(input, actor);

        // 상태·서비스중 포인터·행 상태는 서버 소유 값이므로 요청에서 받지 않는다.
        absent(input.getCntStatus(), input.getLiveRevOid(), input.getItemStatus());

        return input.toDTO().toBuilder()
                .compOid(actor.company())
                .ownerUserOid(actor.user())
                .insertUser(actor.user())
                .updateUser(actor.user())
                .loginOid(actor.user())
                .build();
    }

    /**
     * 요청 입력을 확인한다.
     *
     * @param input 요청 입력
     * @return 요청 입력
     */
    private static CmsContent.Input requireInput(CmsContent.Input input) {
        if (input == null) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"input"});
        }

        return input;
    }

    /**
     * 감사·회사 값이 위조되지 않았는지 확인한다.
     *
     * @param input 확인할 입력
     * @param actor 서버 소유 값
     */
    private static void validate(CmmDTO.Input input, Actor actor) {
        optional(input.getCompOid(), actor.company());
        optional(input.getLoginOid(), actor.user());
        optional(input.getInsertUser(), actor.user());
        optional(input.getUpdateUser(), actor.user());

        absent(input.getInsertTime(), input.getUpdateTime(), input.getDeleteUser(), input.getDeleteTime());
    }

    /**
     * 값이 서버 소유 값과 다르면 거부한다.
     *
     * @param value 요청 값
     * @param expected 서버 소유 값
     */
    private static void optional(Object value, Object expected) {
        if (value != null && !Objects.equals(value, expected)) {
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        }
    }

    /**
     * 서버 소유 값이 들어와 있으면 거부한다.
     *
     * @param values 확인할 값들
     */
    private static void absent(Object... values) {
        for (Object value : values) {
            if (value != null) {
                throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
            }
        }
    }

    /**
     * 리뷰 요청을 확인한다.
     *
     * <p>대상 콘텐츠 OID 는 반드시 있어야 한다. 리뷰 처리자와 이전·결과 상태는 이 입력에 없고 서버가
     * 계산하므로 위조할 수 없다.</p>
     *
     * @param request 리뷰 요청
     * @return 확인된 리뷰 요청
     */
    static CmsContent.ReviewRequest requireReviewRequest(CmsContent.ReviewRequest request) {
        if (request == null || blank(request.getCntOid())) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"request"});
        }

        return request;
    }

    /**
     * 값이 비어 있는지 확인한다.
     *
     * @param value 확인할 값
     * @return null 또는 공백이면 true
     */
    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
