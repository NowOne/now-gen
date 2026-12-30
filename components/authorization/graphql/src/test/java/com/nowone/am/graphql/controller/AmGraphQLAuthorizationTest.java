package com.nowone.am.graphql.controller;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.graphql.controller.GqlSchemaMappingAspect;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import java.lang.reflect.Method;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/**
 * GraphQL 작업 단위 인가 회귀 테스트.
 *
 * <p>{@link GqlSchemaMappingAspect}가 GraphQL Query/Mutation 호출 시
 * 로그인 여부와 권한을 정책대로 검사하는지 검증한다.</p>
 *
 * <p>검증 정책:</p>
 * <ul>
 *   <li>미로그인 사용자는 모든 GraphQL 작업이 거부된다.</li>
 *   <li>권한 없는 사용자는 관리 GraphQL 작업이 거부된다.</li>
 *   <li>권한 있는 사용자는 GraphQL 작업이 허용된다.</li>
 * </ul>
 */
class AmGraphQLAuthorizationTest {

    @Mock
    private CmAccessChecker accessChecker;

    @Mock
    private LoggedInfoService loggedInfoInterService;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Mock
    private MethodSignature methodSignature;

    @Mock
    private Method method;

    @Mock
    private SchemaMapping methodMapping;

    @Mock
    private SchemaMapping classMapping;

    private GqlSchemaMappingAspect aspect;

    @BeforeEach
    void setUp() {
        org.mockito.MockitoAnnotations.openMocks(this);
        aspect = new GqlSchemaMappingAspect(accessChecker, loggedInfoInterService);
    }

    private void stubJoinPoint(String field, Object target) {
        org.mockito.Mockito.lenient().when(joinPoint.getSignature()).thenReturn(methodSignature);
        org.mockito.Mockito.lenient().when(methodSignature.getMethod()).thenReturn(method);
        org.mockito.Mockito.lenient()
                .when(method.getAnnotation(SchemaMapping.class))
                .thenReturn(methodMapping);
        org.mockito.Mockito.lenient().when(methodMapping.field()).thenReturn(field);

        org.mockito.Mockito.lenient().when(joinPoint.getTarget()).thenReturn(target);
    }

    @org.springframework.graphql.data.method.annotation.SchemaMapping(typeName = "AmRoleQuery")
    private static final class MockRoleQueryController {}

    @org.springframework.graphql.data.method.annotation.SchemaMapping(typeName = "AmRoleMutation")
    private static final class MockRoleMutationController {}

    @org.springframework.graphql.data.method.annotation.SchemaMapping(typeName = "AmPermQuery")
    private static final class MockPermQueryController {}

    @org.springframework.graphql.data.method.annotation.SchemaMapping(typeName = "AmPermMutation")
    private static final class MockPermMutationController {}

    @org.springframework.graphql.data.method.annotation.SchemaMapping(typeName = "AmResourceMutation")
    private static final class MockResourceMutationController {}

    // ====== 미로그인 사용자 거부 테스트 ======

    /**
     * 미로그인 사용자가 역할 Query 호출 시 {@code NOT_LOGIN} 예외가 발생한다.
     */
    @Test
    void anonymousUser_shouldBeDeniedForRoleQuery() {
        stubJoinPoint("amRole", new MockRoleQueryController());
        when(loggedInfoInterService.isLogin()).thenReturn(false);

        assertThatThrownBy(() -> aspect.aroundSchemaMapping(joinPoint))
                .isInstanceOf(com.nowone.cm.graphql.exception.CmGraphQLException.class)
                .hasMessageContaining("NOT_LOGIN");
    }

    /**
     * 미로그인 사용자가 역할 Mutation 호출 시 {@code NOT_LOGIN} 예외가 발생한다.
     */
    @Test
    void anonymousUser_shouldBeDeniedForRoleMutation() {
        stubJoinPoint("amRole", new MockRoleMutationController());
        when(loggedInfoInterService.isLogin()).thenReturn(false);

        assertThatThrownBy(() -> aspect.aroundSchemaMapping(joinPoint))
                .isInstanceOf(com.nowone.cm.graphql.exception.CmGraphQLException.class)
                .hasMessageContaining("NOT_LOGIN");
    }

    /**
     * 미로그인 사용자가 퍼미션 Mutation 호출 시 {@code NOT_LOGIN} 예외가 발생한다.
     */
    @Test
    void anonymousUser_shouldBeDeniedForPermMutation() {
        stubJoinPoint("amPerm", new MockPermQueryController());
        when(loggedInfoInterService.isLogin()).thenReturn(false);

        assertThatThrownBy(() -> aspect.aroundSchemaMapping(joinPoint))
                .isInstanceOf(com.nowone.cm.graphql.exception.CmGraphQLException.class)
                .hasMessageContaining("NOT_LOGIN");
    }

    // ====== 권한 없는 사용자 거부 테스트 ======

    /**
     * 로그인했지만 권한 없는 사용자가 역할 Mutation 호출 시 {@code ACCESS_DENIED} 예외가 발생한다.
     */
    @Test
    void unauthorizedUser_shouldBeDeniedForRoleMutation() throws Throwable {
        stubJoinPoint("amRole", new MockRoleMutationController());
        when(loggedInfoInterService.isLogin()).thenReturn(true);

        CmUserInfo userInfo = mock(CmUserInfo.class);
        when(userInfo.getOid()).thenReturn("user-oid-1");
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);

        when(accessChecker.check("user-oid-1", "GQL:AmRoleMutation.amRole")).thenReturn(false);

        assertThatThrownBy(() -> aspect.aroundSchemaMapping(joinPoint))
                .isInstanceOf(com.nowone.cm.graphql.exception.CmGraphQLException.class)
                .hasMessageContaining("ACCESS_DENIED");
    }

    /**
     * 로그인했지만 권한 없는 사용자가 퍼미션 Mutation 호출 시 {@code ACCESS_DENIED} 예외가 발생한다.
     */
    @Test
    void unauthorizedUser_shouldBeDeniedForPermMutation() throws Throwable {
        stubJoinPoint("amPerm", new MockPermQueryController());
        when(loggedInfoInterService.isLogin()).thenReturn(true);

        CmUserInfo userInfo = mock(CmUserInfo.class);
        when(userInfo.getOid()).thenReturn("user-oid-1");
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);

        when(accessChecker.check("user-oid-1", "GQL:AmPermMutation.amPerm")).thenReturn(false);

        assertThatThrownBy(() -> aspect.aroundSchemaMapping(joinPoint))
                .isInstanceOf(com.nowone.cm.graphql.exception.CmGraphQLException.class)
                .hasMessageContaining("ACCESS_DENIED");
    }

    /**
     * 로그인했지만 권한 없는 사용자가 리소스 Mutation 호출 시 {@code ACCESS_DENIED} 예외가 발생한다.
     */
    @Test
    void unauthorizedUser_shouldBeDeniedForResourceMutation() throws Throwable {
        stubJoinPoint("amResource", new MockResourceMutationController());
        when(loggedInfoInterService.isLogin()).thenReturn(true);

        CmUserInfo userInfo = mock(CmUserInfo.class);
        when(userInfo.getOid()).thenReturn("user-oid-1");
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);

        when(accessChecker.check("user-oid-1", "GQL:AmResourceMutation.amResource"))
                .thenReturn(false);

        assertThatThrownBy(() -> aspect.aroundSchemaMapping(joinPoint))
                .isInstanceOf(com.nowone.cm.graphql.exception.CmGraphQLException.class)
                .hasMessageContaining("ACCESS_DENIED");
    }

    // ====== 권한 있는 사용자 허용 테스트 ======

    /**
     * 관리자 사용자가 역할 Query 호출 시 정상적으로 접근 가능하다.
     */
    @Test
    void authorizedUser_shouldAccessRoleQuery() throws Throwable {
        stubJoinPoint("amRole", new MockRoleQueryController());
        when(loggedInfoInterService.isLogin()).thenReturn(true);

        CmUserInfo userInfo = mock(CmUserInfo.class);
        when(userInfo.getOid()).thenReturn("admin-user-oid");
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);

        when(accessChecker.check("admin-user-oid", "GQL:AmRoleQuery.amRole")).thenReturn(true);
        when(joinPoint.proceed()).thenReturn(new MockPermQueryController());

        aspect.aroundSchemaMapping(joinPoint);

        verify(joinPoint).proceed();
    }

    /**
     * 관리자 사용자가 역할 Mutation 호출 시 정상적으로 접근 가능하다.
     */
    @Test
    void authorizedUser_shouldAccessRoleMutation() throws Throwable {
        stubJoinPoint("amRole", new MockRoleMutationController());
        when(loggedInfoInterService.isLogin()).thenReturn(true);

        CmUserInfo userInfo = mock(CmUserInfo.class);
        when(userInfo.getOid()).thenReturn("admin-user-oid");
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);

        when(accessChecker.check("admin-user-oid", "GQL:AmRoleMutation.amRole")).thenReturn(true);
        when(joinPoint.proceed()).thenReturn(new MockPermQueryController());

        aspect.aroundSchemaMapping(joinPoint);

        verify(joinPoint).proceed();
    }

    /**
     * 관리자 사용자가 퍼미션 Query 호출 시 정상적으로 접근 가능하다.
     */
    @Test
    void authorizedUser_shouldAccessPermQuery() throws Throwable {
        stubJoinPoint("amPerm", new MockPermQueryController());
        when(loggedInfoInterService.isLogin()).thenReturn(true);

        CmUserInfo userInfo = mock(CmUserInfo.class);
        when(userInfo.getOid()).thenReturn("admin-user-oid");
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);

        when(accessChecker.check("admin-user-oid", "GQL:AmPermQuery.amPerm")).thenReturn(true);
        when(joinPoint.proceed()).thenReturn(new MockPermQueryController());

        aspect.aroundSchemaMapping(joinPoint);

        verify(joinPoint).proceed();
    }

    // ====== gqlPath 형식 검증 ======

    /**
     * {@code gqlPath}는 {@code GQL:{typeName}.{field}} 형식이어야 한다.
     */
    @Test
    void gqlPath_shouldHaveCorrectFormat() throws Throwable {
        stubJoinPoint("list", new MockRoleQueryController());
        when(loggedInfoInterService.isLogin()).thenReturn(true);

        CmUserInfo userInfo = mock(CmUserInfo.class);
        when(userInfo.getOid()).thenReturn("admin-user-oid");
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);

        when(accessChecker.check("admin-user-oid", "GQL:AmRoleQuery.list")).thenReturn(true);
        when(joinPoint.proceed()).thenReturn(new MockPermQueryController());

        aspect.aroundSchemaMapping(joinPoint);

        verify(accessChecker).check("admin-user-oid", "GQL:AmRoleQuery.list");
    }
}
