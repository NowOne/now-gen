package com.nowone.cms.site;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

/** 공개 HTML 전용이다. 이미 조회 중인 응답은 뒤늦게 도착한 요청에 제공하지 않는다. */
final class SiteReads<T> {
    record Key(
            String company, String origin, String root, String section, String path, int page, int size, String term) {}

    private static final class Batch<T> {
        final CompletableFuture<T> result = new CompletableFuture<>();
        boolean started;
    }

    private final Map<Key, Batch<T>> latest = new HashMap<>();

    /** 앞 조회가 진행 중이면 대기 중인 요청만 다음 조회로 묶는다. 실제 조회는 대표 요청 스레드에서 실행한다. */
    synchronized Callable<T> enqueue(Key key, Callable<T> read) {
        Batch<T> previous = latest.get(key);
        if (previous != null && !previous.started) {
            return () -> {
                try {
                    return previous.result.get();
                } catch (ExecutionException failure) {
                    if (failure.getCause() instanceof Exception cause) throw cause;
                    throw failure;
                }
            };
        }
        Batch<T> batch = new Batch<>();
        batch.started = previous == null;
        latest.put(key, batch);
        return () -> {
            try {
                if (previous != null) {
                    previous.result.handle((value, error) -> null).join();
                    synchronized (this) {
                        batch.started = true;
                    }
                }
                T response = read.call();
                batch.result.complete(response);
                return response;
            } catch (Exception | Error failure) {
                batch.result.completeExceptionally(failure);
                throw failure;
            } finally {
                synchronized (this) {
                    latest.remove(key, batch);
                }
            }
        };
    }
}
