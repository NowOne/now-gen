package com.nowone.cm.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 모델이 식별한 대상과 쓰기 방식을 대조한 뒤 전체 입력을 한 단위로 반영한다. */
public final class BulkWrite {
    private BulkWrite() {}

    public enum Mode {
        INSERT,
        UPDATE,
        UPSERT,
        INSERT_IGNORE,
        VALIDATE_ONLY
    }

    public enum Result {
        INSERTED,
        UPDATED,
        IGNORED,
        VALID,
        INVALID,
        NOT_APPLIED
    }

    /** OID로 찾든 복합 키로 찾든 같은 대상의 key는 같아야 한다. */
    public record Target<K, T>(K key, boolean existing, T value) {
        public Target {
            Objects.requireNonNull(key);
            Objects.requireNonNull(value);
        }
    }

    /** resolve는 식별 불가·검증 실패 시 null을 반환한다. 입력 중복은 첫 행까지 모두 거절한다. */
    public static <K, T> List<Result> apply(
            PlatformTransactionManager manager,
            List<T> rows,
            Mode mode,
            Function<T, Target<K, T>> resolve,
            Consumer<T> insert,
            Consumer<T> update) {
        Objects.requireNonNull(mode);
        TransactionTemplate tx = BatchTransactions.transaction(manager);
        tx.setReadOnly(mode == Mode.VALIDATE_ONLY);
        return tx.execute(status -> {
            List<Target<K, T>> targets = List.copyOf(rows).stream().map(resolve).toList();
            Set<K> seen = new HashSet<>();
            Set<K> duplicates = new HashSet<>();
            for (Target<K, T> t : targets) if (t != null && !seen.add(t.key())) duplicates.add(t.key());
            List<Result> results = new ArrayList<>();
            for (Target<K, T> t : targets) {
                if (t == null
                        || duplicates.contains(t.key())
                        || mode == Mode.INSERT && t.existing()
                        || mode == Mode.UPDATE && !t.existing()) results.add(Result.INVALID);
                else if (mode == Mode.VALIDATE_ONLY) results.add(Result.VALID);
                else if (mode == Mode.INSERT_IGNORE && t.existing()) results.add(Result.IGNORED);
                else results.add(t.existing() ? Result.UPDATED : Result.INSERTED);
            }
            if (results.contains(Result.INVALID))
                return results.stream()
                        .map(r -> r == Result.INVALID ? r : Result.NOT_APPLIED)
                        .toList();
            for (int i = 0; i < targets.size(); i++) {
                if (results.get(i) == Result.INSERTED)
                    insert.accept(targets.get(i).value());
                if (results.get(i) == Result.UPDATED)
                    update.accept(targets.get(i).value());
            }
            return List.copyOf(results);
        });
    }
}
