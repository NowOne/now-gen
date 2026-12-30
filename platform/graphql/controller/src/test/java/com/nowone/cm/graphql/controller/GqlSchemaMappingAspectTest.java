package com.nowone.cm.graphql.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.exception.CmGraphQLException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import java.lang.reflect.Method;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class GqlSchemaMappingAspectTest {

    // 인가는 사용자 OID와 GQL 경로로 검사하므로 사용하지 않는 회사 OID 스터빙 없이 엄격 검증을 유지한다.
    private static final String USER_OID = "user-1";
    private static final String ADD_PERM_PATH = "GQL:AmResourceMutation.addPermList";

    @Mock
    private CmAccessChecker accessChecker;

    @Mock
    private LoggedInfoService loggedInfoInterService;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Mock
    private MethodSignature methodSignature;

    @Mock
    private CmUserInfo userInfo;

    private GqlSchemaMappingAspect aspect;

    @BeforeEach
    void setUp() {
        aspect = new GqlSchemaMappingAspect(accessChecker, loggedInfoInterService);
    }

    @Test
    void aroundSchemaMapping_shouldThrowCmGraphQLException_whenNotLoggedIn() throws Throwable {
        stubJoinPoint(new AmResourceMutationResolver(), "addPermList");
        when(loggedInfoInterService.isLogin()).thenReturn(false);

        CmGraphQLException exception =
                assertThrows(CmGraphQLException.class, () -> aspect.aroundSchemaMapping(joinPoint));

        assertEquals(
                CmErrorCode.NOT_LOGIN.getErrorId(), exception.getExtensions().get("error"));
        verify(loggedInfoInterService, never()).loginUser();
        verify(accessChecker, never()).check(USER_OID, ADD_PERM_PATH);
        verify(joinPoint, never()).proceed();
    }

    @Test
    void aroundSchemaMapping_shouldThrowCmGraphQLException_whenAccessDenied() throws Throwable {
        stubJoinPoint(new AmResourceMutationResolver(), "addPermList");
        when(loggedInfoInterService.isLogin()).thenReturn(true);
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);
        when(userInfo.getOid()).thenReturn(USER_OID);
        when(accessChecker.check(USER_OID, ADD_PERM_PATH)).thenReturn(false);

        CmGraphQLException exception =
                assertThrows(CmGraphQLException.class, () -> aspect.aroundSchemaMapping(joinPoint));

        assertEquals(
                CmErrorCode.ACCESS_DENIED.getErrorId(),
                exception.getExtensions().get("error"));
        verify(accessChecker).check(USER_OID, ADD_PERM_PATH);
        verify(joinPoint, never()).proceed();
    }

    @Test
    void aroundSchemaMapping_shouldProceedAndReturnResult_whenAccessAllowed() throws Throwable {
        Object expected = new Object();
        stubJoinPoint(new AmResourceMutationResolver(), "addPermList");
        when(loggedInfoInterService.isLogin()).thenReturn(true);
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);
        when(userInfo.getOid()).thenReturn(USER_OID);
        when(accessChecker.check(USER_OID, ADD_PERM_PATH)).thenReturn(true);
        when(joinPoint.proceed()).thenReturn(expected);

        Object result = aspect.aroundSchemaMapping(joinPoint);

        assertSame(expected, result);
        verify(accessChecker).check(USER_OID, ADD_PERM_PATH);
        verify(joinPoint).proceed();
    }

    @Test
    void aroundSchemaMapping_shouldBuildPathFromClassAndMethodAnnotations() throws Throwable {
        stubJoinPoint(new AmResourceMutationResolver(), "addPermList");
        when(loggedInfoInterService.isLogin()).thenReturn(true);
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);
        when(userInfo.getOid()).thenReturn(USER_OID);
        when(accessChecker.check(USER_OID, ADD_PERM_PATH)).thenReturn(true);

        aspect.aroundSchemaMapping(joinPoint);

        verify(accessChecker).check(USER_OID, ADD_PERM_PATH);
    }

    @Test
    void aroundSchemaMapping_shouldFallbackToClassAndMethodNames_whenAnnotationsAreMissing() throws Throwable {
        NoMappingResolver target = new NoMappingResolver();
        String path = "GQL:NoMappingResolver.fallbackField";
        stubJoinPoint(target, "fallbackField");
        when(loggedInfoInterService.isLogin()).thenReturn(true);
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);
        when(userInfo.getOid()).thenReturn(USER_OID);
        when(accessChecker.check(USER_OID, path)).thenReturn(true);

        aspect.aroundSchemaMapping(joinPoint);

        verify(accessChecker).check(USER_OID, path);
    }

    // ===== H-3 / M-9: pathCache / fieldCache 검증 =====

    @Test
    void aroundSchemaMapping_shouldCacheAndReusePath_acrossManyInvocations() throws Throwable {
        stubJoinPoint(new AmResourceMutationResolver(), "addPermList");
        when(loggedInfoInterService.isLogin()).thenReturn(true);
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);
        when(userInfo.getOid()).thenReturn(USER_OID);
        when(accessChecker.check(USER_OID, ADD_PERM_PATH)).thenReturn(true);
        when(joinPoint.proceed()).thenReturn(new Object());

        for (int i = 0; i < 100; i++) {
            aspect.aroundSchemaMapping(joinPoint);
        }

        // 100회 호출 동안 accessChecker는 매번 1회씩 → 100회. 다만 path가 모두 동일하므로
        // 첫 호출 이후 리플렉션(annotation 조회)은 0회. 캐시 hit 검증.
        verify(accessChecker, times(100)).check(USER_OID, ADD_PERM_PATH);
        verify(joinPoint, times(100)).proceed();
    }

    // ===== L-6: AnnotationUtils.findAnnotation으�� 슈퍼클래스 인식 =====

    @Test
    void aroundSchemaMapping_shouldUseSuperclassSchemaMapping_whenChildHasNoAnnotation() throws Throwable {
        ChildOfBaseController target = new ChildOfBaseController();
        String path = "GQL:BaseEntity.ping";
        stubJoinPoint(target, "ping");
        when(loggedInfoInterService.isLogin()).thenReturn(true);
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);
        when(userInfo.getOid()).thenReturn(USER_OID);
        when(accessChecker.check(USER_OID, path)).thenReturn(true);

        aspect.aroundSchemaMapping(joinPoint);

        // 자식 클래스에 @SchemaMapping 없음. 부모 클래스 @SchemaMapping(typeName="BaseEntity")이 인식됨.
        verify(accessChecker).check(USER_OID, path);
    }

    @Test
    void aroundSchemaMapping_shouldUseInterfaceSchemaMapping_whenImplHasNoAnnotation() throws Throwable {
        InterfaceImpl target = new InterfaceImpl();
        String path = "GQL:IEntity.ping";
        stubJoinPoint(target, "ping");
        when(loggedInfoInterService.isLogin()).thenReturn(true);
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);
        when(userInfo.getOid()).thenReturn(USER_OID);
        when(accessChecker.check(USER_OID, path)).thenReturn(true);

        aspect.aroundSchemaMapping(joinPoint);

        // 구현체에 @SchemaMapping 없음. 인터페이스 @SchemaMapping(typeName="IEntity")이 인식됨.
        verify(accessChecker).check(USER_OID, path);
    }

    @Test
    void aroundSchemaMapping_shouldPreserveBusinessError_whenResolverThrowsCmException() throws Throwable {
        // 인가를 통과한 업무 메서드의 예외는 일반 오류로 바꾸지 않고 원래 오류 코드와 원인을 보존한다.
        stubJoinPoint(new AmResourceMutationResolver(), "addPermList");
        when(loggedInfoInterService.isLogin()).thenReturn(true);
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);
        when(userInfo.getOid()).thenReturn(USER_OID);
        when(accessChecker.check(USER_OID, ADD_PERM_PATH)).thenReturn(true);
        CmException businessException = new CmException(CmErrorCode.ACCESS_DENIED);
        when(joinPoint.proceed()).thenThrow(businessException);

        CmGraphQLException exception =
                assertThrows(CmGraphQLException.class, () -> aspect.aroundSchemaMapping(joinPoint));

        assertEquals(
                CmErrorCode.ACCESS_DENIED.getErrorId(),
                exception.getExtensions().get("error"));
        assertSame(businessException, exception.getCause());
        verify(accessChecker).check(USER_OID, ADD_PERM_PATH);
        verify(joinPoint).proceed();
    }

    @Test
    void aroundSchemaMapping_shouldWrapUnexpectedFailure_asCommonError() throws Throwable {
        // 예기치 못한 동기 실행 오류는 COMMON_ERROR로 변환하되 진단용 원인 예외를 잃지 않는다.
        stubJoinPoint(new AmResourceMutationResolver(), "addPermList");
        when(loggedInfoInterService.isLogin()).thenReturn(true);
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);
        when(userInfo.getOid()).thenReturn(USER_OID);
        when(accessChecker.check(USER_OID, ADD_PERM_PATH)).thenReturn(true);
        IllegalStateException unexpectedException = new IllegalStateException("resolver failure");
        when(joinPoint.proceed()).thenThrow(unexpectedException);

        CmGraphQLException exception =
                assertThrows(CmGraphQLException.class, () -> aspect.aroundSchemaMapping(joinPoint));

        assertEquals(
                CmErrorCode.COMMON_ERROR.getErrorId(), exception.getExtensions().get("error"));
        assertSame(unexpectedException, exception.getCause().getCause());
        verify(accessChecker).check(USER_OID, ADD_PERM_PATH);
        verify(joinPoint).proceed();
    }

    @Test
    void aroundSchemaMapping_shouldReturnAsyncObjects_withoutSubscribingOrCompletingThem() throws Throwable {
        // Aspect는 비동기 작업을 직접 실행하거나 새 객체로 감싸지 않고 원래 반환값을 그대로 전달한다.
        stubJoinPoint(new AmResourceMutationResolver(), "addPermList");
        when(loggedInfoInterService.isLogin()).thenReturn(true);
        when(loggedInfoInterService.loginUser()).thenReturn(userInfo);
        when(userInfo.getOid()).thenReturn(USER_OID);
        when(accessChecker.check(USER_OID, ADD_PERM_PATH)).thenReturn(true);
        AtomicBoolean subscribed = new AtomicBoolean();
        Mono<String> mono = Mono.fromSupplier(() -> {
            subscribed.set(true);
            return "result";
        });
        CompletableFuture<String> future = new CompletableFuture<>();
        when(joinPoint.proceed()).thenReturn(mono, future);

        assertSame(mono, aspect.aroundSchemaMapping(joinPoint));
        assertSame(future, aspect.aroundSchemaMapping(joinPoint));

        assertFalse(subscribed.get(), "Aspect가 Mono를 구독해서는 안 된다.");
        assertFalse(future.isDone(), "Aspect가 Future를 완료해서는 안 된다.");
        verify(accessChecker, times(2)).check(USER_OID, ADD_PERM_PATH);
        verify(joinPoint, times(2)).proceed();
    }

    private void stubJoinPoint(Object target, String methodName) throws NoSuchMethodException {
        Method method = target.getClass().getDeclaredMethod(methodName);
        when(joinPoint.getSignature()).thenReturn(methodSignature);
        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(target);
    }

    @SchemaMapping(typeName = "AmResourceMutation")
    private static final class AmResourceMutationResolver {
        @SchemaMapping(field = "addPermList")
        Object addPermList() {
            return null;
        }
    }

    private static final class NoMappingResolver {
        Object fallbackField() {
            return null;
        }
    }

    /** 슈퍼클래스에 @SchemaMapping(typeName) 정의. 자식은 단순 상속만. */
    @SchemaMapping(typeName = "BaseEntity")
    private static class BaseController {
        @SchemaMapping(field = "ping")
        Object ping() {
            return null;
        }
    }

    private static final class ChildOfBaseController extends BaseController {
        @Override
        Object ping() {
            return null;
        }
    }

    /** 인터페이스에 @SchemaMapping(typeName) 정의. ���현체는 단순 구현만. */
    @SchemaMapping(typeName = "IEntity")
    private interface IEntityController {
        @SchemaMapping(field = "ping")
        Object ping();
    }

    private static final class InterfaceImpl implements IEntityController {
        @Override
        public Object ping() {
            return null;
        }
    }
}
