package com.nowone.approval.inter;

import com.nowone.approval.inter.ApprovalPlan.*;
import java.util.List;
import java.util.Set;

/** 현재 회사에서 관리 가능하도록 등록한 업무의 승인 조건과 결재선이다. */
public interface ApprovalAdministration {
    record Rule(Requirement selected, List<Step> steps) {
        public Rule {
            steps = List.copyOf(steps);
        }
    }

    record Revision(long number, String baseVersion, Rule rule, String editor, long changedAt) {}

    record Settings(
            String action,
            String baseVersion,
            Requirement upper,
            Set<Requirement> choices,
            Rule defaults,
            Revision latest,
            List<Revision> history) {}

    record Change(String action, String baseVersion, long expected, Rule rule) {}

    /** 허용된 업무의 기본값과 최근 변경 내역을 조회한다. */
    List<Settings> settings();
    /** 확인한 버전에서 한 번만 저장한다. rule이 null이면 업무 기본값으로 복원한다. */
    Settings update(Change change);
}
