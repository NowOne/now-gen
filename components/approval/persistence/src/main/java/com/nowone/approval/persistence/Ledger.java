package com.nowone.approval.persistence;

import com.nowone.approval.inter.ApprovalPlan;
import com.nowone.approval.inter.ApprovalPlan.*;
import com.nowone.approval.inter.ApprovalService.*;
import java.util.*;

/** 한 요청을 잠근 트랜잭션 안에서만 쓰는 원장. 신규 결정·절차·시도는 끝에 추가한다. */
public final class Ledger {
    public final String oid, action, requester, key, evidence;
    public final Subject subject;
    public final ApprovalPlan plan;
    public final long created;
    public Status status = Status.PENDING;
    public long version;
    public Long nextWork;
    public final List<Stage> stages = new ArrayList<>();
    public final List<Vote> votes = new ArrayList<>();
    public final List<Audit> history = new ArrayList<>();
    public final List<Run> attempts = new ArrayList<>();

    public Ledger(
            String oid,
            String action,
            String requester,
            String key,
            Subject subject,
            ApprovalPlan plan,
            String evidence,
            long created) {
        this.oid = oid;
        this.action = action;
        this.requester = requester;
        this.key = key;
        this.subject = subject;
        this.plan = plan;
        this.evidence = evidence;
        this.created = created;
    }

    public record Assignment(String oid, String user, Set<Candidate> sources, long assigned, boolean removed) {}

    public static final class Stage {
        public final String oid;
        public final int number;
        public String state;
        public Long due;
        public final Map<String, Assignment> members = new LinkedHashMap<>();

        public Stage(String oid, int number, String state, Long due) {
            this.oid = oid;
            this.number = number;
            this.state = state;
            this.due = due;
        }
    }

    public record Vote(String oid, int step, String assignment, String actor, Decision decision, long time) {}

    public record Audit(String oid, Event event, String reference) {}

    public static final class Run {
        public final String oid;
        public final int number;
        public Execution status = Execution.PENDING;
        public Long started, finished;
        public String result, error;

        public Run(String oid, int number) {
            this.oid = oid;
            this.number = number;
        }
    }

    public Reference reference() {
        return new Reference(oid, requester, subject);
    }

    public Receipt receipt() {
        return new Receipt(oid, status, version);
    }

    public Run latest() {
        return attempts.isEmpty() ? null : attempts.getLast();
    }

    public Execution execution() {
        return latest() == null ? Execution.NONE : latest().status;
    }

    public Stage active() {
        return stages.stream()
                .filter(s -> "PENDING".equals(s.state))
                .findFirst()
                .orElse(null);
    }

    public boolean open() {
        return status == Status.PENDING
                || status == Status.APPROVED
                        && switch (execution()) {
                            case PENDING, RUNNING, FAILED, BLOCKED -> true;
                            default -> false;
                        };
    }

    public boolean pendingSignal() {
        return history.stream()
                .anyMatch(h -> h.event().type().startsWith("DUE_")
                        && history.stream()
                                .noneMatch(sent -> h.oid().equals(sent.reference())
                                        && Set.of("NOTIFIED", "NOTICE_SKIPPED")
                                                .contains(sent.event().type())));
    }
}
