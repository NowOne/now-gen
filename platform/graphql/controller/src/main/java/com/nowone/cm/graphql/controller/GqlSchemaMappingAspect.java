package com.nowone.cm.graphql.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.constant.GqlConst;
import com.nowone.cm.graphql.exception.CmGraphQLException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/**
 * Graphql에 사용자가 접근 가능한지 검사하는 Aspect
 *  typeName: class의 SchemaMapping
 *  filter: method의 SchemaMapping
 *
 *  requestPath = "GQL:" + typeName + "." + field
 *
 * <p>성능 최적화 (M-9): 동일한 Method/Class에 대한 GQL 경로 계산 결과를 정적 캐시한다.
 * 첫 호출 이후 리플렉션 0회.</p>
 *
 * <p>슈퍼클래스·인터페이스 인식 (L-6): {@code @SchemaMapping(typeName=...)}이
 * 추상 베이스 컨트롤러나 인터페이스에 정의된 경우에도 자식 클래스/구현체에서 인식한다
 * ({@link AnnotationUtils#findAnnotation}의 재귀 메타 탐색).</p>
 */
@Slf4j
@Aspect
public class GqlSchemaMappingAspect {

    /** Method → field name (SchemaMapping.field() 또는 method.getName() fallback) */
    private final ConcurrentMap<Method, String> fieldCache = new ConcurrentHashMap<>();

    /** Class → typeName (SchemaMapping.typeName() 또는 simpleName fallback) */
    private final ConcurrentMap<Class<?>, String> pathCache = new ConcurrentHashMap<>();

    protected final LoggedInfoService loggedInfoInterService;

    protected final CmAccessChecker accessChecker;

    public GqlSchemaMappingAspect(CmAccessChecker accessChecker, LoggedInfoService loggedInfoInterService) {
        this.loggedInfoInterService = loggedInfoInterService;
        this.accessChecker = accessChecker;
    }

    @Around("@annotation(org.springframework.graphql.data.method.annotation.SchemaMapping)")
    public Object aroundSchemaMapping(ProceedingJoinPoint joinPoint) {

        String gqlPath = resolveGqlPath(joinPoint);

        if (!loggedInfoInterService.isLogin()) {
            CmException e = new CmException(CmErrorCode.NOT_LOGIN);

            throw new CmGraphQLException(e);
        }

        CmUserInfo userInfo = loggedInfoInterService.loginUser();

        if (!accessChecker.check(userInfo.getOid(), gqlPath)) {
            CmException e = new CmException(CmErrorCode.ACCESS_DENIED);

            log.error("error gqlpath :{} ", gqlPath, e);

            throw new CmGraphQLException(e);
        }

        try {
            return joinPoint.proceed();
        } catch (CmException e) {
            throw new CmGraphQLException(e);
        } catch (Throwable t) {
            throw new CmGraphQLException(new CmException(CmErrorCode.COMMON_ERROR, t));
        }
    }

    /**
     * GQL 경로 계산: {@code GQL:typeName.field}. 동일 Method/Class 재진입 시 캐시 hit.
     *
     * <p>계산 흐름:</p>
     * <ol>
     *   <li>Method → field: 메서드 자신의 {@code @SchemaMapping} 또는 fallback으로 메서드명.</li>
     *   <li>Class → typeName: {@link AnnotationUtils#findAnnotation}로
     *       자기 자신·슈퍼클래스·인터페이스의 {@code @SchemaMapping}을 재귀 탐색. 없으면 simpleName.</li>
     * </ol>
     */
    private String resolveGqlPath(ProceedingJoinPoint jp) {
        MethodSignature signature = (MethodSignature) jp.getSignature();
        Method method = signature.getMethod();

        // 1) 필드명 캐시: computeIfAbsent로 원자성 보장
        String field = fieldCache.computeIfAbsent(method, m -> {
            SchemaMapping mapping = m.getAnnotation(SchemaMapping.class);
            return (mapping != null && !mapping.field().isEmpty()) ? mapping.field() : m.getName();
        });

        // 2) 타입명 캐시: 슈퍼클래스·인터페이스 메타 재귀 탐색
        Class<?> targetClass = jp.getTarget().getClass();
        String typeName = pathCache.computeIfAbsent(targetClass, c -> {
            SchemaMapping classMapping = AnnotationUtils.findAnnotation(c, SchemaMapping.class);
            return (classMapping != null && !classMapping.typeName().isEmpty())
                    ? classMapping.typeName()
                    : c.getSimpleName();
        });

        return GqlConst.PATH_PREFIX + typeName + "." + field;
    }
}
