package com.nowone.web.mvc.spring.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.nowone.am.persistence.AmRoleSubjectRepository;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmPermSubjectService;
import com.nowone.am.service.AmResourceService;
import com.nowone.am.service.AmRoleSubjectService;
import com.nowone.am.starter.AmBeanConfig;
import com.nowone.cm.cache.CmCache;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.cache.impl.StringCmCache;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.cm.event.impl.SpringEventPublisher;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.event.HrGroupUserHistoryRecorder;
import com.nowone.hr.starter.HrBeanConfig;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.inter.ShareEventHistoryInterService;
import com.nowone.share.inter.impl.DefaultShareEventHistoryInterService;
import com.nowone.share.persistence.jpa.entity.ShareHistoryEntity;
import com.nowone.share.starter.ShareBeanConfig;
import jakarta.persistence.EntityManagerFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/** 스캔이나 Boot 자동 구성 없이 필요한 슬라이스만 명시적으로 조합하는 테스트 하네스. */
final class RegisteredEventListenerTestConfig {

    private RegisteredEventListenerTestConfig() {}

    /** S5와 S6에서 같은 ADD 분기를 사용하되 관측 대상 OID는 시나리오별로 지정한다. */
    static ShareGroup.Event shareGroupAdded(String targetOid) {
        ShareGroup.DTO group = ShareGroup.DTO
                .builder()
                .oid(targetOid)
                .groupType("stage4")
                .compOid("comp-1")
                .groupName("Stage 4 group")
                .build();
        ShareGroup.Event event = ShareGroup.Event.builder()
                .eventType(ShareGroup.Event.ADD)
                .dto(group)
                .beforeDTO(group.toBuilder().groupName("Before ADD").build())
                .build();
        assertThat(event.hasValidTarget()).isTrue();
        return event;
    }

    /** S0 등록 목록 전용: 운영 빈 팩터리 세 개를 그대로 사용하며 이벤트·JPA 인프라는 구성하지 않는다. */
    @TestConfiguration(proxyBeanMethods = false)
    @Import({AmBeanConfig.class, HrDependencies.class, ShareBeanConfig.class, HistoryStubConfig.class})
    static class InventoryConfig {

        @Bean
        EventPublisher eventPublisher() {
            return mock(EventPublisher.class);
        }

        @Bean
        AmCacheInvalidationService amCacheInvalidationService() {
            return mock(AmCacheInvalidationService.class);
        }

        @Bean
        AmPermHashService amPermHashService() {
            return mock(AmPermHashService.class);
        }

        @Bean
        AmPermSubjectService amPermSubjectService() {
            return mock(AmPermSubjectService.class);
        }

        @Bean
        AmResourceService amResourceService() {
            return mock(AmResourceService.class);
        }

        @Bean
        AmRoleSubjectService amRoleSubjectService() {
            return mock(AmRoleSubjectService.class);
        }

        // 운영 @Primary 라우터가 기본 이름으로 고르는 후보만 대역으로 제공한다.
        @Bean
        AmRoleSubjectRepository amRoleSubjectJPAdapterRepository() {
            return mock(AmRoleSubjectRepository.class);
        }

        @Bean
        ShareEventHistoryInterService shareEventHistoryInterService() {
            return mock(ShareEventHistoryInterService.class);
        }
    }

    /** 등록 목록과 장애 검사에서 같은 HR 팩터리를 사용하고 캐시와 HR 저장소만 격리한다. */
    @TestConfiguration(proxyBeanMethods = false)
    // 운영에서 컴포넌트 스캔으로 주입하는 저장 빈만 추가하고 리스너는 운영 설정에서 가져온다.
    @Import({HrBeanConfig.class, HrGroupUserHistoryRecorder.class})
    static class HrDependencies {

        @Bean
        HrUserRepository hrUserRepository() {
            return mock(HrUserRepository.class);
        }

        @Bean
        HrGroupService hrGroupService() {
            return mock(HrGroupService.class);
        }

        // 운영 HR 팩터리의 @Qualifier 이름과 캐시의 제네릭 반환 타입을 보존한다.
        @Bean
        CmCache<HrUser.DTO> hrUserSolidCache() {
            return mock();
        }

        @Bean
        StringCmCache idToOidCache() {
            return mock(StringCmCache.class);
        }

        @Bean
        CmSolidCache<String> stringSolidCache() {
            return mock();
        }

        // HrBeanConfig를 통째로 가져오므로 리스너 외의 실제 검증기 빈도 생성된다.
        @Bean
        HrGroupRepository hrGroupRepository() {
            return mock(HrGroupRepository.class);
        }

        @Bean
        HrGroupUserRepository hrGroupUserRepository() {
            return mock(HrGroupUserRepository.class);
        }
    }

    /** 장애를 주입한 호출 외에는 실제 Share 서비스와 격리 JPA를 사용한다. */
    @TestConfiguration(proxyBeanMethods = false)
    @Import({
        HrDependencies.class,
        ShareEventJpaConfig.class,
        RegisteredEventListenerHistoryTest.PersistentHistoryConfig.class
    })
    static class HrHistoryConfig {

        @Bean
        @Primary
        ShareEventHistoryInterService controlledHistory(DefaultShareEventHistoryInterService delegate) {
            return mock(ShareEventHistoryInterService.class, org.mockito.AdditionalAnswers.delegatesTo(delegate));
        }
    }

    /** SHARE 동작용 공통 구성: 이력 서비스와 비동기 설정은 시나리오별로 별도 조합한다. */
    @TestConfiguration(proxyBeanMethods = false)
    @Import(ShareBeanConfig.class)
    @EnableTransactionManagement(proxyTargetClass = true)
    static class ShareEventJpaConfig {

        @Bean
        SpringEventPublisher springEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
            // Spring이 현재 컨텍스트를 주입한다. 별도 발행 대역이나 컴포넌트 스캔은 없다.
            return new SpringEventPublisher(applicationEventPublisher);
        }

        @Bean(destroyMethod = "shutdown")
        EmbeddedDatabase dataSource() {
            // 컨텍스트마다 다른 인메모리 DB를 열고 종료 시 닫는다. 운영 프로필/시드/DDL은 읽지 않는다.
            return new EmbeddedDatabaseBuilder()
                    .generateUniqueName(true)
                    .setType(EmbeddedDatabaseType.H2)
                    .build();
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
            LocalContainerEntityManagerFactoryBean factoryBean = new LocalContainerEntityManagerFactoryBean();
            factoryBean.setDataSource(dataSource);
            factoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            // 패키지 스캔 대신 Stage 1에서 검증한 이력 엔티티 하나만 매핑한다.
            factoryBean.setManagedTypes(PersistenceManagedTypes.of(ShareHistoryEntity.class.getName()));
            factoryBean.setJpaPropertyMap(Map.of(
                    "hibernate.hbm2ddl.auto", "create-drop",
                    "hibernate.hbm2ddl.halt_on_error", "true"));
            return factoryBean;
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
            return new JpaTransactionManager(entityManagerFactory);
        }
    }

    /** D2(a): 후속 커밋 시나리오가 동일 스레드에서 실행되도록 하며 S5에서는 이 구성을 제외한다. */
    @TestConfiguration(proxyBeanMethods = false)
    @EnableAsync(proxyTargetClass = true)
    static class SynchronousAsyncConfig {

        @Bean
        SyncTaskExecutor taskExecutor() {
            return new SyncTaskExecutor();
        }
    }

    /** S0 전용 빈 구성. 실제 이력 처리나 기록을 허용하지 않는다. */
    @TestConfiguration(proxyBeanMethods = false)
    static class HistoryStubConfig {

        @Bean
        EventHistoryService eventHistoryService() {
            return new RegistrationOnlyEventHistoryService();
        }
    }

    static final class RegistrationOnlyEventHistoryService implements EventHistoryService {

        private final EventHistoryService delegate;
        private final List<AbstractEvent<?>> addedEvents = new ArrayList<>();

        RegistrationOnlyEventHistoryService() {
            this(null);
        }

        /** 동기 동작 슬라이스에서는 ADD 분기의 진입 증거를 남긴 뒤 실제 이력 서비스로 전달한다. */
        RegistrationOnlyEventHistoryService(EventHistoryService delegate) {
            this.delegate = delegate;
        }

        List<AbstractEvent<?>> addedEvents() {
            return List.copyOf(addedEvents);
        }

        @Override
        public void add(AbstractEvent<?> event) {
            if (delegate == null) {
                throw new AssertionError("S0는 이벤트 이력 처리를 실행하지 않는다.");
            }
            addedEvents.add(event);
            delegate.add(event);
        }
    }
}
