package com.nowone.share.service.event;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.nowone.cm.cache.impl.DefaultCmCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.cm.exception.CmException;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.cmm.dto.ShareIpFilter;
import com.nowone.share.inter.impl.DefaultShareModelInterService;
import com.nowone.share.persistence.jpa.ShareCodeJPAdapterRepository;
import com.nowone.share.persistence.jpa.ShareConfigJPAdapterRepository;
import com.nowone.share.persistence.jpa.ShareIpFilterJPAdapterRepository;
import com.nowone.share.persistence.jpa.entity.ShareCodeEntity;
import com.nowone.share.persistence.jpa.entity.ShareConfigEntity;
import com.nowone.share.persistence.jpa.entity.ShareIpFilterEntity;
import com.nowone.share.persistence.jpa.repository.ShareCodeJPARepository;
import com.nowone.share.persistence.jpa.repository.ShareConfigJPARepository;
import com.nowone.share.persistence.jpa.repository.ShareIpFilterJPARepository;
import com.nowone.share.service.ShareCodeService;
import com.nowone.share.service.ShareConfigService;
import com.nowone.share.service.ShareIpFilterService;
import com.nowone.share.service.impl.DefaultShareCodeService;
import com.nowone.share.service.impl.DefaultShareConfigService;
import com.nowone.share.service.impl.DefaultShareIpFilterService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.modelmapper.ModelMapper;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

class ShareModelCacheIntegrationTest {
    private static final String CONFIG = "SHARE_CONFIG_MAP:company";
    private static final String CODE = "SHARE_CODE:company:kind";
    private static final String OTHER_CODE = "SHARE_CODE:company:other";
    private static final String IP = "COMMON_IP:company";
    private static final String UNRELATED = "SHARE_CONFIG_MAP:another";
    private final java.util.concurrent.atomic.AtomicLong nanos = new java.util.concurrent.atomic.AtomicLong();
    private final DefaultCmCache<Object> cache =
            spy(new DefaultCmCache<>(com.github.benmanes.caffeine.cache.Caffeine.newBuilder()
                    .ticker(nanos::get)
                    .expireAfterWrite(java.time.Duration.ofMinutes(5))
                    .maximumSize(1000)
                    .build()));
    private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
    private final EventHistoryService history = mock(EventHistoryService.class);
    private final List<AbstractEvent<?>> published = new CopyOnWriteArrayList<>();
    private TransactionTemplate tx;
    private DefaultShareModelInterService model;
    private ShareConfigService configs;
    private ShareCodeService codes;
    private ShareIpFilterService ips;

    @EnableTransactionManagement(proxyTargetClass = true)
    static class Transactions {}

    /** 독립 H2와 실제 서비스·저장소를 연결한다. 캐시 리스너는 운영 서버처럼 컴포넌트 스캔으로 찾는다. */
    @BeforeEach
    void setUp() {
        EntityManagerFactory factory = new Configuration()
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:cache_" + UUID.randomUUID())
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(ShareConfigEntity.class)
                .addAnnotatedClass(ShareCodeEntity.class)
                .addAnnotatedClass(ShareIpFilterEntity.class)
                .buildSessionFactory();
        EntityManager em = SharedEntityManagerCreator.createSharedEntityManager(factory);
        JpaRepositoryFactory repos = new JpaRepositoryFactory(em);
        ModelMapper mapper = new ModelMapper();
        IdGenerator ids = () -> UUID.randomUUID().toString();
        context.registerBean(EntityManagerFactory.class, () -> factory);
        context.registerBean(EventHistoryService.class, () -> history);
        context.register(ShareConfigEventListener.class);
        context.registerBean(JpaTransactionManager.class, () -> new JpaTransactionManager(factory));
        context.registerBean(IdGenerator.class, () -> ids);
        context.registerBean(
                ShareConfigJPAdapterRepository.class,
                () -> new ShareConfigJPAdapterRepository(
                        repos.getRepository(ShareConfigJPARepository.class), em, mapper, ids));
        context.registerBean(
                ShareCodeJPAdapterRepository.class,
                () -> new ShareCodeJPAdapterRepository(
                        repos.getRepository(ShareCodeJPARepository.class), em, mapper, ids));
        context.registerBean(
                ShareIpFilterJPAdapterRepository.class,
                () -> new ShareIpFilterJPAdapterRepository(
                        repos.getRepository(ShareIpFilterJPARepository.class), em, mapper, ids));
        context.registerBean("cmObjectCache", DefaultCmCache.class, () -> cache);
        context.registerBean(EventPublisher.class, () -> new EventPublisher() {
            /** 실제 Spring 이벤트로 전달하면서 발행 내용과 횟수를 확인할 수 있게 보관한다. */
            @Override
            public <E extends AbstractEvent<?>> void publish(E event) {
                published.add(event);
                context.publishEvent(event);
            }
        });
        context.register(
                Transactions.class,
                DefaultShareConfigService.class,
                DefaultShareCodeService.class,
                DefaultShareIpFilterService.class,
                DefaultShareModelInterService.class);
        context.scan("com.nowone.share.service.event");
        context.refresh();
        model = context.getBean(DefaultShareModelInterService.class);
        configs = context.getBean(ShareConfigService.class);
        codes = context.getBean(ShareCodeService.class);
        ips = context.getBean(ShareIpFilterService.class);
        tx = new TransactionTemplate(context.getBean(JpaTransactionManager.class));
    }

    /** 세 모델을 같은 요청에서 조회해 설정, 코드 이름과 공통 IP 제목이 모두 일치하는지 확인한다. */
    private void assertModelValues(String config, String code, String ip) {
        assertAll(
                () -> assertEquals(config, model.getConfig().get("key")),
                () -> assertEquals(code, model.getCodeMap("kind").get("code")),
                () -> assertEquals(
                        ip,
                        model.listCommonIpFilter().stream()
                                .map(ShareIpFilter.DTO::getIpTitle)
                                .findFirst()
                                .orElse(null)));
    }

    /** 빈 캐시에서 등록·수정·삭제 후 조회해도 롤백한 결과가 다음 요청에 남지 않아야 한다. */
    @ParameterizedTest
    @ValueSource(strings = {"add", "edit", "remove"})
    void rollbackDoesNotLeaveUncommittedValues(String operation) {
        if (!operation.equals("add")) {
            write(this::addAll);
        }
        tx.executeWithoutResult(status -> write(() -> {
            switch (operation) {
                case "add" -> {
                    addAll();
                    assertModelValues("secret", "old", "sample");
                }
                case "edit" -> {
                    editAll();
                    assertModelValues("new", "new", "new");
                }
                case "remove" -> {
                    removeAll();
                    assertModelValues(null, null, null);
                }
                default -> throw new AssertionError(operation);
            }
            status.setRollbackOnly();
        }));
        write(() -> {
            if (operation.equals("add")) {
                assertModelValues(null, null, null);
            } else {
                assertModelValues("secret", "old", "sample");
            }
        });
    }

    /** 다른 요청이 커밋 전에 채운 이전 값은 커밋 직후 제거되고 롤백 시 유지되어야 한다. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void concurrentReaderSeesOnlyCommittedValues(boolean rollback) {
        write(this::addAll);
        try (ExecutorService worker = Executors.newSingleThreadExecutor()) {
            tx.executeWithoutResult(status -> {
                write(() -> {
                    editAll();
                    assertModelValues("new", "new", "new");
                });
                Future<?> reader = worker.submit(() -> write(() -> assertModelValues("secret", "old", "sample")));
                assertDoesNotThrow(() -> reader.get(8, TimeUnit.SECONDS));
                if (rollback) {
                    status.setRollbackOnly();
                }
            });
        }
        write(() -> {
            if (rollback) {
                assertModelValues("secret", "old", "sample");
            } else {
                assertModelValues("new", "new", "new");
            }
        });
    }

    /** 읽기 전용 트랜잭션은 캐시를 채우고 쓰기 트랜잭션도 이미 커밋된 캐시 적중값을 유지한다. */
    @Test
    void readOnlyLoadsCacheAndWarmReadsStayStable() {
        write(this::addAll);
        TransactionTemplate readOnly = new TransactionTemplate(tx.getTransactionManager());
        readOnly.setReadOnly(true);
        readOnly.executeWithoutResult(status -> write(() -> assertModelValues("secret", "old", "sample")));
        for (String key : List.of(CONFIG, CODE, IP)) {
            assertTrue(cache.get(key).isPresent(), key);
        }
        tx.executeWithoutResult(status -> write(() -> {
            editAll();
            assertModelValues("secret", "old", "sample");
            status.setRollbackOnly();
        }));
        write(() -> assertModelValues("secret", "old", "sample"));
    }

    /** 각 테스트가 사용한 세션 팩토리와 빈을 해제한다. */
    @AfterEach
    void tearDown() {
        context.close();
    }

    /** 빈 목록도 캐시에 남을 수 있어 등록부터 OID만 있는 삭제까지 매 커밋 직후의 키를 확인한다. */
    @Test
    void invalidatesOnlyAffectedKeysOnEveryCommit() {
        for (Runnable change : List.<Runnable>of(this::addAll, this::editAll, this::removeAll)) {
            warm();
            tx.executeWithoutResult(status -> {
                write(change);
                assertWarm();
            });
            assertTrue(cache.get(CONFIG).isEmpty());
            assertTrue(cache.get(CODE).isEmpty());
            assertTrue(cache.get(IP).isEmpty());
            assertTrue(cache.get(OTHER_CODE).isPresent());
            assertTrue(cache.get(UNRELATED).isPresent());
        }
        assertEquals(
                List.of("ADD", "ADD", "ADD", "EDIT", "EDIT", "EDIT", "REMOVE", "REMOVE", "REMOVE"),
                published.stream().map(AbstractEvent::getEventType).toList());
        for (AbstractEvent<?> event : published) {
            if (event instanceof ShareConfig.Event config) {
                assertEquals("cfg", config.getTargetOid());
                assertNull(config.getDto().getConfigValue());
                if (config.getBeforeDTO() != null) {
                    assertNull(config.getBeforeDTO().getConfigValue());
                }
            }
        }
    }

    /** 캐시용 설정 이벤트는 감사 대상을 늘리지 않고 기존 일반 설정 이벤트는 계속 이력 리스너로 전달한다. */
    @Test
    void cacheChangesKeepExistingHistoryScope() {
        write(this::addAll);
        write(this::editAll);
        write(this::removeAll);
        verifyNoInteractions(history);
        ShareConfig.Event existing = new ShareConfig.Event(
                ShareConfig.Event.ADD, ShareConfig.DTO.builder().oid("existing").build());
        tx.executeWithoutResult(status -> context.publishEvent(existing));
        verify(history).add(existing);
    }

    /** 필수 감사 저장소 장애 시 설정 변경도 같은 트랜잭션에서 취소되어 캐시가 유지된다. */
    @Test
    void rollsBackConfigurationOnMandatoryAuditFailure() {
        context.getEnvironment()
                .getPropertySources()
                .addFirst(new MapPropertySource("policy", Map.of("now.audit.share-config.delivery", "MANDATORY")));
        warm();
        doThrow(new IllegalStateException("unavailable")).when(history).add(any());
        assertThrows(IllegalStateException.class, () -> write(this::addAll));
        assertNull(configs.get("cfg"));
        assertWarm();
    }

    /** 중요도별 저장 장애에서 실제 커밋, 재시도 수, 중요 사건의 대체 파일과 비밀 설정값 비노출을 확인한다. */
    @ParameterizedTest(name = "routesAuditFailureByImportance({index})")
    @ValueSource(strings = {"IMPORTANT", "NORMAL", "OPTIONAL"})
    void routesAuditFailureByImportance(String delivery, @TempDir Path output) throws Exception {
        context.getEnvironment()
                .getPropertySources()
                .addFirst(new MapPropertySource(
                        "policy",
                        Map.of(
                                "now.audit.share-config.delivery",
                                delivery,
                                "now.audit.share-config.fallback-directory",
                                output.toString())));
        doThrow(new IllegalStateException("secret")).when(history).add(any());
        List<ILoggingEvent> entries = captureLogs(() -> write(this::addAll));
        assertEquals(1, entries.size());
        ILoggingEvent warning = entries.getFirst();
        assertEquals(Level.WARN, warning.getLevel());
        assertTrue(warning.getFormattedMessage().contains(delivery));
        assertFalse(warning.getFormattedMessage().contains("secret"));
        assertNull(warning.getThrowableProxy());
        assertEquals("secret", configs.get("cfg").getConfigValue());
        verify(history, times(delivery.equals("NORMAL") ? 3 : 1)).add(any());
        try (java.util.stream.Stream<Path> paths = Files.list(output)) {
            List<Path> files = paths.toList();
            assertEquals(delivery.equals("IMPORTANT") ? 1 : 0, files.size());
            if (!files.isEmpty()) {
                String content = Files.readString(files.getFirst());
                assertTrue(content.contains("cfg"));
                assertTrue(content.contains("company"));
                assertFalse(content.contains("secret"));
            }
        }
    }

    /** 기본 캐시가 내부에서 예외를 처리해 키가 남는 경우에는 무효화 여부를 확인하도록 경고한다. */
    @Test
    void warnsWhenRemovalReturnsWithCachedKey() {
        warm();
        doNothing().when(cache).remove(CONFIG);
        List<ILoggingEvent> entries = captureLogs(() -> write(this::addAll));
        assertEquals(1, entries.size());
        assertEquals(Level.WARN, entries.getFirst().getLevel());
        assertTrue(entries.getFirst().getFormattedMessage().contains("ShareConfig"));
        assertFalse(entries.getFirst().getFormattedMessage().contains("company"));
        assertEquals("secret", configs.get("cfg").getConfigValue());
        assertTrue(cache.get(IP).isEmpty());
        assertTrue(cache.get(CODE).isEmpty());
    }

    /** 원본 트랜잭션이 취소되면 세 이벤트 모두 캐시 후처리를 생략한다. */
    @Test
    void rollbackPreservesCachedValues() {
        warm();
        tx.executeWithoutResult(status -> {
            write(this::addAll);
            status.setRollbackOnly();
        });
        assertEquals(3, published.size());
        assertWarm();
        assertNull(configs.get("cfg"));
    }

    /** 코드 유형을 바꾸거나 공통 IP를 일반 IP로 이동하면 변경 전후의 목록을 정확히 제거한다. */
    @Test
    void movesBetweenTypesAndSkipsPrivateIps() {
        write(this::addAll);
        warm();
        write(() -> {
            codes.edit(ShareCode.DTO.builder().oid("code").codeType("other").build());
            ips.edit(ShareIpFilter.DTO.builder().oid("ip").entityType("USER").build());
        });
        assertTrue(cache.get(CODE).isEmpty());
        assertTrue(cache.get(OTHER_CODE).isEmpty());
        assertTrue(cache.get(IP).isEmpty());
        assertTrue(cache.get(CONFIG).isPresent());
        warm();
        write(() ->
                ips.edit(ShareIpFilter.DTO.builder().oid("ip").ipTitle("local").build()));
        assertWarm();
        write(() -> ips.edit(ShareIpFilter.DTO
                .builder()
                .oid("ip")
                .entityType(CmConst.IpGroupType.COMMON)
                .build()));
        assertTrue(cache.get(IP).isEmpty());
    }

    /** 키별 제거 오류는 커밋과 나머지 무효화에 영향을 주지 않고 경고에 원문 키와 예외 내용을 남기지 않는다. */
    @Test
    void evictionFailureKeepsCommitAndContinuesWithOtherKey() {
        write(this::addAll);
        warm();
        for (String key : List.of(CONFIG, CODE, IP)) {
            doThrow(new IllegalStateException("private-message")).when(cache).remove(key);
        }
        List<ILoggingEvent> entries = captureLogs(() -> tx.executeWithoutResult(status -> write(() -> {
            configs.edit(
                    ShareConfig.DTO.builder().oid("cfg").configValue("changed").build());
            codes.edit(ShareCode.DTO.builder().oid("code").codeType("other").build());
            ips.edit(ShareIpFilter.DTO.builder().oid("ip").ipTitle("changed").build());
        })));
        assertEquals("changed", configs.get("cfg").getConfigValue());
        assertEquals("other", codes.get("code").getCodeType());
        assertEquals("changed", ips.get("ip").getIpTitle());
        assertTrue(cache.get(OTHER_CODE).isEmpty());
        assertEquals(3, entries.size());
        for (ILoggingEvent entry : entries) {
            assertEquals(Level.WARN, entry.getLevel());
            assertTrue(entry.getFormattedMessage().contains("IllegalStateException"));
            assertFalse(entry.getFormattedMessage().contains("company"));
            assertFalse(entry.getFormattedMessage().contains("private-message"));
            assertNull(entry.getThrowableProxy());
        }
    }

    /** 업무 로그만 수집하고 테스트가 끝나면 로거에서 수집기를 분리한다. */
    private List<ILoggingEvent> captureLogs(Runnable action) {
        Logger logger = (Logger) LoggerFactory.getLogger("com.nowone.share.service.event");
        ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
        try {
            action.run();
            return logs.list;
        } finally {
            logger.detachAppender(logs);
            logs.stop();
        }
    }

    /** 값 수정이 끝나기 전 같은 행의 유형 이동은 대기해야 한다. 코드와 IP를 각각 검증한다. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void sameRowMoveWaitsForValueCommit(boolean code) throws Exception {
        seedBeforeMove();
        CountDownLatch started = new CountDownLatch(1);
        try (ExecutorService worker = Executors.newSingleThreadExecutor()) {
            Future<?> move = tx.execute(status -> {
                write(() -> changeValue(code));
                Future<?> competing = worker.submit(() -> tx.executeWithoutResult(inner -> {
                    started.countDown();
                    write(() -> moveType(code));
                }));
                assertDoesNotThrow(() -> {
                    assertTrue(started.await(5, TimeUnit.SECONDS));
                });
                assertThrows(TimeoutException.class, () -> competing.get(400, TimeUnit.MILLISECONDS));
                return competing;
            });
            move.get(8, TimeUnit.SECONDS);
        }
        if (code) {
            assertEquals("other", codes.get("code").getCodeType());
            assertEquals("final", codes.get("code").getCodeName());
        } else {
            assertEquals(CmConst.IpGroupType.COMMON, ips.get("ip").getEntityType());
            assertEquals("192.0.2.44", ips.get("ip").getIpValue());
        }
    }

    /** 외부 트랜잭션에서 미리 읽은 유형이 바뀌면 부분 수정과 삭제 모두 이동 후 재적재된 키를 비워야 한다. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void reloadsCurrentTypeAfterConcurrentMove(boolean deleting) {
        seedBeforeMove();
        try (ExecutorService worker = Executors.newSingleThreadExecutor()) {
            tx.executeWithoutResult(status -> {
                assertEquals("kind", codes.get("code").getCodeType());
                assertEquals("USER", ips.get("ip").getEntityType());
                Future<?> moved = worker.submit(() -> write(() -> {
                    moveType(true);
                    moveType(false);
                    // 유형을 옮긴 뒤 다른 요청이 첫 조회를 수행한 상황을 재현한다.
                    cache.put(OTHER_CODE, codes.get("code").getCodeName());
                    cache.put(IP, ips.get("ip").getIpValue());
                }));
                assertDoesNotThrow(() -> moved.get(8, TimeUnit.SECONDS));
                cache.put(CODE, "unrelated");
                write(() -> {
                    if (deleting) {
                        codes.remove(ShareCode.DTO.builder().oid("code").build());
                        ips.remove(ShareIpFilter.DTO.builder().oid("ip").build());
                    } else {
                        changeValue(true);
                        changeValue(false);
                    }
                });
                assertEquals("old", cache.get(OTHER_CODE).orElseThrow());
                assertEquals("192.0.2.1", cache.get(IP).orElseThrow());
            });
        }
        assertAll(
                () -> assertTrue(cache.get(OTHER_CODE).isEmpty(), "이동한 코드 유형"),
                () -> assertTrue(cache.get(IP).isEmpty(), "공통 IP"),
                () -> assertEquals("unrelated", cache.get(CODE).orElseThrow()));
        if (deleting) {
            assertNull(codes.get("code"));
            assertNull(ips.get("ip"));
        } else {
            assertEquals("final", codes.get("code").getCodeName());
            assertEquals("192.0.2.44", ips.get("ip").getIpValue());
        }
    }

    /** 잠글 행이 없을 때 수정은 실패하고 삭제는 빈 결과를 반환하며 캐시 이벤트는 발생하지 않는다. */
    @Test
    void missingRowsKeepOriginalWriteContract() {
        warm();
        write(() -> {
            ShareCode.DTO code = ShareCode.DTO.builder().oid("missing").build();
            ShareIpFilter.DTO ip = ShareIpFilter.DTO.builder().oid("missing").build();
            assertThrows(CmException.class, () -> codes.edit(code));
            assertThrows(CmException.class, () -> ips.edit(ip));
            assertNull(codes.remove(code));
            assertNull(ips.remove(ip));
        });
        assertTrue(published.isEmpty());
        assertWarm();
    }

    /** 같은 트랜잭션에서 앞선 변경을 버리지 않고 연속된 수정도 모두 저장해야 한다. */
    @Test
    void repeatedEditsPreservePendingChanges() {
        seedBeforeMove();
        tx.executeWithoutResult(status -> write(() -> {
            changeValue(true);
            changeValue(false);
            moveType(true);
            moveType(false);
        }));
        assertEquals("final", codes.get("code").getCodeName());
        assertEquals("other", codes.get("code").getCodeType());
        assertEquals("192.0.2.44", ips.get("ip").getIpValue());
        assertEquals(CmConst.IpGroupType.COMMON, ips.get("ip").getEntityType());
    }

    /** 같은 테이블의 다른 행은 바깥 수정이 끝나기 전에 커밋할 수 있고 롤백 후 잠금은 해제된다. */
    @Test
    void differentRowsProgressAndRollbackReleasesLocks() throws Exception {
        seedBeforeMove();
        write(() -> {
            codes.add(codes.get("code").toBuilder()
                    .oid("second")
                    .code("second")
                    .sortOrder(2L)
                    .build());
            ips.add(ips.get("ip").toBuilder().oid("second").ipValue("192.0.2.2").build());
        });
        try (ExecutorService worker = Executors.newSingleThreadExecutor()) {
            tx.executeWithoutResult(status -> {
                write(() -> {
                    changeValue(true);
                    changeValue(false);
                });
                Future<?> independent = worker.submit(() -> write(() -> {
                    codes.edit(ShareCode.DTO
                            .builder()
                            .oid("second")
                            .codeName("other-name")
                            .build());
                    ips.edit(ShareIpFilter.DTO
                            .builder()
                            .oid("second")
                            .ipTitle("other-title")
                            .build());
                }));
                assertDoesNotThrow(() -> independent.get(8, TimeUnit.SECONDS));
                status.setRollbackOnly();
            });
            assertEquals("other-name", codes.get("second").getCodeName());
            assertEquals("other-title", ips.get("second").getIpTitle());
            assertEquals("old", codes.get("code").getCodeName());
            assertEquals("192.0.2.1", ips.get("ip").getIpValue());
            worker.submit(() -> write(() -> {
                        moveType(true);
                        moveType(false);
                    }))
                    .get(8, TimeUnit.SECONDS);
        }
    }

    /** 유형 이동 전에 코드와 개별 사용자 IP를 커밋한다. */
    private void seedBeforeMove() {
        write(() -> {
            addAll();
            ips.edit(ShareIpFilter.DTO.builder().oid("ip").entityType("USER").build());
        });
    }

    /** 현재 유형은 입력하지 않고 이름이나 IP 값만 바꾼다. */
    private void changeValue(boolean code) {
        if (code) {
            codes.edit(ShareCode.DTO.builder().oid("code").codeName("final").build());
        } else {
            ips.edit(ShareIpFilter.DTO.builder().oid("ip").ipValue("192.0.2.44").build());
        }
    }

    /** 이름과 IP 값은 유지하면서 조회 대상 유형만 변경한다. */
    private void moveType(boolean code) {
        if (code) {
            codes.edit(ShareCode.DTO.builder().oid("code").codeType("other").build());
        } else {
            ips.edit(ShareIpFilter.DTO
                    .builder()
                    .oid("ip")
                    .entityType(CmConst.IpGroupType.COMMON)
                    .build());
        }
    }

    /** 요청 범위가 외부 트랜잭션의 커밋 전에 끝나도 발행 시점의 회사 키를 사용해야 한다. */
    private void write(Runnable change) {
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "company"))
                .run(change);
    }

    /** 영향받을 키와 그대로 유지할 다른 유형과 회사의 키를 함께 적재한다. */
    private void warm() {
        for (String key : List.of(CONFIG, CODE, IP, OTHER_CODE, UNRELATED)) {
            cache.put(key, "old");
        }
    }

    /** 세 캐시 모두 실제 커밋 전까지 기존 값을 유지하는지 확인한다. */
    private void assertWarm() {
        for (String key : List.of(CONFIG, CODE, IP, OTHER_CODE, UNRELATED)) {
            assertEquals("old", cache.get(key).orElseThrow(), key);
        }
    }

    /** 운영자 변경분만 DB에 두고 그룹을 바꿔도 같은 키로 조회한다. */
    @Test
    void usesModuleDefaultsUntilOverride() {
        write(() -> {
            String key = "ssx.default.grid.page-size";
            assertEquals("20", model.getConfig().get(key));
            assertEquals(0L, configs.countAll());
            ShareConfig.DTO override = setting(key, "50");
            configs.add(override);
            assertEquals(1L, configs.countAll());
        });
        write(() -> configs.edit(
                ShareConfig.DTO.builder().oid("setting").groupOid("moved").build()));
        write(() -> assertEquals("50", model.getConfig().get("ssx.default.grid.page-size")));
        write(() -> configs.remove(ShareConfig.DTO.builder().oid("setting").build()));
        write(() -> assertEquals("20", model.getConfig().get("ssx.default.grid.page-size")));
    }

    /** 소유자와 그룹 간 키 중복, 기존 설정의 키 바꿔치기를 DB 변경 전에 차단한다. */
    @Test
    void protectsDefinitionAndOwnerAcrossGroups() {
        String key = "ssx.default.grid.page-size";
        write(() -> configs.add(setting(key, "15")));
        for (ShareConfig.DTO invalid : List.of(
                setting(key, "50").toBuilder().groupOid("moved").oid("other").build(),
                setting("ssx.default.client.oid", "other"),
                setting("ssx.share.history.page-size", "51"),
                setting("ssx.unregistered.bad.key", "1"))) {
            assertThrows(IllegalArgumentException.class, () -> write(() -> configs.add(invalid)));
        }
        assertThrows(IllegalArgumentException.class, () -> write(() -> configs.edit(setting("legacy", "1"))));
        assertThrows(IllegalArgumentException.class, () -> write(() -> configs.edit(setting(key, "bad"))));
        assertEquals("15", configs.get("setting").getConfigValue());
        assertEquals(1L, configs.countAll());
        assertEquals(1, published.size());
    }

    /** 잘못된 값은 저장 및 캐시 변경 통지 전에 거절한다. */
    @Test
    void refusesInvalidTypedOverride() {
        assertThrows(
                IllegalArgumentException.class,
                () -> write(() -> configs.add(setting("ssx.default.grid.page-size", "bad"))));
        assertNull(configs.get("setting"));
        assertTrue(published.isEmpty());
    }

    private ShareConfig.DTO setting(String key, String value) {
        return ShareConfig.DTO
                .builder()
                .oid("setting")
                .configId(key)
                .groupOid("grid")
                .configValue(value)
                .configTitle("setting")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
    }

    /** 실제 저장소에서 설정·코드·공통 IP를 생성한다. */
    private void addAll() {
        configs.add(ShareConfig.DTO
                .builder()
                .oid("cfg")
                .configId("key")
                .configValue("secret")
                .configTitle("setting")
                .groupOid("group")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build());
        codes.add(ShareCode.DTO
                .builder()
                .oid("code")
                .codeType("kind")
                .code("sample")
                .codeName("old")
                .sortOrder(1L)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build());
        ips.add(ShareIpFilter.DTO
                .builder()
                .oid("ip")
                .entityType(CmConst.IpGroupType.COMMON)
                .ipTitle("sample")
                .ipValue("192.0.2.1")
                .ipType("IP")
                .accessType("ALLOW")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build());
    }

    /** 부분 수정 요청에 유형이 없어도 저장된 행을 기준으로 캐시를 제거해야 한다. */
    private void editAll() {
        configs.edit(ShareConfig.DTO.builder().oid("cfg").configValue("new").build());
        codes.edit(ShareCode.DTO.builder().oid("code").codeName("new").build());
        ips.edit(ShareIpFilter.DTO.builder().oid("ip").ipTitle("new").build());
    }

    /** GraphQL이 전달하는 식별자만 있는 삭제 요청을 재현한다. */
    private void removeAll() {
        configs.remove(ShareConfig.DTO.builder().oid("cfg").build());
        codes.remove(ShareCode.DTO.builder().oid("code").build());
        ips.remove(ShareIpFilter.DTO.builder().oid("ip").build());
    }

    /** 같은 OID의 명칭 변경과 비활성화를 커밋한 뒤 선택 목록과 이력 조회를 구분한다. */
    @Test
    void renamedDisabledCodeRemainsReadableButCannotBeSelected() {
        write(this::addAll);
        write(() -> {
            assertEquals("old", model.getCodeMap("kind").get("code"));
            tx.executeWithoutResult(status -> codes.requireSelectable("kind", "code"));
            assertThrows(
                    CmException.class,
                    () -> tx.executeWithoutResult(status -> codes.requireSelectable("other", "code")));
            codes.edit(ShareCode.DTO.builder().oid("code").codeName("renamed").build());
            assertEquals("renamed", model.getCodeMap("kind").get("code"));
            codes.edit(ShareCode.DTO
                    .builder()
                    .oid("code")
                    .itemStatus(CmConst.ItemStatus.DISABLED)
                    .build());
            assertTrue(model.getCodeMap("kind").isEmpty());
            assertEquals("renamed", model.listCodeNames(List.of("code")).get("code"));
            assertThrows(
                    CmException.class,
                    () -> tx.executeWithoutResult(status -> codes.requireSelectable("kind", "code")));
        });
    }

    /** 동일 로컬 시계에서 커밋은 즉시 반영되고 롤백은 기존 값과 5분 만료 시각을 변경하지 않는다. */
    @Test
    void fiveMinuteCommitAndRollback() {
        write(() -> {
            addAll();
            assertModelValues("secret", "old", "sample");
            editAll();
            assertModelValues("new", "new", "new");
            nanos.set(299_999_999_999L);
            tx.executeWithoutResult(status -> {
                removeAll();
                status.setRollbackOnly();
            });
            for (String key : List.of(CONFIG, CODE, IP))
                assertTrue(cache.get(key).isPresent(), key);
            assertModelValues("new", "new", "new");
            nanos.incrementAndGet();
            for (String key : List.of(CONFIG, CODE, IP))
                assertTrue(cache.get(key).isEmpty(), key);
            assertModelValues("new", "new", "new");
        });
    }
}
