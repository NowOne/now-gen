package com.nowone.login.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Method;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionAttribute;

class DefaultLoginUserInfoServiceTest {

    /** 내부 edit 호출은 프록시를 통과하지 않으므로 계정 잠금 전에 외부 진입점에서 쓰기 트랜잭션이 필요하다. */
    @ParameterizedTest
    @ValueSource(strings = {"initPassword", "changePassword"})
    void passwordUpdatesRequireWritableTransaction(String operation) throws NoSuchMethodException {
        Class<DefaultLoginUserInfoService> service = DefaultLoginUserInfoService.class;
        Method method = service.getMethod(operation, String.class, String.class, String.class, String.class);
        TransactionAttribute attribute =
                new AnnotationTransactionAttributeSource().getTransactionAttribute(method, service);

        assertNotNull(attribute);
        assertFalse(attribute.isReadOnly());
        assertEquals(TransactionDefinition.PROPAGATION_REQUIRED, attribute.getPropagationBehavior());
    }
}
