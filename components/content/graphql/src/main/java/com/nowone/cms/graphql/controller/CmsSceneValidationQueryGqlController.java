package com.nowone.cms.graphql.controller;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.util.CmsSceneValidator;
import com.nowone.cms.cmm.util.CmsSceneValidator.ValidationError;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

/** 관리자 편집기에서 사용하는 Scene 본문 검사. 저장·발행이나 다른 스키마의 조회는 수행하지 않는다. */
@Controller("cmsSceneValidationQueryGqlController")
@SchemaMapping(typeName = "CmsSceneValidationQuery")
public class CmsSceneValidationQueryGqlController {

    /** 관리자 SecurityConfig와 같은 세션 역할 명칭. */
    private static final String ADMIN_ROLE = "ADMIN";

    private final LoggedInfoService loggedInfoService;

    public CmsSceneValidationQueryGqlController(LoggedInfoService loggedInfoService) {
        this.loggedInfoService = loggedInfoService;
    }

    /** 조회 네임스페이스의 진입점이다. 실제 검증 필드는 공통 GraphQL 권한 검사 대상이다. */
    @QueryMapping(name = "cmsSceneValidation")
    public CmsSceneValidationQueryGate gateQuery() {
        return CmsSceneValidationQueryGate.INSTANCE;
    }

    /**
     * 권한을 확인한 뒤 입력한 본문만 검증해 편집기용 오류 목록을 반환한다.
     *
     * @param sceneJson 검증할 CMS Scene JSON 본문
     * @param runtime 실행용 완전 검증이면 true, 작성용 초안 허용 검증이면 false
     * @return 구조화 오류 목록. 정상인 경우 빈 목록
     * @throws CmException 로그인·관리자 권한 또는 요청 컨텍스트가 올바르지 않은 경우
     */
    @SchemaMapping(field = "validate")
    public List<ValidationError> validate(
            @Argument(name = "sceneJson") String sceneJson, @Argument(name = "runtime") boolean runtime) {
        CmsContentGraphQlInput.actor(loggedInfoService);
        List<String> roles = loggedInfoService.loginUser().getRoleList();
        // 테스트 프로필에서 HTTP /graphql이 permitAll이어도 관리자가 아닌 사용자에게 노출하지 않는다.
        if (roles == null || !roles.contains(ADMIN_ROLE)) {
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        }
        return CmsSceneValidator.validateDetailed(sceneJson, runtime);
    }

    /** 조회 네임스페이스의 빈 루트 객체. */
    public static final class CmsSceneValidationQueryGate {

        private static final CmsSceneValidationQueryGate INSTANCE = new CmsSceneValidationQueryGate();

        private CmsSceneValidationQueryGate() {}
    }
}
