package com.nowone.share.persistence.jpa;

import jakarta.persistence.TransactionRequiredException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.springframework.dao.CannotAcquireLockException;

/** 같은 JVM에서 버전 채번과 그룹 루트·공통 코드 순번 변경을 각각 트랜잭션 종료까지 직렬화한다. 첫 행이 없어도 잠글 수 있다. */
final class ShareTransactionLock {

    // 서로 다른 작업은 식별자 값이 같아도 독립적으로 진행한다.
    private sealed interface Scope {}

    private record HistoryChain(String tenant, String type, String oid) implements Scope {}

    private record ServerKeyChain(String tenant, String keyType) implements Scope {}

    private record CodeOrder(String schema, String codeType) implements Scope {}

    private record GroupRootOrder(String schema) implements Scope {}

    private static final ConcurrentHashMap<Scope, ShareTransactionLock> ACTIVE = new ConcurrentHashMap<>();
    private static final long TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(10);

    private final Transaction transaction;
    private final Thread owner = Thread.currentThread();
    private final CountDownLatch completed = new CountDownLatch(1);

    private ShareTransactionLock(Transaction transaction) {
        this.transaction = transaction;
    }

    static void acquireHistory(Session session, String type, String oid) {
        acquire(session, new HistoryChain(session.getTenantIdentifier(), type, oid));
    }

    static void acquireServerKey(Session session, String keyType) {
        acquire(session, new ServerKeyChain(session.getTenantIdentifier(), keyType));
    }

    /** 같은 스키마에서 같은 코드 유형에 등록하는 트랜잭션만 순서를 기다린다. */
    static void acquireCodeOrder(Session session, String codeType) {
        acquire(session, new CodeOrder(session.getTenantIdentifier(), codeType));
    }

    static void acquireGroupRootOrder(Session session) {
        // Hibernate 식별자는 현재 스키마다. 모든 그룹 유형이 같은 루트 순번을 공유한다.
        acquire(session, new GroupRootOrder(session.getTenantIdentifier()));
    }

    private static void acquire(Session session, Scope scope) {
        Transaction transaction = session.getTransaction();
        if (!transaction.isActive()) {
            throw new TransactionRequiredException("잠금 획득에는 활성 트랜잭션이 필요합니다.");
        }

        ShareTransactionLock lock = new ShareTransactionLock(transaction);
        long deadline = System.nanoTime() + TIMEOUT_NANOS;
        ShareTransactionLock current;
        while ((current = ACTIVE.putIfAbsent(scope, lock)) != null) {
            if (current.transaction == transaction) {
                // 같은 트랜잭션의 앞선 변경을 다음 순번 또는 버전 조회에 반영한다.
                session.flush();
                return;
            }
            current.awaitCompletion(deadline);
        }

        try {
            // persist 또는 flush 직후에는 다른 트랜잭션에 변경 내용이 보이지 않을 수 있다.
            transaction.runAfterCompletion(status -> lock.release(scope));
        } catch (RuntimeException | Error failure) {
            lock.release(scope);
            throw failure;
        }
    }

    private void awaitCompletion(long deadline) {
        // 외부 트랜잭션이 중단된 상태에서 같은 스레드의 REQUIRES_NEW가 기다리면 진행할 수 없다.
        if (owner == Thread.currentThread()) {
            throw new CannotAcquireLockException("외부 트랜잭션이 같은 대상의 잠금을 보유하고 있습니다.");
        }
        try {
            if (!completed.await(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)) {
                throw new CannotAcquireLockException("잠금 대기 시간이 초과되었습니다.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CannotAcquireLockException("잠금 대기가 중단되었습니다.", e);
        }
    }

    private void release(Scope scope) {
        ACTIVE.remove(scope, this);
        completed.countDown();
    }
}
