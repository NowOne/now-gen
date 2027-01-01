package com.nowone.approval.inter;

import java.util.*;

/** 업무가 서버에서 구성한다. 신청 시점의 불변 규칙과 후보 해석 기준을 보관한다. */
public record ApprovalPlan(
        String version,
        Requirement upper,
        Set<Requirement> allowed,
        Requirement selected,
        List<Step> steps,
        Mode mode,
        long scheduledAt,
        Evidence evidence,
        String independentField,
        boolean editLocked) {
    public enum Requirement {
        NONE,
        REQUIRED,
        CONDITIONAL,
        MANDATORY,
        CUSTOM
    }

    public enum Kind {
        USER,
        ROLE,
        GROUP,
        MANAGER
    }

    public enum Quorum {
        ONE,
        ALL,
        COUNT,
        GROUP,
        PERCENT,
        CUSTOM
    }

    public enum Rejection {
        ONE,
        IMPOSSIBLE,
        COUNT,
        VETO,
        CUSTOM
    }

    public enum Mode {
        IMMEDIATE,
        ASYNC,
        SCHEDULED,
        MANUAL,
        EXTERNAL,
        CUSTOM
    }

    public enum Evidence {
        REFERENCE,
        SUMMARY,
        SNAPSHOT,
        DIFF
    }

    public enum Deadline {
        EXPIRE,
        NOTIFY,
        ESCALATE,
        REASSIGN
    }

    public record Candidate(Kind kind, String key) {
        public Candidate {
            Objects.requireNonNull(kind);
            if (key == null || key.isBlank() || key.length() > 80) throw new IllegalArgumentException("결재 후보를 확인하세요.");
        }

        public static Candidate user(String oid) {
            return new Candidate(Kind.USER, oid);
        }
    }

    public record Step(
            List<Candidate> candidates,
            Quorum quorum,
            int threshold,
            Rejection rejection,
            int rejectCount,
            Set<String> veto,
            long timeoutMillis,
            Deadline deadline,
            Candidate replacement) {
        public Step {
            candidates = List.copyOf(candidates);
            veto = Set.copyOf(veto);
            Objects.requireNonNull(quorum);
            Objects.requireNonNull(rejection);
            if (candidates.isEmpty()
                    || timeoutMillis < 0
                    || timeoutMillis > 0 && deadline == null
                    || deadline == Deadline.REASSIGN && replacement == null
                    || quorum == Quorum.COUNT && threshold < 1
                    || quorum == Quorum.PERCENT && (threshold < 1 || threshold > 100)
                    || rejection == Rejection.COUNT && rejectCount < 1
                    || rejection == Rejection.VETO && veto.isEmpty())
                throw new IllegalArgumentException("결재선 조건을 확인하세요.");
        }

        public static Step one(String user) {
            return new Step(List.of(Candidate.user(user)), Quorum.ONE, 1, Rejection.ONE, 1, Set.of(), 0, null, null);
        }
    }

    public ApprovalPlan {
        if (version == null
                || version.isBlank()
                || version.length() > 80
                || independentField == null
                || !independentField.matches("[a-zA-Z0-9_.-]{0,64}"))
            throw new IllegalArgumentException("결재 규칙 버전과 변경 단위를 확인하세요.");
        Objects.requireNonNull(upper);
        Objects.requireNonNull(selected);
        Objects.requireNonNull(mode);
        Objects.requireNonNull(evidence);
        allowed = Set.copyOf(allowed);
        steps = List.copyOf(steps);
        if (mode == Mode.SCHEDULED && scheduledAt <= 0) throw new IllegalArgumentException("예약 시각이 필요합니다.");
    }

    public static ApprovalPlan single(String user) {
        return new ApprovalPlan(
                "1",
                Requirement.REQUIRED,
                Set.of(),
                Requirement.REQUIRED,
                List.of(Step.one(user)),
                Mode.IMMEDIATE,
                0,
                Evidence.REFERENCE,
                "",
                true);
    }

    public boolean permitted() {
        return upper == selected || upper != Requirement.MANDATORY && allowed.contains(selected);
    }
}
