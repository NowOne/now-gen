package com.nowone.approval.inter;

import com.nowone.approval.inter.ApprovalPlan.*;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.*;

/** 실행 앱이 등록한 업무를 현재 회사에서 처리한다. 호출자가 회사나 행위자를 지정할 수 없다. */
public interface ApprovalService {
    enum Status {
        PENDING,
        APPROVED,
        REJECTED,
        WITHDRAWN,
        REVOKED,
        EXPIRED
    }

    enum Execution {
        NONE,
        PENDING,
        RUNNING,
        SUCCEEDED,
        FAILED,
        BLOCKED,
        CANCELLED,
        COMPENSATED
    }

    enum Command {
        APPROVE,
        REJECT,
        WITHDRAW,
        REVOKE,
        CANCEL,
        EXECUTE,
        COMPENSATE
    }

    enum Box {
        WAITING,
        SUBMITTED,
        PROCESSED
    }

    record Subject(String target, String version, String reviewer) {}

    record Receipt(String oid, Status status, long version) {}

    record Decision(long version, Status status, String reason, String key) {}

    record Reference(String oid, String requester, Subject subject) {}

    record Ballot(Set<String> users, Set<String> approvals, Set<String> rejections) {}

    record Preview(String summary, String preview, String link) {}

    record Event(int sequence, String type, String actor, String before, String after, long time, String reason) {}

    record Attempt(int number, Execution status, String ref, String error, Long started, Long finished) {}

    record Item(
            Receipt receipt,
            String action,
            String requester,
            long requestedAt,
            int step,
            Execution execution,
            Preview preview) {}

    record DecisionView(String actor, Status status, long time, String reason) {}

    record StepView(int number, String state, Long due, List<DecisionView> decisions) {}

    record Detail(
            Item item,
            List<Command> commands,
            Mode mode,
            Long scheduledAt,
            String ruleVersion,
            Evidence level,
            String evidence,
            List<StepView> steps,
            List<Event> history,
            List<Attempt> attempts) {}

    record Job(Reference reference, String attempt, String executionKey, int number, Mode mode) {}

    record Signal(String id, String request, int step, Deadline type, Set<String> recipients) {}

    interface Action<T> {
        /** 서버에 등록한 업무 동작 이름이다. */
        String name();
        /** 회사와 실제 스키마의 연결 및 기능 활성 여부를 확인한다. */
        void checkScope(String company, String schema);
        /** 신청 권한을 검증하고 변경안을 보관한다. 운영 원본은 변경하지 않는다. */
        Subject prepare(CmUserInfo actor, String oid, T input);
        /** 재전송이 최초와 같은 변경안인지 확인한다. */
        boolean matches(String oid, T input);
        /** 결정·열람·반영 직전 현재 결재 권한을 확인한다. */
        boolean canReview(String company, String reviewer);
        /** 즉시 반영 전에 원본 버전을 검사하고 같은 트랜잭션에서 변경한다. */
        void apply(String company, String requester, String oid, Subject subject);
        /** 각 결정을 저장하기 전에 업무 권한과 원본을 검사하고 최종 반려를 반영한다. */
        default void reviewing(String company, Reference request, String actor, Decision decision, Status result) {}
        /** 최종 승인 후 기존 업무 예약에 인계하거나 즉시 반영한다. */
        default void approved(String company, Reference request, String actor, String reason, Mode mode) {
            if (mode != Mode.IMMEDIATE) throw new UnsupportedOperationException("업무 예약 미등록");
            apply(company, request.requester(), request.oid(), request.subject());
        }
        /** 회사 관리 대상으로 공개할 기준 결재선이다. 등록하지 않은 업무는 기존 동작을 유지한다. */
        default ApprovalPlan defaults(String company) {
            return null;
        }
        /** 동작과 대상에 맞는 상위 규칙과 회사별 선택을 반환한다. */
        default ApprovalPlan plan(String company, Reference request) {
            ApprovalPlan configured = defaults(company);
            if (configured != null) return configured;
            if (request.subject().reviewer() == null
                    || request.subject().reviewer().isBlank()) throw new CmException(CmErrorCode.ACCESS_DENIED);
            return ApprovalPlan.single(request.subject().reviewer());
        }
        /** 조건부 또는 사용자 정의 승인 필요 여부를 판정한다. 기본값은 승인 필수다. */
        default boolean required(String company, Reference request, Requirement requirement) {
            return true;
        }
        /** 배정 알림의 확인 기한을 UTC 밀리초로 정한다. null이면 확인만 받고 보고하지 않는다. 결재 기한과 독립적이다. */
        default Long noticeAckDueAt(String company, Reference request, int step) {
            return null;
        }
        /** 역할·그룹·관리자는 업무의 현재 소속 정보로 해석한다. */
        default Set<String> resolve(String company, Reference request, Candidate candidate) {
            return candidate.kind() == Kind.USER ? Set.of(candidate.key()) : Set.of();
        }
        /** 사용자 정의 승인 또는 반려 조건을 결정한다. */
        default boolean satisfied(Reference request, int step, Status result, Ballot ballot) {
            return false;
        }
        /** 재신청 시 복제할 변경안과 현재 신청 권한을 확인한다. */
        default boolean mayRequest(String company, Reference request) {
            return true;
        }
        /** 현재 원본 버전과 업무 권한이 신청 당시 변경안에 유효한지 확인한다. */
        default boolean current(String company, Reference request) {
            return true;
        }
        /** 공개 범위가 더 좁은 업무는 상세·미리보기·이력 권한을 추가 검사한다. */
        default boolean readable(CmUserInfo actor, Reference request) {
            return true;
        }
        /** 열람이 허용된 원문에서 요약·미리보기·업무 내부 경로만 구성한다. */
        default Preview preview(CmUserInfo actor, Reference request) {
            return new Preview(name(), null, null);
        }
        /** 상세 권한을 확인한 뒤 목록에서 생략한 변경안을 제공한다. */
        default Preview detailPreview(CmUserInfo actor, Reference request) {
            return preview(actor, request);
        }
        /** 지정 수준의 증빙만 돌려준다. 원본의 민감값은 업무에서 거른다. */
        default String evidence(Reference request, Evidence level) {
            return null;
        }
        /** 실행 키로 멱등 처리한다. 외부 결과 대기는 null, 완료는 결과 참조를 반환한다. */
        default String execute(String company, Job job) {
            Reference r = job.reference();
            apply(company, r.requester(), r.oid(), r.subject());
            return r.subject().target();
        }
        /** 업무별 역처리를 현재 사용자에게 허용할 때만 결재함에 표시한다. */
        default boolean canCompensate(CmUserInfo actor, Reference request) {
            return false;
        }

        /** 성공한 작업의 업무별 역처리를 수행한다. 지원하지 않으면 상태를 변경하지 않는다. */
        default void compensate(String company, Reference request, String executionKey) {
            throw new UnsupportedOperationException("보상 처리 미등록");
        }
        /** 기한 알림·보고·재배정을 이벤트 ID로 중복 없이 전달한다. */
        default void notify(String company, Signal signal) {
            throw new UnsupportedOperationException("통지 처리 미등록");
        }
        /** 변경안 종료 시 원문 보존·잠금 해제 등 업무별 처리를 한다. */
        default void closed(String company, Reference request, Status status) {}
    }

    /** 동일 신청의 재전송은 기존 접수증으로 응답한다. */
    <T> Receipt request(Action<T> action, String key, T input);
    /** 신청자 또는 현재 열람 권한이 있는 결재자의 상태 조회다. */
    Receipt get(Action<?> action, String oid);

    /** 로그인한 사용자가 현재 단계에서 결정할 수 있는 요청만 반환한다. */
    Receipt pendingDecision(Action<?> action, String oid);
    /** 확인한 버전에서 한 사람당 단계별 한 번만 결정한다. */
    Receipt decide(Action<?> action, String oid, Decision decision);
    /** 현재 사용자의 결재함을 최근 신청 순으로 조회한다. */
    List<Item> inbox(Box box, int offset, int limit);
    /** 현행 권한을 재검사해 증빙과 절차 및 실행 이력을 반환한다. */
    Detail detail(Action<?> action, String oid);
    /** 미결 상태의 본인 신청을 회수한다. */
    Receipt withdraw(Action<?> action, String oid, long version, String reason);
    /** 실행 전 당사자의 결정 철회로 해당 요청을 종료한다. */
    Receipt revoke(Action<?> action, String oid, long version, String reason);
    /** 실행 대기 또는 실패 상태의 반영만 취소한다. */
    Receipt cancel(Action<?> action, String oid, long version, String reason);
    /** 성공한 업무의 역처리를 한 번만 실행한다. */
    Receipt compensate(Action<?> action, String oid, long version, String reason);
    /** 수동 실행 또는 실패한 버전의 재시도를 요청한다. */
    Execution execute(Action<?> action, String oid, long version);
    /** 업무가 원본을 잠근 뒤 호출해 진행 중인 변경과 충돌하는 편집을 차단한다. */
    void checkEditable(Action<?> action, String target, String field);
}
