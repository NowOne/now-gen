package com.nowone.cm.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** 업무 서비스의 REQUIRED 호출을 선택한 단위로 묶는다. 결과 순서는 입력 순서다. */
public final class BatchTransactions<T> {
    public enum Outcome {
        VALID,
        INVALID,
        SAVED,
        ROLLED_BACK,
        NOT_APPLIED
    }

    private final BiFunction<Integer, T, ?> key;
    private final boolean staged;

    private BatchTransactions(BiFunction<Integer, T, ?> key, boolean staged) {
        this.key = Objects.requireNonNull(key);
        this.staged = staged;
    }

    public static <T> BatchTransactions<T> all() {
        return chunk(Integer.MAX_VALUE);
    }

    public static <T> BatchTransactions<T> chunk(int size) {
        if (size < 1) throw new IllegalArgumentException("묶음 크기는 양수여야 합니다.");
        return new BatchTransactions<>((row, value) -> (row - 1) / size, false);
    }

    public static <T> BatchTransactions<T> item() {
        return chunk(1);
    }

    /** 같은 업무 키를 가진 행은 떨어져 있어도 같은 트랜잭션에 포함한다. */
    public static <T> BatchTransactions<T> group(Function<T, ?> group) {
        Objects.requireNonNull(group);
        return custom((row, value) -> group.apply(value));
    }

    /** 검증한 입력을 메모리에 임시 적재하고 전부 유효할 때만 한 번에 반영한다. */
    public static <T> BatchTransactions<T> staged() {
        return new BatchTransactions<>((row, value) -> 0, true);
    }

    /** 개발자가 1부터 시작하는 행 번호와 값으로 트랜잭션 키를 결정한다. */
    public static <T> BatchTransactions<T> custom(BiFunction<Integer, T, ?> key) {
        return new BatchTransactions<>(key, false);
    }

    /** 저장 함수 없이 조회·검증만 실행한다. 검증 함수는 외부 발송 등 부수효과가 없어야 한다. */
    public static <T> List<Outcome> validate(PlatformTransactionManager manager, List<T> rows, Predicate<T> valid) {
        TransactionTemplate read = transaction(manager);
        read.setReadOnly(true);
        return read.execute(status -> validateInTransaction(rows, valid));
    }

    /** 외부에서 열린 업무 트랜잭션 안에서 검증과 묶음 저장이 같은 경계를 사용하도록 한다. */
    public static <T> List<Outcome> validateInTransaction(List<T> rows, Predicate<T> valid) {
        return List.copyOf(rows).stream()
                .map(value -> valid.test(value) ? Outcome.VALID : Outcome.INVALID)
                .toList();
    }

    static TransactionTemplate transaction(PlatformTransactionManager manager) {
        TransactionTemplate tx = new TransactionTemplate(manager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return tx;
    }

    /** 입력 오류는 해당 단위만 취소한다. 예상하지 못한 저장·커밋 오류는 원인을 유지해 호출자에게 전파한다. */
    public List<Outcome> apply(
            PlatformTransactionManager manager, List<T> input, Predicate<T> valid, Consumer<T> save) {
        List<T> rows = List.copyOf(input);
        if (staged) {
            List<Outcome> checked = validate(manager, rows, valid);
            if (checked.contains(Outcome.INVALID))
                return checked.stream()
                        .map(result -> result == Outcome.VALID ? Outcome.NOT_APPLIED : result)
                        .toList();
        }
        Map<Object, List<Integer>> units = new LinkedHashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            Object unit = Objects.requireNonNull(key.apply(i + 1, rows.get(i)));
            units.computeIfAbsent(unit, ignored -> new ArrayList<>()).add(i);
        }
        TransactionTemplate tx = transaction(manager);
        List<Outcome> results = new ArrayList<>(Collections.nCopies(rows.size(), Outcome.NOT_APPLIED));
        for (List<Integer> unit : units.values()) {
            tx.executeWithoutResult(status -> {
                for (int i : unit) {
                    T row = rows.get(i);
                    if (!staged && !valid.test(row)) {
                        status.setRollbackOnly();
                        results.set(i, Outcome.INVALID);
                        unit.forEach(index -> {
                            if (results.get(index) == Outcome.SAVED) results.set(index, Outcome.ROLLED_BACK);
                        });
                        break;
                    }
                    save.accept(row);
                    results.set(i, Outcome.SAVED);
                }
            });
        }
        return List.copyOf(results);
    }
}
