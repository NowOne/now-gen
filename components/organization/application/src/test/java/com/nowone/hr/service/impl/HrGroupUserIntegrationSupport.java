package com.nowone.hr.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.persistence.jpa.HrGroupJPAdapterRepository;
import com.nowone.hr.persistence.jpa.HrGroupUserJPAdapterRepository;
import com.nowone.hr.persistence.jpa.HrUserJPAdapterRepository;
import com.nowone.hr.persistence.jpa.entity.HrGroupEntity;
import com.nowone.hr.persistence.jpa.entity.HrGroupMetaEntity;
import com.nowone.hr.persistence.jpa.entity.HrGroupUserEntity;
import com.nowone.hr.persistence.jpa.entity.HrUserEntity;
import com.nowone.hr.persistence.jpa.entity.HrUserMetaEntity;
import com.nowone.hr.persistence.jpa.repository.HrGroupJPARepository;
import com.nowone.hr.persistence.jpa.repository.HrGroupUserJPARepository;
import com.nowone.hr.persistence.jpa.repository.HrUserJPARepository;
import com.nowone.hr.service.event.HrGroupUserEventListener;
import com.nowone.hr.service.event.HrGroupUserHistoryRecorder;
import com.nowone.hr.service.validator.HrGroupUserValidator;
import com.nowone.hr.service.validator.HrGroupValidator;
import com.nowone.share.inter.ShareEventHistoryInterService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 테스트마다 독립된 스키마를 만들고 스레드별 트랜잭션에 연결된 실제 JPA 어댑터를 사용한다. */
abstract class HrGroupUserIntegrationSupport {
    EntityManagerFactory factory;
    EventPublisher publisher;
    final List<String> pathUpdates = new CopyOnWriteArrayList<>();
    final List<HrGroup.Event> groupPublished = new CopyOnWriteArrayList<>();
    final List<HrGroup.Event> groupCommitted = new CopyOnWriteArrayList<>();
    // 사용자 변경도 소속 변경과 같이 성공적으로 커밋한 것만 추적한다.
    final List<HrUser.Event> userEvents = new CopyOnWriteArrayList<>();
    private TransactionTemplate transactions;
    private AnnotationConfigApplicationContext events;
    EntityManager em;
    DefaultHrGroupUserService service;
    DefaultHrUserService usersService;
    HrUserJPAdapterRepository users;
    HrGroupJPAdapterRepository groups;
    final List<HrGroupUser.Event> committed = new CopyOnWriteArrayList<>();
    final ShareEventHistoryInterService history = org.mockito.Mockito.mock(ShareEventHistoryInterService.class);
    final List<HrGroupUser.Event> published = new CopyOnWriteArrayList<>();
    Runnable afterUserEdit = () -> {};
    Runnable beforeGroupLock = () -> {};
    Runnable beforeInsert = () -> {};

    Configuration database() {
        return new Configuration();
    }

    @BeforeEach
    void setUpDatabase() {
        factory = database()
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:hr_" + UUID.randomUUID() + ";LOCK_TIMEOUT=10000")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(HrUserEntity.class)
                .addAnnotatedClass(HrUserMetaEntity.class)
                .addAnnotatedClass(HrGroupEntity.class)
                .addAnnotatedClass(HrGroupMetaEntity.class)
                .addAnnotatedClass(HrGroupUserEntity.class)
                .buildSessionFactory();
        transactions = new TransactionTemplate(new JpaTransactionManager(factory));
        em = SharedEntityManagerCreator.createSharedEntityManager(factory);
        JpaRepositoryFactory repositories = new JpaRepositoryFactory(em);
        IdGenerator ids = () -> UUID.randomUUID().toString();
        ModelMapper mapper = new ModelMapper();
        // 소속 변경과 사용자 저장이 같은 영속성 컨텍스트에서 실제 사용자 행을 잠그도록 한다.
        HrUserJPARepository hrUserJPARepository = repositories.getRepository(HrUserJPARepository.class);
        HrGroupUserJPAdapterRepository relations =
                new HrGroupUserJPAdapterRepository(
                        repositories.getRepository(HrGroupUserJPARepository.class),
                        hrUserJPARepository,
                        em,
                        mapper,
                        ids) {
                    @Override
                    public HrGroupUser.DTO add(HrGroupUser.DTO dto) {
                        beforeInsert.run();
                        return super.add(dto);
                    }
                };
        groups = new HrGroupJPAdapterRepository(
                repositories.getRepository(HrGroupJPARepository.class), em, mapper, ids, "", "", "", "");
        // 사용자 조회에는 합성 식별자만 사용해 암호화 서비스나 운영 키가 필요 없다.
        users = new HrUserJPAdapterRepository(hrUserJPARepository, em, mapper, ids, null, null) {
            @Override
            protected String encryptData(String value) {
                // 테스트 전용 표식으로 암호화 대상 필드를 확인한다. 운영 키와 외부 서비스를 사용하지 않는다.
                return "test:" + value;
            }

            @Override
            protected String decryptData(String value) {
                // 원문 조회는 이 테스트의 합성 암호문에만 허용한다.
                if (!value.startsWith("test:")) {
                    throw new IllegalArgumentException("합성 연락처가 필요합니다.");
                }
                return value.substring(5);
            }

            @Override
            protected String hashData(String value) {
                return "digest:" + value;
            }

            @Override
            public HrUser.DTO edit(HrUser.DTO dto) {
                // 소속과 사용자가 DB에 반영된 직후 예외가 발생하는 상황을 재현한다.
                HrUser.DTO saved = super.edit(dto);
                afterUserEdit.run();
                return saved;
            }
        };
        // 격리 DB에서도 Spring이 실제 소속 리스너를 찾아 커밋 후 처리를 예약한다.
        events = new AnnotationConfigApplicationContext();
        events.registerBean(
                HrGroupUserEventListener.class,
                () -> new HrGroupUserEventListener(new HrGroupUserHistoryRecorder(history)));
        events.refresh();
        publisher = new EventPublisher() {
            @Override
            public <E extends AbstractEvent<?>> void publish(E event) {
                // 그룹 이동은 발행 시점과 커밋 확정 시점을 분리해 롤백 여부를 확인한다.
                if (event instanceof HrGroup.Event groupEvent) {
                    groupPublished.add(groupEvent);
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            groupCommitted.add(groupEvent);
                        }
                    });
                }
                if (event instanceof HrUser.Event userEvent) {
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            userEvents.add(userEvent);
                        }
                    });
                }
                if (event instanceof HrGroupUser.Event change) {
                    events.publishEvent(change);
                    published.add(change);
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            // 커밋된 발행 건만 관찰하고 이력 저장은 소속 리스너에 맡긴다.
                            committed.add(change);
                        }
                    });
                }
            }
        };
        service = new DefaultHrGroupUserService(ids, relations, publisher, new HrGroupUserValidator(groups, users));
        usersService = new DefaultHrUserService(
                ids, users, publisher, new com.nowone.hr.service.validator.HrUserValidator(), service);
        transactions.executeWithoutResult(status -> {
            for (String oid : List.of("u1", "u2")) {
                HrUserEntity user = new HrUserEntity();
                user.setOid(oid);
                user.setUserId(oid);
                user.setUserName(oid);
                user.setUserStatus("ACTIVE");
                user.setDivision("EMPLOYEE");
                user.setEmailVfYn("N");
                user.setPhoneVfYn("N");
                em.persist(user);
            }
            for (String oid : List.of("A", "B")) {
                HrGroupEntity group = new HrGroupEntity();
                group.setOid(oid);
                group.setGroupType("DEPT");
                group.setGroupId(oid);
                group.setGroupName(oid);
                em.persist(group);
            }
        });
    }

    @AfterEach
    void closeDatabase() {
        if (events != null) {
            events.close();
        }
        if (factory != null) {
            factory.close();
        }
    }

    /** 운영 설정과 분리한 H2 테스트 스키마에만 대표 전용 유일 키를 설치한다. */
    void installRepresentativeConstraint() {
        tx(() -> {
            em.unwrap(org.hibernate.Session.class)
                    .doWork(connection -> org.springframework.jdbc.datasource.init.ScriptUtils.executeSqlScript(
                            connection,
                            new org.springframework.core.io.ClassPathResource(
                                    "hr/group-user/active-representative-h2.sql")));
            return null;
        });
    }

    /** 실제 관리자 서버의 H2 하위 경로 갱신 SQL을 이동 검사에만 연결한다. */
    DefaultHrGroupService serviceWithPathQuery(EventPublisher groupEvents) throws IOException {
        Path root = Path.of("").toAbsolutePath();
        while (root != null && !Files.isRegularFile(root.resolve("settings.gradle"))) {
            root = root.getParent();
        }
        if (root == null) {
            throw new IOException("저장소 루트를 찾을 수 없습니다.");
        }
        Path xml = root.resolve("solutions/admin/src/main/resources/dbquery/db.query.h2.xml");
        Properties queries = new Properties();
        try (InputStream input = Files.newInputStream(xml)) {
            queries.loadFromXML(input);
        }
        String sql = queries.getProperty("query.cmm.tree.children.path.update");
        if (sql == null || sql.isBlank()) {
            throw new IOException("H2 하위 경로 갱신 쿼리가 없습니다.");
        }
        HrGroupJPAdapterRepository adapter =
                new HrGroupJPAdapterRepository(
                        new JpaRepositoryFactory(em).getRepository(HrGroupJPARepository.class),
                        em,
                        new ModelMapper(),
                        () -> "unused",
                        "",
                        "",
                        "",
                        sql) {
                    @Override
                    public HrGroup.DTO lockByOid(String oid) {
                        beforeGroupLock.run();
                        return super.lockByOid(oid);
                    }

                    @Override
                    public int updateChildrenPath(String oid, int offset) {
                        pathUpdates.add(oid);
                        return super.updateChildrenPath(oid, offset);
                    }
                };
        HrGroupValidator validator =
                new HrGroupValidator(adapter, org.mockito.Mockito.mock(HrGroupUserRepository.class));
        return new DefaultHrGroupService(() -> "unused", adapter, groupEvents, validator);
    }

    <T> T tx(Supplier<T> work) {
        return transactions.execute(status -> work.get());
    }

    HrGroupUser.DTO membership(String oid, String group, String representative, long start, long end) {
        return HrGroupUser.DTO
                .builder()
                .oid(oid)
                .userOid("u1")
                .groupOid(group)
                .orgYn(representative)
                .itemStatus("ENABLED")
                .startTime(start)
                .endTime(end)
                .build();
    }

    long active(String representative) {
        return tx(() -> em.createQuery(
                        "select count(r) from HrGroupUserEntity r where r.userOid='u1' and r.orgYn=:org and r.itemStatus='ENABLED'",
                        Long.class)
                .setParameter("org", representative)
                .getSingleResult());
    }
}
