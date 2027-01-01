package com.nowone.cm.data.retention;

import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** 한 회사·업무에 적용할 보존 기간과 명령의 불변 스냅샷. 대상만 판정하며 원본을 변경하지 않는다. */
public record RetentionPolicy(String company, String domain, Duration period, Action action, List<Hold> holds) {
    public enum Action {
        ARCHIVE,
        ANONYMIZE,
        DESTROY
    }

    /** 발효 시각을 포함하고 해제 시각은 제외한다. 해제되지 않은 명령은 종료 시각이 없다. */
    public record Hold(String oid, long effectiveAt, Long releasedAt) {
        public Hold {
            if (oid == null || oid.isBlank() || effectiveAt < 0 || releasedAt != null && releasedAt <= effectiveAt)
                throw new IllegalArgumentException("보존 명령의 대상과 기간을 확인하세요.");
        }

        private boolean active(String target, long at) {
            return oid.equals(target) && effectiveAt <= at && (releasedAt == null || at < releasedAt);
        }
    }

    public record Target(String oid, Action action) {}

    public RetentionPolicy {
        if (company == null
                || company.isBlank()
                || domain == null
                || domain.isBlank()
                || period == null
                || period.isNegative()
                || period.isZero()
                || period.getNano() % 1_000_000 != 0
                || period.compareTo(Duration.ofMillis(Long.MAX_VALUE)) > 0)
            throw new IllegalArgumentException("회사와 업무, 밀리초 단위 보존 기간을 확인하세요.");
        Objects.requireNonNull(action);
        holds = List.copyOf(holds);
    }

    /** 조회 전에 업무와 회사 문맥을 확인한다. 음수 경계는 아직 만료 가능한 자료가 없음을 의미한다. */
    public long cutoff(String expectedDomain, long at) {
        if (CmScopedHelper.ctx() == null
                || !company.equals(CmScopedHelper.ctx().getCompOid())
                || !domain.equals(expectedDomain)) throw new CmException(CmErrorCode.ACCESS_DENIED);
        if (at < 0) throw new IllegalArgumentException("판정 시각을 확인하세요.");
        return at - period.toMillis();
    }

    /** 시각 미상(0 포함) 또는 보존 중인 원본은 익명화와 보관까지 포함해 모든 처리에서 제외한다. */
    public Optional<Target> preview(String expectedDomain, String oid, Long origin, long at) {
        long boundary = cutoff(expectedDomain, at);
        if (oid == null
                || oid.isBlank()
                || origin == null
                || origin <= 0
                || origin > boundary
                || holds.stream().anyMatch(hold -> hold.active(oid, at))) return Optional.empty();
        return Optional.of(new Target(oid, action));
    }
}
