package com.nowone.cm.scheduler;

import com.nowone.cm.service.JobScheduler.Concurrency;
import com.nowone.cm.service.JobScheduler.Overlap;
import com.nowone.cm.service.JobScheduler.Scope;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** 같은 JVM의 내장 실행자들이 공유한다. 선점 단위마다 실행 중인 맨 앞 한 건과 대기 순서를 관리한다. */
final class JobClaims {
    private JobClaims() {}

    private record Key(Scope scope, String company, String name, Integer value) {
        static Key of(Concurrency rule, Target target) {
            Scope scope = rule.scope();
            return switch (scope) {
                case GLOBAL -> new Key(scope, null, null, null);
                case COMPANY -> new Key(scope, target.company(), null, null);
                case JOB -> new Key(scope, null, target.name(), null);
                case COMPANY_JOB -> new Key(scope, target.company(), target.name(), null);
                case BUSINESS_KEY ->
                    new Key(
                            scope,
                            target.company(),
                            rule.keyArgument(),
                            target.args().get(rule.keyArgument()));
            };
        }
    }

    // 전역으로 직렬화하더라도 다른 회사·작업·인수의 실행까지 합치지 않는다.
    private record Target(String company, String name, Map<String, Integer> args) {}

    private record Ticket(Target target, CountDownLatch ready) {}

    private static final Map<Key, ArrayDeque<Ticket>> queues = new HashMap<>();

    static void run(String company, String name, Map<String, Integer> args, Concurrency rule, Runnable work) {
        if (rule.overlap() == Overlap.PARALLEL) {
            work.run();
            return;
        }
        Target target = new Target(company, name, args);
        Key key = Key.of(rule, target);
        Ticket ticket = enter(key, target, rule);
        if (ticket == null) return;
        try {
            if (ticket.ready().await(rule.waitMillis(), TimeUnit.MILLISECONDS)) work.run();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } finally {
            leave(key, ticket);
        }
    }

    private static synchronized Ticket enter(Key key, Target target, Concurrency rule) {
        ArrayDeque<Ticket> queue = queues.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        if (!queue.isEmpty()) {
            if (rule.overlap() == Overlap.SKIP || queue.size() - 1 >= rule.queueLimit()) return null;
            if (rule.overlap() == Overlap.MERGE) {
                for (Ticket pending : queue) {
                    if (pending != queue.getFirst() && pending.target().equals(target)) return null;
                }
            }
        }
        Ticket ticket = new Ticket(target, new CountDownLatch(queue.isEmpty() ? 0 : 1));
        queue.addLast(ticket);
        return ticket;
    }

    private static synchronized void leave(Key key, Ticket ticket) {
        ArrayDeque<Ticket> queue = queues.get(key);
        boolean running = queue.getFirst() == ticket;
        queue.remove(ticket);
        if (queue.isEmpty()) queues.remove(key);
        else if (running) queue.getFirst().ready().countDown();
    }
}
