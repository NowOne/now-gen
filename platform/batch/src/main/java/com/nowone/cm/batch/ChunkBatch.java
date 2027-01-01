package com.nowone.cm.batch;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.BatchRunner;
import com.nowone.cm.service.BatchTransactions.Outcome;
import com.nowone.cm.service.JobRetry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiFunction;

/** 실행 객체가 커밋된 각 묶음의 결과를 보유한다. 재시작 시 복구가 필요한 호출자는 별도 영속 처리가 필요하다. */
public record ChunkBatch(int chunkSize, int workers, JobRetry retry) implements BatchRunner {
    public ChunkBatch {
        if (chunkSize < 1 || workers < 1 || workers > 32) throw new IllegalArgumentException("묶음 크기와 동시 처리 수를 확인하세요.");
        Objects.requireNonNull(retry);
    }

    @Override
    public Run start(int size, Runnable authorize, BiFunction<Integer, Integer, List<Outcome>> write) {
        if (size < 1) throw new IllegalArgumentException("입력이 없습니다.");
        return new Run() {
            private final List<List<Outcome>> chunks =
                    new ArrayList<>(Collections.nCopies(1 + (size - 1) / chunkSize, null));

            @Override
            public synchronized Progress advance(int limit) {
                authorize.run();
                if (limit < 1) throw new IllegalArgumentException("처리할 묶음 수는 양수여야 합니다.");
                List<Integer> pending = new ArrayList<>();
                for (int i = 0; i < chunks.size() && pending.size() < limit; i++)
                    if (chunks.get(i) == null) pending.add(i);
                if (workers == 1 || pending.size() < 2) pending.forEach(this::process);
                else {
                    CmRequestContext context = CmScopedHelper.ctx();
                    try (ExecutorService pool = Executors.newFixedThreadPool(workers)) {
                        List<CompletableFuture<Void>> futures = pending.stream()
                                .map(i -> CompletableFuture.runAsync(
                                        () -> {
                                            if (context == null) process(i);
                                            else
                                                ScopedValue.where(CmScopedHelper.CTX, context)
                                                        .run(() -> process(i));
                                        },
                                        pool))
                                .toList();
                        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
                                .join();
                    } catch (CompletionException e) {
                        if (e.getCause() instanceof RuntimeException failure) throw failure;
                        throw e;
                    }
                }
                List<Outcome> rows = new ArrayList<>(size);
                int processed = 0;
                for (List<Outcome> chunk : chunks) {
                    if (chunk == null)
                        rows.addAll(Collections.nCopies(Math.min(chunkSize, size - rows.size()), Outcome.NOT_APPLIED));
                    else {
                        rows.addAll(chunk);
                        processed += chunk.size();
                    }
                }
                return new Progress(rows, processed);
            }

            private void process(int index) {
                int from = index * chunkSize;
                int to = from + Math.min(chunkSize, size - from);
                for (int attempt = 0; ; attempt++) {
                    List<Outcome> result;
                    try {
                        result = write.apply(from, to);
                    } catch (RuntimeException e) {
                        long delay = retry.nextDelay(attempt);
                        if (delay == 0) throw e;
                        try {
                            Thread.sleep(delay);
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                            e.addSuppressed(interrupted);
                            throw e;
                        }
                        continue;
                    }
                    if (result.size() != to - from) throw new IllegalStateException("묶음 결과 수가 다릅니다.");
                    synchronized (chunks) {
                        chunks.set(index, List.copyOf(result));
                    }
                    return;
                }
            }
        };
    }
}
