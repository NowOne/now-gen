package com.nowone.approval.service.impl;

import com.nowone.approval.inter.ApprovalPlan.*;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.approval.persistence.Ledger;
import com.nowone.approval.persistence.Ledger.*;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.*;

/** 단계는 순서대로 열고 같은 단계에서는 사용자별로 한 표만 계산한다. */
final class ApprovalLine {
    private ApprovalLine() {}

    static CmException denied() {
        return new CmException(CmErrorCode.ACCESS_DENIED);
    }

    static boolean empty(String s) {
        return s == null || s.isBlank();
    }

    static void assign(Ledger l, Action<?> action, String company, IdGenerator ids, long now) {
        for (Step spec : l.plan.steps()) {
            Stage stage = new Stage(ids.id(), l.stages.size() + 1, "WAITING", null);
            Map<String, Set<Candidate>> people = new LinkedHashMap<>();
            for (Candidate source : spec.candidates()) {
                for (String user : action.resolve(company, l.reference(), source)) {
                    if (empty(user) || user.equals(l.requester) || !action.canReview(company, user)) continue;
                    people.computeIfAbsent(user, key -> new LinkedHashSet<>()).add(source);
                }
            }
            if (people.isEmpty()
                    || !people.keySet().containsAll(spec.veto())
                    || spec.quorum() == Quorum.COUNT && spec.threshold() > people.size()
                    || spec.rejection() == Rejection.COUNT && spec.rejectCount() > people.size()) throw denied();
            people.forEach((user, sources) ->
                    stage.members.put(user, new Assignment(ids.id(), user, Set.copyOf(sources), now, false)));
            if (spec.quorum() == Quorum.GROUP && !covers(stage, spec, people.keySet())) throw denied();
            l.stages.add(stage);
        }
        if (l.stages.isEmpty()) throw denied();
        open(l, 0, now);
    }

    static void open(Ledger l, int index, long now) {
        Stage stage = l.stages.get(index);
        stage.state = "PENDING";
        long timeout = l.plan.steps().get(index).timeoutMillis();
        if (timeout > 0) stage.due = Math.addExact(now, timeout);
    }

    static boolean eligible(Action<?> action, String company, Ledger l, Stage stage, String user) {
        Assignment assigned = stage.members.get(user);
        return assigned != null
                && !assigned.removed()
                && !user.equals(l.requester)
                && action.canReview(company, user)
                && assigned.sources().stream()
                        .allMatch(c -> action.resolve(company, l.reference(), c).contains(user));
    }

    static boolean voted(Ledger l, Stage stage, String user) {
        return l.votes.stream()
                .anyMatch(v -> v.step() == stage.number && v.actor().equals(user));
    }

    static boolean votersValid(Action<?> action, String company, Ledger l) {
        return l.votes.stream().allMatch(v -> eligible(action, company, l, l.stages.get(v.step() - 1), v.actor()));
    }

    private static boolean covers(Stage stage, Step step, Set<String> yes) {
        Set<Candidate> groups = new HashSet<>();
        for (String user : yes) groups.addAll(stage.members.get(user).sources());
        return groups.containsAll(step.candidates());
    }

    static Status result(Ledger l, Stage stage, Action<?> action) {
        Step spec = l.plan.steps().get(stage.number - 1);
        Set<String> users = new HashSet<>(), yes = new HashSet<>(), no = new HashSet<>();
        stage.members.values().stream().filter(m -> !m.removed()).forEach(m -> users.add(m.user()));
        for (Vote v : l.votes)
            if (v.step() == stage.number) (v.decision().status() == Status.APPROVED ? yes : no).add(v.actor());
        Ballot ballot = new Ballot(Set.copyOf(users), Set.copyOf(yes), Set.copyOf(no));
        boolean reject = switch (spec.rejection()) {
            case ONE -> !no.isEmpty();
            case IMPOSSIBLE -> false;
            case COUNT -> no.size() >= spec.rejectCount();
            case VETO -> !Collections.disjoint(no, spec.veto());
            case CUSTOM -> action.satisfied(l.reference(), stage.number, Status.REJECTED, ballot);
        };
        if (reject) return Status.REJECTED;
        int required = switch (spec.quorum()) {
            case ONE -> 1;
            case ALL -> users.size();
            case COUNT -> spec.threshold();
            case PERCENT -> (int) Math.ceil(users.size() * spec.threshold() / 100.0);
            default -> 0;
        };
        boolean approved = switch (spec.quorum()) {
            case GROUP -> covers(stage, spec, yes);
            case CUSTOM -> action.satisfied(l.reference(), stage.number, Status.APPROVED, ballot);
            default -> yes.size() >= required;
        };
        if (approved && (spec.rejection() != Rejection.VETO || yes.containsAll(spec.veto()))) return Status.APPROVED;
        users.removeAll(no);
        if (users.size() < required
                || users.size() == yes.size()
                || spec.quorum() == Quorum.GROUP && !covers(stage, spec, users)) return Status.REJECTED;
        return Status.PENDING;
    }

    static void close(Ledger l, Status status) {
        l.status = status;
        for (Stage s : l.stages)
            if (s.state.equals("WAITING") || s.state.equals("PENDING")) {
                s.state = s.state.equals("WAITING") ? "SKIPPED" : "CLOSED";
                s.due = null;
            }
    }
}
