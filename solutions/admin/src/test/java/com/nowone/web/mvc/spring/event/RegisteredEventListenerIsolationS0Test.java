package com.nowone.web.mvc.spring.event;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.nowone.am.persistence.AmRoleSubjectRepository;
import com.nowone.am.service.event.AmPermEventListener;
import com.nowone.am.service.event.AmPermHashEventListener;
import com.nowone.am.service.event.AmPermHashListEventListener;
import com.nowone.am.service.event.AmPermSubjectCondEventListener;
import com.nowone.am.service.event.AmPermSubjectEventListener;
import com.nowone.am.service.event.AmResourceEventListener;
import com.nowone.am.service.event.AmRoleEventListener;
import com.nowone.am.service.event.AmRolePermEventListener;
import com.nowone.am.service.event.AmRoleSubjectEventListener;
import com.nowone.am.starter.AmBeanConfig;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.EventListener;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.event.impl.SpringEventPublisher;
import com.nowone.hr.service.event.HrGroupEventListener;
import com.nowone.hr.service.event.HrGroupMetaEventListener;
import com.nowone.hr.service.event.HrGroupUserEventListener;
import com.nowone.hr.service.event.HrUserEventListener;
import com.nowone.hr.service.event.HrUserMetaEventListener;
import com.nowone.hr.starter.HrBeanConfig;
import com.nowone.share.service.event.ShareConfigEventListener;
import com.nowone.share.service.event.ShareGroupEventListener;
import com.nowone.share.starter.ShareBeanConfig;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.HistoryStubConfig;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.InventoryConfig;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.RegistrationOnlyEventHistoryService;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.ShareEventJpaConfig;
import com.nowone.web.mvc.spring.event.RegisteredEventListenerTestConfig.SynchronousAsyncConfig;
import jakarta.persistence.EntityManagerFactory;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.type.MethodMetadata;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.test.context.support.TestPropertySourceUtils;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

/** S0은 실제 빈 목록과 주입만 확인한다. 이벤트를 발행하거나 리스너의 on()을 호출하지 않는다. */
class RegisteredEventListenerIsolationS0Test {

    private static final Map<String, Class<?>> EXPECTED_AM_LISTENERS = Map.of(
            "amPermEventListener", AmPermEventListener.class,
            "amPermHashEventListener", AmPermHashEventListener.class,
            "amPermHashListEventListener", AmPermHashListEventListener.class,
            "amPermSubjectCondEventListener", AmPermSubjectCondEventListener.class,
            "amPermSubjectEventListener", AmPermSubjectEventListener.class,
            "amResourceEventListener", AmResourceEventListener.class,
            "amRoleEventListener", AmRoleEventListener.class,
            "amRolePermEventListener", AmRolePermEventListener.class,
            // 운영 @Bean 메서드에 있는 철자까지 등록 계약으로 고정한다.
            "amRoleSbujectEventListener", AmRoleSubjectEventListener.class);

    private static final Map<String, Class<?>> EXPECTED_HR_LISTENERS = Map.of(
            "hrGroupEventListener", HrGroupEventListener.class,
            "hrGroupMetaEventListener", HrGroupMetaEventListener.class,
            "hrGroupUserEventListener", HrGroupUserEventListener.class,
            "hrUserEventListener", HrUserEventListener.class,
            "hrUserMetaEventListener", HrUserMetaEventListener.class);

    private static final Map<String, Class<?>> EXPECTED_SHARE_LISTENERS = Map.of(
            "shareConfigEventListener", ShareConfigEventListener.class,
            "shareGroupEventListener", ShareGroupEventListener.class);

    /** 소속 이력 경로가 추가된 뒤에도 승인한 16종만 각 운영 팩터리에서 한 번씩 등록해야 한다. */
    @Test
    void listsExactlyTheSixteenListenersFromProductionBeanFactories() {
        try (AnnotationConfigApplicationContext context =
                new AnnotationConfigApplicationContext(InventoryConfig.class)) {
            Map<String, Class<?>> actual = listenerTypes(context);
            Map<String, Class<?>> expected = new TreeMap<>(EXPECTED_AM_LISTENERS);
            expected.putAll(EXPECTED_HR_LISTENERS);
            expected.putAll(EXPECTED_SHARE_LISTENERS);

            // 소속 리스너만 등록 범위에 추가하며 다른 리스너의 누락과 불필요한 추가도 함께 검사한다.
            assertEquals(expected, actual);
            assertFactoryMethods(context, EXPECTED_AM_LISTENERS, AmBeanConfig.class);
            assertFactoryMethods(context, EXPECTED_HR_LISTENERS, HrBeanConfig.class);
            assertFactoryMethods(context, EXPECTED_SHARE_LISTENERS, ShareBeanConfig.class);
            assertRepresentativeInjection(context);
            assertSame(
                    context.getBean("amRoleSubjectJPAdapterRepository"),
                    context.getBean(AmRoleSubjectRepository.class));

            System.out.printf("S0 목록 (%d): %s%n", actual.size(), actual);
        }
    }

    /** 기본 저장소와 솔루션 저장소가 함께 있을 때 설정한 저장소와 솔루션 발행기가 그대로 주입돼야 한다. */
    @Test
    void usesSolutionRepositoryAndPublisher() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            AmRoleSubjectRepository amRoleSubjectRepository = mock(AmRoleSubjectRepository.class);
            context.registerBean("customRepository", AmRoleSubjectRepository.class, () -> amRoleSubjectRepository);
            TestPropertySourceUtils.addInlinedPropertiesToEnvironment(
                    context, "bean.am.rolesubject.repository=customRepository");
            context.register(InventoryConfig.class);
            context.refresh();

            assertSame(amRoleSubjectRepository, context.getBean(AmRoleSubjectRepository.class));
            HrUserEventListener listener = context.getBean(HrUserEventListener.class);
            assertSame(context.getBean(EventPublisher.class), ReflectionTestUtils.getField(listener, "eventPublisher"));
        }
    }

    /** 저장소 이름이 잘못되면 기본 JPA 구현으로 바꾸지 않고 조립에 실패해야 한다. */
    @Test
    void rejectsUnknownSolutionRepository() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            TestPropertySourceUtils.addInlinedPropertiesToEnvironment(
                    context, "bean.am.rolesubject.repository=missingRepository");
            context.register(InventoryConfig.class);

            assertThatThrownBy(context::refresh)
                    .hasRootCauseInstanceOf(IllegalStateException.class)
                    .hasStackTraceContaining("No bean named 'missingRepository'")
                    .hasStackTraceContaining("amRoleSubjectJPAdapterRepository");
        }
    }

    @Test
    void registersTheRepresentativeListenerInTheReusableShareHarness() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(
                ShareEventJpaConfig.class, SynchronousAsyncConfig.class, HistoryStubConfig.class)) {
            // 후속 동작용 슬라이스에도 운영 SHARE 팩터리 두 개만 존재해야 한다.
            assertEquals(EXPECTED_SHARE_LISTENERS, listenerTypes(context));
            assertFactoryMethods(context, EXPECTED_SHARE_LISTENERS, ShareBeanConfig.class);
            assertRepresentativeInjection(context);
            assertTrue(AopUtils.isCglibProxy(context.getBean("shareGroupEventListener")));

            // 인프라 빈과 연결만 확인한다. 트랜잭션 시작, 이벤트 전달, 이력 행 쓰기는 수행하지 않는다.
            assertInstanceOf(SpringEventPublisher.class, context.getBean("springEventPublisher"));
            assertInstanceOf(SyncTaskExecutor.class, context.getBean("taskExecutor"));
            EmbeddedDatabase dataSource = context.getBean("dataSource", EmbeddedDatabase.class);
            EntityManagerFactory entityManagerFactory =
                    context.getBean("entityManagerFactory", EntityManagerFactory.class);
            JpaTransactionManager transactionManager =
                    context.getBean("transactionManager", JpaTransactionManager.class);
            assertSame(entityManagerFactory, transactionManager.getEntityManagerFactory());
            assertSame(dataSource, transactionManager.getDataSource());

            System.out.println("S0 SHARE: 운영 ShareBeanConfig#shareGroupEventListener, 클래스 기반 프록시, "
                    + "동일 EventHistoryService stub 주입 및 H2/JPA/동기 실행기 빈 확인");
        }
    }

    private static Map<String, Class<?>> listenerTypes(AnnotationConfigApplicationContext context) {
        Map<String, Class<?>> types = new TreeMap<>();
        for (String beanName : context.getBeanNamesForType(EventListener.class)) {
            types.put(beanName, AopUtils.getTargetClass(context.getBean(beanName)));
        }
        return types;
    }

    private static void assertFactoryMethods(
            AnnotationConfigApplicationContext context, Map<String, Class<?>> listeners, Class<?> configClass) {
        for (String beanName : listeners.keySet()) {
            // 이름·타입을 맞춘 복제 테스트 빈은 통과시키지 않는다. 실제 @Bean의 선언 클래스를 확인한다.
            AnnotatedBeanDefinition definition = assertInstanceOf(
                    AnnotatedBeanDefinition.class, context.getBeanFactory().getBeanDefinition(beanName), beanName);
            MethodMetadata factoryMethod = definition.getFactoryMethodMetadata();
            assertNotNull(factoryMethod, beanName);
            assertEquals(configClass.getName(), factoryMethod.getDeclaringClassName(), beanName);
            assertEquals(beanName, factoryMethod.getMethodName(), beanName);
        }
    }

    private static void assertRepresentativeInjection(AnnotationConfigApplicationContext context) {
        EventHistoryService eventHistoryService = context.getBean("eventHistoryService", EventHistoryService.class);
        assertInstanceOf(RegistrationOnlyEventHistoryService.class, eventHistoryService);
        Object listener = AopTestUtils.getUltimateTargetObject(context.getBean("shareGroupEventListener"));
        assertInstanceOf(ShareGroupEventListener.class, listener);
        // stub 존재 확인만으로는 부족하므로 실제 생성자 주입 필드가 같은 인스턴스인지 대조한다.
        assertSame(eventHistoryService, ReflectionTestUtils.getField(listener, "eventHistoryService"));
    }
}
