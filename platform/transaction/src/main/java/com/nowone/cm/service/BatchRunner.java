package com.nowone.cm.service;

import com.nowone.cm.service.BatchTransactions.Outcome;
import java.util.List;
import java.util.function.BiFunction;

/** 실행 앱에서 선택하는 분할 처리기. 범위의 끝 인덱스는 포함하지 않는다. */
public interface BatchRunner {
    /** 재개할 때마다 접근을 다시 확인한다. 업무는 묶음 하나를 독립 커밋한 뒤 결과를 반환한다. */
    Run start(int size, Runnable authorize, BiFunction<Integer, Integer, List<Outcome>> write);

    interface Run {
        /** 지정한 묶음 수까지 처리한다. 예외가 발생하면 이미 확정된 묶음을 제외하고 다시 호출할 수 있다. */
        Progress advance(int limit);
    }

    record Progress(List<Outcome> rows, int processed) {
        public Progress {
            rows = List.copyOf(rows);
        }

        public int saved() {
            return (int) rows.stream().filter(r -> r == Outcome.SAVED).count();
        }

        public int percent() {
            return (int) (100L * processed / rows.size());
        }
    }
}
