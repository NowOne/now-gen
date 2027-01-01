package com.nowone.approval.service.impl;

import static com.nowone.approval.service.impl.ApprovalLine.denied;

import com.nowone.approval.inter.ApprovalAdministration.*;
import com.nowone.approval.inter.ApprovalPlan;
import com.nowone.approval.inter.ApprovalPlan.*;
import java.util.*;

/** 관리자가 선택하는 승인 조건과 결재선만 바꾼다. 반영·증빙·편집 범위는 업무가 결정한다. */
final class ApprovalRules {
    private ApprovalRules() {}

    static Set<Requirement> choices(ApprovalPlan base) {
        if (!base.permitted()) throw denied();
        if (base.upper() == Requirement.MANDATORY) return Set.of(Requirement.MANDATORY);
        EnumSet<Requirement> available = EnumSet.of(base.upper());
        available.addAll(base.allowed());
        return available;
    }

    static void validate(ApprovalPlan base, Rule rule) {
        if (!choices(base).contains(rule.selected())
                || rule.steps().size() > 30
                || rule.selected() != Requirement.NONE && rule.steps().isEmpty()) throw denied();
        for (Step step : rule.steps()) {
            int size = step.candidates().size();
            if (size > 100
                    || step.veto().size() > 100
                    || new HashSet<>(step.candidates()).size() != size
                    || step.timeoutMillis() > 365L * 86400000
                    || (step.timeoutMillis() == 0) != (step.deadline() == null)
                    || (step.deadline() == Deadline.REASSIGN) != (step.replacement() != null)
                    || step.replacement() != null && step.candidates().contains(step.replacement())) throw denied();
            if (step.candidates().stream().allMatch(c -> c.kind() == Kind.USER)) {
                if (step.quorum() == Quorum.COUNT && step.threshold() > size
                        || step.rejection() == Rejection.COUNT && step.rejectCount() > size
                        || !step.candidates().stream()
                                .map(Candidate::key)
                                .toList()
                                .containsAll(step.veto())) throw denied();
            }
        }
    }

    static ApprovalPlan apply(ApprovalPlan base, Revision revision) {
        if (revision == null) return base;
        Rule rule = revision.rule();
        if (rule != null) {
            if (!revision.baseVersion().equals(base.version())) throw denied();
            validate(base, rule);
        }
        String version = base.version() + "@" + revision.number();
        if (version.length() > 80) throw denied();
        return new ApprovalPlan(
                version,
                base.upper(),
                base.allowed(),
                rule == null ? base.selected() : rule.selected(),
                rule == null ? base.steps() : rule.steps(),
                base.mode(),
                base.scheduledAt(),
                base.evidence(),
                base.independentField(),
                base.editLocked());
    }
}
