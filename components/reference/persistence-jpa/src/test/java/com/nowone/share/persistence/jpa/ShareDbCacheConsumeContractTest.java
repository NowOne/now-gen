package com.nowone.share.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import com.nowone.cm.util.DateUtil;
import com.nowone.share.persistence.ShareDbCacheRepository;
import com.nowone.share.persistence.jpa.entity.ShareDbCacheEntity;
import com.nowone.share.persistence.jpa.repository.ShareDbCacheJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.LockModeType;
import jakarta.persistence.LockTimeoutException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import org.modelmapper.ModelMapper;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.TransactionTemplate;

/** 실제 share 매핑·어댑터의 단일 소비를 격리 H2로 검증한다. 운영 DB 잠금 검증은 아니다. */
class ShareDbCacheConsumeContractTest extends ShareCacheJpaTestSupport {

    private ShareDbCacheRepository consumer;
    private JpaTransactionManager transactionManager;

    /** 소비자마다 독립된 트랜잭션을 사용하는 실제 JPA 어댑터를 구성한다. */
    @BeforeEach
    void setUpConsumer() {
        transactionManager = new JpaTransactionManager(entityManagerFactory);
        // 스레드마다 독립 EntityManager를 바인딩하여 실제 Spring 전파·커밋 경계를 적용한다.
        EntityManager sharedEntityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        ShareDbCacheJPARepository shareDbCacheJPARepository =
                new JpaRepositoryFactory(sharedEntityManager).getRepository(ShareDbCacheJPARepository.class);
        ShareDbCacheJPAdapterRepository target = new ShareDbCacheJPAdapterRepository(
                shareDbCacheJPARepository, sharedEntityManager, new ModelMapper(), () -> "unused", H2_UPSERT_TEMPLATE);
        ProxyFactory proxyFactory = new ProxyFactory(target);
        proxyFactory.addAdvice(
                new TransactionInterceptor(transactionManager, new AnnotationTransactionAttributeSource()));
        consumer = (ShareDbCacheRepository) proxyFactory.getProxy();
    }

    /** JSON/한글 바이트를 그대로 반환하고, 별도 조회에서 실제 삭제 및 재소비 불가를 확인한다. */
    @Test
    void returnsExactValueDeletesRowAndThenReturnsNull() {
        byte[] value = bytes("{\"state\":\"한글+%:값\"}");
        saveValue(dbCacheAdapter, cacheId(1), "group:state", value, 60_000L, "group");

        assertArrayEquals(value, consumer.removeAndGetValueByKey("group:state"));
        assertNull(dbCacheAdapter.getIdByKey("group:state"));
        assertNull(consumer.removeAndGetValueByKey("group:state"));
        assertNull(consumer.removeAndGetValueByKey(null));
    }

    /** TTL 0은 expiresAt=null인 영구 저장, 과거 밀리초 시각은 만료다. */
    @Test
    void consumesUnboundedValueAndDeletesExpiredValueWithoutReturningIt() {
        saveValue(dbCacheAdapter, cacheId(1), "group:forever", bytes("ordinary"), 0L, "group");
        saveValue(dbCacheAdapter, cacheId(2), "group:expired", bytes("secret"), 0L, "group");
        entityManager.getTransaction().begin();
        dbCacheRepository.findById(cacheId(2)).orElseThrow().setExpiresAt(System.currentTimeMillis() - 1_000L);
        entityManager.getTransaction().commit();
        clearContext();

        assertArrayEquals(bytes("ordinary"), consumer.removeAndGetValueByKey("group:forever"));
        assertNull(consumer.removeAndGetValueByKey("group:expired"));
        assertNull(dbCacheAdapter.getIdByKey("group:expired"));
        assertNull(consumer.removeAndGetValueByKey("missing"));
    }

    /** 해시 충돌을 강제로 만들어도 원본 키 조건 때문에 다른 값을 삭제하거나 반환하지 않는다. */
    @Test
    void exactKeyProtectsAnotherRowWithSameHash() {
        saveValue(dbCacheAdapter, cacheId(1), "group:target", bytes("target"), 0L, "group");
        saveValue(dbCacheAdapter, cacheId(2), "group:other", bytes("other"), 0L, "group");
        entityManager.getTransaction().begin();
        Long targetHash = dbCacheRepository.findById(cacheId(1)).orElseThrow().getKeyHash();
        dbCacheRepository.findById(cacheId(2)).orElseThrow().setKeyHash(targetHash);
        entityManager.getTransaction().commit();
        clearContext();

        assertArrayEquals(bytes("target"), consumer.removeAndGetValueByKey("group:target"));
        clearContext();
        assertEquals(1L, dbCacheRepository.count());
        assertArrayEquals(
                bytes("other"),
                dbCacheRepository.findById(cacheId(2)).orElseThrow().getCacheValue());
    }

    /** 동시에 출발하는 두 독립 트랜잭션 중 하나만 값을 받고, 다른 쪽은 삭제 커밋 뒤 null이다. */
    @Test
    void concurrentIndependentTransactionsReturnValueOnlyOnce() throws Exception {
        saveValue(dbCacheAdapter, cacheId(1), "group:state", bytes("single-use"), 0L, "group");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<byte[]> first = executor.submit(() -> consumeAfterStart(ready, start));
            Future<byte[]> second = executor.submit(() -> consumeAfterStart(ready, start));
            try {
                assertTrue(ready.await(5, TimeUnit.SECONDS));
            } finally {
                start.countDown();
            }
            byte[] firstResult = first.get(10, TimeUnit.SECONDS);
            byte[] secondResult = second.get(10, TimeUnit.SECONDS);
            assertEquals(1, (firstResult == null ? 0 : 1) + (secondResult == null ? 0 : 1));
            assertArrayEquals(bytes("single-use"), firstResult == null ? secondResult : firstResult);
        }
        assertNull(dbCacheAdapter.getIdByKey("group:state"));
    }

    /** REQUIRED는 외부 트랜잭션에 참여하므로 같은 트랜잭션의 재소비는 null이고 롤백 후 값은 복원된다. */
    @Test
    void outerRollbackRestoresConsumedValue() {
        saveValue(dbCacheAdapter, cacheId(1), "group:state", bytes("single-use"), 0L, "group");
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            assertArrayEquals(bytes("single-use"), consumer.removeAndGetValueByKey("group:state"));
            assertNull(consumer.removeAndGetValueByKey("group:state"));
            status.setRollbackOnly();
        });

        assertArrayEquals(bytes("single-use"), consumer.removeAndGetValueByKey("group:state"));
        assertNull(consumer.removeAndGetValueByKey("group:state"));
    }

    /** 실제 행 잠금을 기다릴 때 만료 정각에 도달하면 값을 반환하지 않고 행만 삭제한다. */
    @ParameterizedTest
    @ValueSource(longs = {-1, 0, 1})
    void checksExpiryAfterAcquiringRowLock(long offsetMillis) throws Exception {
        String key = "group:waiting";
        saveValue(dbCacheAdapter, cacheId(1), key, bytes("single-use"), 60_000L, "group");
        long expiresAt = dbCacheRepository.findById(cacheId(1)).orElseThrow().getExpiresAt();
        clearContext();
        // H2의 잠금 제한을 아래 대기 감시 시간보다 길게 두어 느린 실행 환경에서도 순서를 고정한다.
        dataSource.setUrl(dataSource.getUrl() + ";LOCK_TIMEOUT=10000");
        AtomicLong now = new AtomicLong(expiresAt - 1);
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            EntityTransaction holder = entityManager.getTransaction();
            Future<byte[]> waiting;
            holder.begin();
            try {
                entityManager.find(ShareDbCacheEntity.class, cacheId(1), LockModeType.PESSIMISTIC_WRITE);
                waiting = executor.submit(() -> {
                    // Mockito의 정적 모의는 소비자 스레드에서만 적용한다.
                    try (MockedStatic<DateUtil> clock = mockStatic(DateUtil.class)) {
                        clock.when(DateUtil::currentTime).thenAnswer(invocation -> now.get());
                        return consumer.removeAndGetValueByKey(key);
                    }
                });
                awaitBlockedConsumer(waiting);
                now.set(expiresAt + offsetMillis);
                holder.commit();
            } finally {
                if (holder.isActive()) {
                    holder.rollback();
                }
                clearContext();
            }

            byte[] result = waiting.get(5, TimeUnit.SECONDS);
            if (offsetMillis < 0) {
                assertArrayEquals(bytes("single-use"), result);
            } else {
                assertNull(result);
            }
        }
        assertNull(dbCacheAdapter.getIdByKey(key));
        assertNull(consumer.removeAndGetValueByKey(key));
    }

    /** 호출 시작 신호와 실제 잠금 대기를 구분하기 위해 보유 세션에 막힌 소비자를 H2에서 확인한다. */
    private void awaitBlockedConsumer(Future<byte[]> waiting) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            if (waiting.isDone()) {
                waiting.get();
                throw new AssertionError("잠금 해제 전에 소비가 끝났습니다.");
            }
            Number blocked = (Number) entityManager
                    .createNativeQuery(
                            "SELECT COUNT(*) FROM INFORMATION_SCHEMA.SESSIONS WHERE BLOCKER_ID = SESSION_ID()")
                    .getSingleResult();
            if (blocked.intValue() == 1) {
                return;
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(5));
        }
        throw new AssertionError("소비자의 행 잠금 대기를 확인하지 못했습니다.");
    }

    /** 잠금 대기 초과는 캐시 미스로 처리하지 않고 해제 후 재시도하면 원래 값을 한 번만 반환한다. */
    @Test
    void lockTimeoutPreservesValueForRetry() {
        String key = "group:timeout";
        saveValue(dbCacheAdapter, cacheId(1), key, bytes("retry"), 0L, "group");
        // 보유자는 직접 연 EntityManager, 소비자는 Spring이 새로 연결하는 별도 H2 세션이다.
        dataSource.setUrl(dataSource.getUrl() + ";LOCK_TIMEOUT=200");
        EntityTransaction holder = entityManager.getTransaction();
        holder.begin();
        try {
            entityManager.find(ShareDbCacheEntity.class, cacheId(1), LockModeType.PESSIMISTIC_WRITE);
            assertThrows(LockTimeoutException.class, () -> consumer.removeAndGetValueByKey(key));
        } finally {
            if (holder.isActive()) {
                holder.rollback();
            }
            clearContext();
        }

        assertArrayEquals(bytes("retry"), consumer.removeAndGetValueByKey(key));
        assertNull(consumer.removeAndGetValueByKey(key));
    }

    private byte[] consumeAfterStart(CountDownLatch ready, CountDownLatch start) throws InterruptedException {
        ready.countDown();
        assertTrue(start.await(5, TimeUnit.SECONDS));
        return consumer.removeAndGetValueByKey("group:state");
    }
}
