package com.nowone.approval.service.impl;

import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.approval.persistence.Ledger;
import com.nowone.approval.persistence.Ledger.Stage;
import com.nowone.cm.service.NoticeCenter;
import java.util.*;

/** 업무 원문, 대상 식별자, 자유 입력 사유를 알림 채널에 복제하지 않는다. */
final class ApprovalNotices {
    private ApprovalNotices() {}

    static void assigned(NoticeCenter center, String company, Ledger ledger, Action<?> action) {
        Stage stage = ledger.active();
        if (stage == null) return;
        Set<String> reviewers = new LinkedHashSet<>();
        for (String user : stage.members.keySet())
            if (ApprovalLine.eligible(action, company, ledger, stage, user)) reviewers.add(user);
        if (!reviewers.isEmpty()) {
            center.enqueue(
                    new NoticeCenter.Message(
                                    company,
                                    "approval." + stage.oid,
                                    NoticeCenter.Level.NORMAL,
                                    "새 결재 요청",
                                    "결재함의 결재 대기에서 확인하세요.",
                                    0)
                            .requiringConfirmation(action.noticeAckDueAt(company, ledger.reference(), stage.number)),
                    reviewers);
        }
    }

    static void deadline(NoticeCenter center, String company, Signal signal) {
        String title = switch (signal.type()) {
            case NOTIFY -> "결재 기한 경과";
            case ESCALATE -> "미처리 결재 상위 보고";
            case REASSIGN -> "결재 요청 재배정";
            case EXPIRE -> "결재 요청 만료";
        };
        send(center, company, signal.id(), signal.recipients(), title, "결재 기한이 경과했습니다. 담당 업무를 확인하세요.", true);
    }

    static void result(NoticeCenter center, String company, Ledger ledger, String id, String type) {
        String title = switch (type) {
            case "APPROVED" ->
                ledger.status == Status.APPROVED
                                && ledger.plan.mode() != com.nowone.approval.inter.ApprovalPlan.Mode.IMMEDIATE
                        ? "결재 승인"
                        : null;
            case "REJECTED" -> ledger.status == Status.REJECTED ? "결재 반려" : null;
            case "APPLIED" -> "결재 업무 반영 완료";
            case "BLOCKED" -> "결재 업무 반영 차단";
            case "FAILED" -> "결재 업무 반영 실패";
            case "EXPIRED" -> "결재 요청 만료";
            case "REVOKED" -> "결재 승인 철회";
            case "CANCELLED" -> "결재 업무 반영 취소";
            case "COMPENSATED" -> "결재 업무 반영 복구";
            default -> null;
        };
        if (title != null)
            send(
                    center,
                    company,
                    id,
                    List.of(ledger.requester),
                    title,
                    "결재함의 내 신청에서 확인하세요.",
                    type.equals("FAILED") || type.equals("BLOCKED"));
    }

    private static void send(
            NoticeCenter center,
            String company,
            String id,
            Collection<String> recipients,
            String title,
            String body,
            boolean required) {
        center.enqueue(
                new NoticeCenter.Message(
                        company,
                        "approval." + id,
                        required ? NoticeCenter.Level.REQUIRED : NoticeCenter.Level.NORMAL,
                        title,
                        body,
                        0),
                recipients);
    }
}
