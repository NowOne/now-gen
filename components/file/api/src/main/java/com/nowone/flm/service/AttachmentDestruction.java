package com.nowone.flm.service;

import com.nowone.cm.data.retention.RetentionPolicy;
import java.util.*;

/** 실행 앱이 승인 원장과 권한, 보존 명령을 조회한다. 요청에서 받은 승인자 목록을 사용하지 않는다. */
public interface AttachmentDestruction {
    enum Mode {
        AUTO,
        SCHEDULED,
        APPROVAL,
        DOUBLE,
        HOLD
    }

    record Decision(
            String actor,
            String oid,
            RetentionPolicy retention,
            Mode mode,
            long scheduled,
            List<String> approvers,
            boolean authorized) {
        public Decision {
            Objects.requireNonNull(mode);
            Objects.requireNonNull(retention);
            approvers = List.copyOf(approvers);
        }

        public boolean permits(String target, Long created, long at) {
            if (!authorized
                    || actor == null
                    || actor.isBlank()
                    || !target.equals(oid)
                    || retention.action() != RetentionPolicy.Action.DESTROY
                    || retention.preview("FlmFileItem", target, created, at).isEmpty()) return false;
            long approvals = approvers.stream()
                    .map(String::strip)
                    .filter(id -> !id.isEmpty() && !id.equals(actor))
                    .distinct()
                    .count();
            return switch (mode) {
                case AUTO -> true;
                case HOLD -> false;
                case SCHEDULED -> scheduled > 0 && at >= scheduled;
                case APPROVAL -> approvals >= 1;
                case DOUBLE -> approvals >= 2;
            };
        }
    }

    /** 대상의 현재 회사·작업 실행 자격과 유효 승인자를 매번 원장에서 조회한다. */
    Decision current(String oid);

    /** 보류·중단·실패·완료 결과를 별도 감사 경계에 기록한다. */
    void audit(Decision decision, String result);
}
