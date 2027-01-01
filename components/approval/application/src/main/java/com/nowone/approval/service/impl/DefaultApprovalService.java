package com.nowone.approval.service.impl;

import static com.nowone.approval.service.impl.ApprovalLine.*;

import com.nowone.approval.inter.*;
import com.nowone.approval.inter.ApprovalAdministration.*;
import com.nowone.approval.inter.ApprovalPlan.*;
import com.nowone.approval.persistence.*;
import com.nowone.approval.persistence.Ledger.*;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cm.service.NoticeCenter;
import java.time.Clock;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class DefaultApprovalService implements ApprovalService, ApprovalJobs, ApprovalAdministration {
    private final CmAccessChecker cmAccessChecker;
    private final Optional<NoticeCenter> noticeCenter;
    private final ApprovalRepository approvalRepository;
    private final LoggedInfoService loggedInfoService;
    private final IdGenerator idGenerator;
    private final ObjectProvider<Action<?>> actions;
    private final Clock clock;
    private final TransactionTemplate transaction;

    public DefaultApprovalService(
            ApprovalRepository approvalRepository,
            @Qualifier("securityLoggedInfoService") LoggedInfoService loggedInfoService,
            IdGenerator idGenerator,
            ObjectProvider<Action<?>> actions,
            Optional<Clock> clock,
            CmAccessChecker cmAccessChecker,
            Optional<NoticeCenter> noticeCenter,
            PlatformTransactionManager platformTransactionManager) {
        this.noticeCenter = noticeCenter;
        this.cmAccessChecker = cmAccessChecker;
        this.approvalRepository = approvalRepository;
        this.loggedInfoService = loggedInfoService;
        this.idGenerator = idGenerator;
        this.actions = actions;
        this.clock = clock.orElseGet(Clock::systemUTC);
        transaction = new TransactionTemplate(platformTransactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    private CmUserInfo administrator() {
        CmUserInfo user = actor(null);
        if (!cmAccessChecker.check(user.getOid(), "/adm/approval-settings")) throw denied();
        return user;
    }

    private Settings settings(Action<?> action, ApprovalPlan base) {
        List<Revision> history = approvalRepository.rules(action.name(), 20);
        return new Settings(
                action.name(),
                base.version(),
                base.upper(),
                ApprovalRules.choices(base),
                new Rule(base.selected(), base.steps()),
                history.isEmpty() ? null : history.getFirst(),
                history);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Settings> settings() {
        String company = administrator().getCompOid();
        List<Settings> rows = new ArrayList<>();
        for (Action<?> action : actions.stream().toList()) {
            try {
                scope(action);
            } catch (CmException | SecurityException unavailable) {
                continue;
            }
            ApprovalPlan base = action.defaults(company);
            if (base != null) rows.add(settings(action, base));
        }
        rows.sort(Comparator.comparing(Settings::action));
        return rows;
    }

    @Override
    @Transactional
    public Settings update(Change change) {
        CmUserInfo editor = administrator();
        if (change == null || empty(change.action())) throw denied();
        Action<?> action = registered(change.action());
        String company = scope(action);
        ApprovalPlan base = action.defaults(company);
        if (base == null) throw denied();
        List<Revision> previous = approvalRepository.rules(action.name(), 1);
        long number = previous.isEmpty() ? 0 : previous.getFirst().number();
        if (!base.version().equals(change.baseVersion()) || number != change.expected())
            throw new java.util.ConcurrentModificationException();
        Revision next = new Revision(number + 1, base.version(), change.rule(), editor.getOid(), clock.millis());
        ApprovalRules.apply(base, next);
        approvalRepository.appendRule(idGenerator.id(), action.name(), next);
        return settings(action, base);
    }

    private ApprovalPlan plan(Action<?> action, String company, Reference ref) {
        ApprovalPlan base = action.plan(company, ref);
        ApprovalPlan template = action.defaults(company);
        if (template == null) return base;
        List<Revision> history = approvalRepository.rules(action.name(), 1);
        if (history.isEmpty()) return base;
        Revision latest = history.getFirst();
        if (latest.rule() != null) ApprovalRules.validate(template, latest.rule());
        return ApprovalRules.apply(base, latest);
    }

    private Action<?> registered(String name) {
        return actions.stream()
                .filter(a -> name.equals(a.name()))
                .reduce((a, b) -> {
                    throw denied();
                })
                .orElseThrow(ApprovalLine::denied);
    }

    private String scope(Action<?> action) {
        CmRequestContext ctx = CmScopedHelper.ctx();
        if (ctx == null || empty(ctx.getCompOid()) || CmConst.Tenant.isNoSchema(ctx.getSchemaId())) throw denied();
        if (action != null) {
            if (empty(action.name()) || registered(action.name()) != action) throw denied();
            action.checkScope(ctx.getCompOid(), ctx.getSchemaId());
        }
        approvalRepository.requireSchema(ctx.getSchemaId());
        return ctx.getCompOid();
    }

    private CmUserInfo actor(Action<?> action) {
        CmUserInfo actor = loggedInfoService.loginUser();
        CmRequestContext ctx = CmScopedHelper.ctx();
        if (actor == null
                || empty(actor.getOid())
                || empty(actor.getCompOid())
                || ctx == null
                || !actor.getCompOid().equals(ctx.getCompOid())) throw denied();
        scope(action);
        return actor;
    }

    private static void key(String key) {
        if (key == null || !key.matches("[a-zA-Z0-9_-]{1,64}")) throw denied();
    }

    private static void reason(String reason) {
        if (empty(reason) || reason.length() > 500) throw denied();
    }

    private static boolean required(ApprovalPlan plan, String company, Reference ref, Action<?> action) {
        if (!plan.permitted()) throw denied();
        return switch (plan.selected()) {
            case MANDATORY, REQUIRED -> true;
            case NONE -> false;
            case CONDITIONAL, CUSTOM -> action.required(company, ref, plan.selected());
        };
    }

    private void event(Ledger l, String type, String user, String before, String after, String reason, String ref) {
        l.history.add(new Audit(
                idGenerator.id(),
                new Event(l.history.size() + 1, type, user, before, after, clock.millis(), reason),
                ref));
        noticeCenter.ifPresent(center -> ApprovalNotices.result(
                center,
                CmScopedHelper.ctx().getCompOid(),
                l,
                l.history.getLast().oid(),
                type));
    }

    private void save(Ledger l) {
        Long next = l.active() == null ? null : l.active().due;
        if (l.execution() == Execution.PENDING && l.plan.mode() != Mode.MANUAL && l.plan.mode() != Mode.EXTERNAL)
            next = l.plan.mode() == Mode.SCHEDULED ? l.plan.scheduledAt() : clock.millis();
        if (l.execution() == Execution.RUNNING) next = l.latest().started + 300000L;
        if (l.pendingSignal()) next = next == null ? clock.millis() : Math.min(next, clock.millis());
        l.nextWork = next;
        approvalRepository.save(l);
    }

    private Ledger load(Action<?> action, String oid, boolean lock) {
        if (empty(oid)) throw denied();
        return approvalRepository.get(action.name(), oid, lock).orElseThrow(ApprovalLine::denied);
    }

    private static boolean reader(CmUserInfo actor, Action<?> action, Ledger l) {
        return (actor.getOid().equals(l.requester)
                        || l.stages.stream()
                                .anyMatch(s -> !s.state.equals("WAITING")
                                        && !s.state.equals("SKIPPED")
                                        && eligible(action, actor.getCompOid(), l, s, actor.getOid())))
                && action.readable(actor, l.reference());
    }

    private Ledger authorized(CmUserInfo actor, Action<?> action, String oid, boolean lock) {
        Ledger l = load(action, oid, lock);
        if (!reader(actor, action, l)) throw denied();
        return l;
    }

    @Override
    @Transactional
    public <T> Receipt request(Action<T> action, String key, T input) {
        CmUserInfo actor = actor(action);
        String company = actor.getCompOid();
        key(key);
        Ledger previous =
                approvalRepository.previous(action.name(), actor.getOid(), key).orElse(null);
        if (previous != null) {
            if (!reader(actor, action, previous)
                    || !action.mayRequest(company, previous.reference())
                    || !action.matches(previous.oid, input)) throw denied();
            return previous.receipt();
        }
        String oid = idGenerator.id();
        Subject subject = action.prepare(actor, oid, input);
        if (subject == null || empty(subject.target()) || empty(subject.version())) throw denied();
        Reference ref = new Reference(oid, actor.getOid(), subject);
        if (!action.mayRequest(company, ref)) throw denied();
        ApprovalPlan plan = plan(action, company, ref);
        boolean approval = required(plan, company, ref, action);
        if (approvalRepository.occupied(action.name(), subject.target(), plan.independentField(), false))
            throw denied();
        String evidence = plan.evidence() == Evidence.REFERENCE ? null : action.evidence(ref, plan.evidence());
        if (plan.evidence() != Evidence.REFERENCE && empty(evidence)) throw denied();
        Ledger l = new Ledger(oid, action.name(), actor.getOid(), key, subject, plan, evidence, clock.millis());
        if (approval) {
            assign(l, action, company, idGenerator, l.created);
            noticeCenter.ifPresent(center -> ApprovalNotices.assigned(center, company, l, action));
        }
        event(l, "REQUESTED", actor.getOid(), null, "PENDING", null, null);
        if (!approval) {
            // 즉시 반영도 신청 키와 진행 중 대상의 유일성을 먼저 검사한다.
            save(l);
            event(l, "NOT_REQUIRED", null, "PENDING", "APPROVED", null, null);
            approve(l, action, company, actor.getOid(), null);
        }
        save(l);
        return l.receipt();
    }

    @Override
    @Transactional(readOnly = true)
    public void checkEditable(Action<?> action, String target, String field) {
        actor(action);
        if (empty(target) || approvalRepository.occupied(action.name(), target, field == null ? "" : field, true))
            throw denied();
    }

    @Override
    @Transactional(readOnly = true)
    public Receipt get(Action<?> action, String oid) {
        return authorized(actor(action), action, oid, false).receipt();
    }

    @Override
    @Transactional(readOnly = true)
    public Receipt pendingDecision(Action<?> action, String oid) {
        CmUserInfo actor = actor(action);
        Ledger ledger = load(action, oid, false);
        return ledger.status == Status.PENDING
                        && reader(actor, action, ledger)
                        && commands(actor, action, ledger).contains(Command.APPROVE)
                ? ledger.receipt()
                : null;
    }

    @Override
    @Transactional
    public Receipt decide(Action<?> action, String oid, Decision decision) {
        CmUserInfo actor = actor(action);
        String user = actor.getOid(), company = actor.getCompOid();
        Ledger l = authorized(actor, action, oid, true);
        if (user.equals(l.requester) || decision == null) throw denied();
        key(decision.key());
        for (Vote vote : l.votes)
            if (vote.actor().equals(user) && vote.decision().key().equals(decision.key())) {
                if (!decision.equals(vote.decision())
                        || !eligible(action, company, l, l.stages.get(vote.step() - 1), user)) throw denied();
                return l.receipt();
            }
        Stage stage = l.active();
        if (stage == null
                || l.status != Status.PENDING
                || decision.version() != l.version
                || !eligible(action, company, l, stage, user)
                || voted(l, stage, user)
                || !votersValid(action, company, l)
                || (decision.status() != Status.APPROVED && decision.status() != Status.REJECTED)
                || (decision.reason() != null && decision.reason().length() > 500)
                || stage.due != null && stage.due <= clock.millis()) throw denied();
        if (decision.status() == Status.REJECTED) reason(decision.reason());
        String vote = idGenerator.id();
        l.votes.add(new Vote(vote, stage.number, stage.members.get(user).oid(), user, decision, clock.millis()));
        l.version++;
        Status result = result(l, stage, action);
        boolean last = stage.number == l.stages.size();
        if (result != Status.PENDING) {
            stage.due = null;
            stage.state = result.name();
            if (result == Status.REJECTED) close(l, Status.REJECTED);
            else if (last) l.status = Status.APPROVED;
            else {
                open(l, stage.number, clock.millis());
                noticeCenter.ifPresent(center -> ApprovalNotices.assigned(center, company, l, action));
            }
        }
        action.reviewing(company, l.reference(), user, decision, l.status);
        event(l, decision.status().name(), user, "PENDING", l.status.name(), decision.reason(), vote);
        if (l.status == Status.APPROVED) approve(l, action, company, user, decision.reason());
        if (l.status == Status.REJECTED) action.closed(company, l.reference(), l.status);
        save(l);
        return l.receipt();
    }

    private String blocked(Ledger l, Action<?> action, String company) {
        if (!action.mayRequest(company, l.reference()) || !votersValid(action, company, l)) return "ACCESS_REVOKED";
        if (!action.current(company, l.reference())) return "VERSION_CHANGED";
        ApprovalPlan current;
        try {
            current = plan(action, company, l.reference());
        } catch (CmException | IllegalArgumentException obsolete) {
            return "RULE_CHANGED";
        }
        if (!current.permitted()
                || required(current, company, l.reference(), action)
                        && (l.votes.isEmpty()
                                || !current.version().equals(l.plan.version())
                                || current.selected() == Requirement.MANDATORY
                                        && l.plan.selected() != Requirement.MANDATORY)) return "RULE_CHANGED";
        return null;
    }

    private void approve(Ledger l, Action<?> action, String company, String user, String reason) {
        l.status = Status.APPROVED;
        Run run = new Run(idGenerator.id(), 1);
        l.attempts.add(run);
        if (l.plan.mode() != Mode.IMMEDIATE && l.plan.mode() != Mode.EXTERNAL) return;
        if (blocked(l, action, company) != null) throw denied();
        action.approved(company, l.reference(), user, reason, l.plan.mode());
        if (l.plan.mode() == Mode.EXTERNAL) return;
        run.started = clock.millis();
        run.status = Execution.SUCCEEDED;
        run.result = l.subject.target();
        run.finished = clock.millis();
        event(l, "APPLIED", user, "APPROVED", "SUCCEEDED", null, run.oid);
    }

    private List<Command> commands(CmUserInfo actor, Action<?> action, Ledger l) {
        String user = actor.getOid();
        List<Command> commands = new ArrayList<>();
        Stage stage = l.active();
        if (user.equals(l.requester)) {
            if (l.status == Status.PENDING && l.votes.isEmpty()) commands.add(Command.WITHDRAW);
            if (l.status == Status.APPROVED && l.open() && l.execution() != Execution.RUNNING) {
                if (l.execution() == Execution.FAILED && l.plan.mode() != Mode.EXTERNAL
                        || l.execution() == Execution.PENDING && l.plan.mode() == Mode.MANUAL)
                    commands.add(Command.EXECUTE);
                commands.add(Command.CANCEL);
            }
            if (l.execution() == Execution.SUCCEEDED
                    && action.canCompensate(actor, l.reference())
                    && action.mayRequest(actor.getCompOid(), l.reference())) commands.add(Command.COMPENSATE);
        } else {
            if (stage != null
                    && (stage.due == null || stage.due > clock.millis())
                    && !voted(l, stage, user)
                    && eligible(action, actor.getCompOid(), l, stage, user)
                    && votersValid(action, actor.getCompOid(), l)) {
                commands.add(Command.APPROVE);
                commands.add(Command.REJECT);
            }
            if (l.open()
                    && l.execution() != Execution.RUNNING
                    && l.votes.stream()
                            .anyMatch(
                                    v -> v.actor().equals(user) && v.decision().status() == Status.APPROVED))
                commands.add(Command.REVOKE);
        }
        return List.copyOf(commands);
    }

    private Item item(CmUserInfo actor, Action<?> action, Ledger l, boolean detail) {
        Preview preview = detail ? action.detailPreview(actor, l.reference()) : action.preview(actor, l.reference());
        if (preview != null
                && preview.link() != null
                && (!preview.link().startsWith("/")
                        || preview.link().startsWith("//")
                        || preview.link().contains("\\"))) throw denied();
        return new Item(
                l.receipt(),
                l.action,
                l.requester,
                l.created,
                l.active() == null ? 0 : l.active().number,
                l.execution(),
                preview);
    }

    @Override
    @Transactional(readOnly = true)
    public Detail detail(Action<?> action, String oid) {
        CmUserInfo actor = actor(action);
        Ledger l = authorized(actor, action, oid, false);
        return new Detail(
                item(actor, action, l, true),
                commands(actor, action, l),
                l.plan.mode(),
                l.plan.mode() == Mode.SCHEDULED || l.plan.mode() == Mode.EXTERNAL ? l.plan.scheduledAt() : null,
                l.plan.version(),
                l.plan.evidence(),
                l.evidence,
                l.stages.stream()
                        .map(s -> new StepView(
                                s.number,
                                s.state,
                                s.due,
                                l.votes.stream()
                                        .filter(v -> v.step() == s.number)
                                        .map(v -> new DecisionView(
                                                v.actor(),
                                                v.decision().status(),
                                                v.time(),
                                                v.decision().reason()))
                                        .toList()))
                        .toList(),
                l.history.stream().map(Audit::event).toList(),
                l.attempts.stream()
                        .map(r -> new Attempt(r.number, r.status, r.result, r.error, r.started, r.finished))
                        .toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Item> inbox(Box box, int offset, int limit) {
        CmUserInfo actor = actor(null);
        if (box == null || offset < 0 || limit < 1 || limit > 100) throw denied();
        List<Item> items = new ArrayList<>();
        int index = 0, skip = offset;
        while (items.size() < limit) {
            List<Ledger> page = approvalRepository.page(box, actor.getOid(), index, 50);
            for (Ledger l : page) {
                try {
                    Action<?> action = registered(l.action);
                    action.checkScope(actor.getCompOid(), CmScopedHelper.ctx().getSchemaId());
                    if (!reader(actor, action, l)) continue;
                    if (box == Box.WAITING
                            && (l.active() == null
                                    || !eligible(action, actor.getCompOid(), l, l.active(), actor.getOid()))) continue;
                    if (skip > 0) {
                        skip--;
                        continue;
                    }
                    items.add(item(actor, action, l, false));
                    if (items.size() == limit) break;
                } catch (CmException | SecurityException denied) {
                    // 해제된 업무나 열람권을 잃은 항목은 건수와 미리보기에도 포함하지 않는다.
                }
            }
            if (page.size() < 50) break;
            index += page.size();
        }
        return List.copyOf(items);
    }

    @Override
    @Transactional
    public Receipt withdraw(Action<?> action, String oid, long version, String reason) {
        return terminate(action, oid, version, reason, "WITHDRAWN");
    }

    @Override
    @Transactional
    public Receipt revoke(Action<?> action, String oid, long version, String reason) {
        return terminate(action, oid, version, reason, "REVOKED");
    }

    @Override
    @Transactional
    public Receipt cancel(Action<?> action, String oid, long version, String reason) {
        return terminate(action, oid, version, reason, "CANCELLED");
    }

    @Override
    @Transactional
    public Receipt compensate(Action<?> action, String oid, long version, String reason) {
        return terminate(action, oid, version, reason, "COMPENSATED");
    }

    private Receipt terminate(Action<?> action, String oid, long version, String reason, String operation) {
        CmUserInfo actor = actor(action);
        Ledger l = authorized(actor, action, oid, true);
        String user = actor.getOid();
        reason(reason);
        if (operation.equals("REVOKED")) {
            if (l.votes.stream()
                    .noneMatch(v -> v.actor().equals(user) && v.decision().status() == Status.APPROVED)) throw denied();
        } else if (!user.equals(l.requester)) throw denied();
        if (l.history.stream()
                .anyMatch(h -> operation.equals(h.event().type())
                        && user.equals(h.event().actor())
                        && reason.equals(h.event().reason()))) return l.receipt();
        if (l.version != version) throw denied();
        String before = l.status.name();
        switch (operation) {
            case "WITHDRAWN" -> {
                if (l.status != Status.PENDING || !l.votes.isEmpty()) throw denied();
                close(l, Status.WITHDRAWN);
            }
            case "REVOKED", "CANCELLED" -> {
                if (!l.open()
                        || l.execution() == Execution.RUNNING
                        || operation.equals("CANCELLED") && l.status != Status.APPROVED) throw denied();
                if (l.latest() != null) {
                    l.latest().status = Execution.CANCELLED;
                    l.latest().finished = clock.millis();
                }
                if (operation.equals("REVOKED")) close(l, Status.REVOKED);
            }
            case "COMPENSATED" -> {
                if (l.execution() != Execution.SUCCEEDED || !action.mayRequest(actor.getCompOid(), l.reference()))
                    throw denied();
                action.compensate(actor.getCompOid(), l.reference(), oid);
                Run run = new Run(idGenerator.id(), l.attempts.size() + 1);
                run.status = Execution.COMPENSATED;
                run.started = clock.millis();
                run.finished = run.started;
                l.attempts.add(run);
            }
            default -> throw denied();
        }
        if (!operation.equals("COMPENSATED")) action.closed(actor.getCompOid(), l.reference(), l.status);
        l.version++;
        event(l, operation, user, before, operation, reason, null);
        save(l);
        return l.receipt();
    }

    @Override
    public Execution execute(Action<?> action, String oid, long version) {
        return dispatch(action, oid, version);
    }

    private static boolean readyToExecute(ApprovalPlan plan, boolean manual, long now) {
        return switch (plan.mode()) {
            case EXTERNAL -> false;
            case MANUAL -> manual;
            case SCHEDULED -> now >= plan.scheduledAt();
            default -> true;
        };
    }

    private Job claim(Action<?> action, String oid, Long manual) {
        String company = scope(action);
        Ledger l;
        if (manual != null) {
            CmUserInfo actor = actor(action);
            l = authorized(actor, action, oid, true);
            if (!actor.getOid().equals(l.requester)) throw denied();
            if (l.execution() == Execution.SUCCEEDED || l.execution() == Execution.RUNNING) return null;
            if (l.version != manual) throw denied();
        } else l = load(action, oid, true);
        if (l.status != Status.APPROVED
                || l.execution() != Execution.PENDING && !(manual != null && l.execution() == Execution.FAILED)) {
            if (manual != null) throw denied();
            return null;
        }
        if (!readyToExecute(l.plan, manual != null, clock.millis())) {
            if (manual != null) throw denied();
            return null;
        }
        if (l.execution() == Execution.FAILED) l.attempts.add(new Run(idGenerator.id(), l.attempts.size() + 1));
        Run run = l.latest();
        String denial = blocked(l, action, company);
        l.version++;
        if (denial != null) {
            end(l, Execution.BLOCKED, null, denial);
            return null;
        }
        run.status = Execution.RUNNING;
        run.started = clock.millis();
        event(l, "STARTED", manual == null ? null : l.requester, "PENDING", "RUNNING", null, run.oid);
        save(l);
        return new Job(l.reference(), run.oid, l.oid, run.number, l.plan.mode());
    }

    private Execution end(Ledger l, Execution status, String result, String error) {
        Run run = l.latest();
        run.status = status;
        run.result = result;
        run.error = error;
        run.finished = clock.millis();
        l.version++;
        event(
                l,
                status == Execution.SUCCEEDED ? "APPLIED" : status.name(),
                null,
                run.started == null ? "PENDING" : "RUNNING",
                status.name(),
                error,
                run.oid);
        save(l);
        return status;
    }

    private Execution dispatch(Action<?> action, String oid, Long manual) {
        Job job = transaction.execute(tx -> claim(action, oid, manual));
        if (job == null)
            return transaction.execute(tx -> {
                scope(action);
                return load(action, oid, false).execution();
            });
        try {
            return transaction.execute(tx -> {
                String company = scope(action);
                Ledger l = load(action, oid, true);
                if (!l.latest().oid.equals(job.attempt()) || l.execution() != Execution.RUNNING) return l.execution();
                String denial = blocked(l, action, company);
                if (denial != null) return end(l, Execution.BLOCKED, null, denial);
                String ref = action.execute(company, job);
                if (ref == null) return Execution.RUNNING;
                if (ref.length() > 100) throw new IllegalStateException("결과 참조 길이 초과");
                return end(l, Execution.SUCCEEDED, ref, null);
            });
        } catch (RuntimeException failure) {
            // 업무 트랜잭션 롤백 후 별도 트랜잭션에 분류만 남기고 원문은 공개하지 않는다.
            return recordResult(action, oid, job.attempt(), false, "APPLY_FAILED");
        }
    }

    @Override
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void external(Action<?> action, String oid, Execution status, String reference) {
        String company = scope(action);
        Ledger l = load(action, oid, true);
        if (l.plan.mode() != Mode.EXTERNAL
                || l.status != Status.APPROVED
                || empty(reference)
                || reference.length() > 100) throw denied();
        if (status == Execution.PENDING && l.execution() == Execution.FAILED) {
            l.attempts.add(new Run(idGenerator.id(), l.attempts.size() + 1));
            l.version++;
            event(l, "RETRIED", null, "FAILED", "PENDING", null, l.latest().oid);
            save(l);
            return;
        }
        if (l.execution() != Execution.PENDING) throw denied();
        if (status == Execution.SUCCEEDED) {
            if (clock.millis() < l.plan.scheduledAt() || blocked(l, action, company) != null) throw denied();
            end(l, status, reference, null);
        } else if (status == Execution.FAILED) {
            end(l, status, null, "EXTERNAL_FAILED");
        } else throw denied();
    }

    @Override
    public Execution recordResult(Action<?> action, String oid, String attempt, boolean success, String result) {
        return transaction.execute(tx -> {
            scope(action);
            Ledger l = load(action, oid, true);
            Run run = l.latest();
            if (run == null
                    || !run.oid.equals(attempt)
                    || empty(result)
                    || result.length() > 100
                    || !success && !result.matches("[A-Z0-9_]{1,80}")) throw denied();
            if (run.status != Execution.RUNNING) {
                if (success && run.status == Execution.SUCCEEDED && result.equals(run.result)
                        || !success && run.status == Execution.FAILED && result.equals(run.error)) return run.status;
                throw denied();
            }
            return end(
                    l,
                    success ? Execution.SUCCEEDED : Execution.FAILED,
                    success ? result : null,
                    success ? null : result);
        });
    }

    @Override
    public void verifyScope() {
        transaction.executeWithoutResult(tx -> scope(null));
    }

    @Override
    public int run(int limit) {
        if (limit < 1 || limit > 500) throw denied();
        List<ApprovalRepository.Work> work = transaction.execute(tx -> {
            scope(null);
            return approvalRepository.due(clock.millis(), limit);
        });
        int count = 0;
        RuntimeException firstFailure = null;
        for (ApprovalRepository.Work row : work) {
            try {
                Action<?> action = registered(row.action());
                boolean launch = Boolean.TRUE.equals(transaction.execute(tx -> advance(action, row.oid())));
                if (launch) dispatch(action, row.oid(), null);
                else transaction.executeWithoutResult(tx -> notifyDue(action, row.oid()));
                count++;
            } catch (RuntimeException failure) {
                // 실패한 트랜잭션과 별도로 조회 순서만 바꾼다. 단계 기한과 요청 버전은 보존한다.
                try {
                    transaction.executeWithoutResult(tx -> {
                        scope(null);
                        approvalRepository.defer(row, clock.millis());
                    });
                } catch (RuntimeException retryFailure) {
                    if (failure != retryFailure) failure.addSuppressed(retryFailure);
                }
                if (firstFailure == null) firstFailure = failure;
            }
        }
        if (firstFailure != null) throw firstFailure;
        return count;
    }

    private boolean advance(Action<?> action, String oid) {
        String company = scope(action);
        Ledger l = load(action, oid, true);
        long now = clock.millis();
        if (l.execution() == Execution.RUNNING && now - l.latest().started >= 300000L) {
            end(l, Execution.FAILED, null, "TIMEOUT");
            return false;
        }
        // 지난 단계의 통지 재시도 때문에 수동·예약 건이 실행 시점보다 먼저 조회될 수 있다.
        if (l.execution() == Execution.PENDING) return readyToExecute(l.plan, false, now);
        Stage stage = l.active();
        if (stage == null || stage.due == null || stage.due > now) return false;
        Step step = l.plan.steps().get(stage.number - 1);
        Deadline deadline = step.deadline();
        if (deadline == Deadline.EXPIRE) {
            close(l, Status.EXPIRED);
            action.closed(company, l.reference(), l.status);
            event(l, "EXPIRED", null, "PENDING", "EXPIRED", null, stage.oid);
        } else {
            if (deadline == Deadline.REASSIGN) reassign(l, stage, action, company, step);
            event(l, "DUE_" + deadline, null, "PENDING", "PENDING", null, stage.oid);
        }
        l.version++;
        stage.due = null;
        save(l);
        return false;
    }

    private void reassign(Ledger l, Stage stage, Action<?> action, String company, Step step) {
        Set<String> replacements = new LinkedHashSet<>(action.resolve(company, l.reference(), step.replacement()));
        replacements.removeIf(user -> empty(user)
                || user.equals(l.requester)
                || stage.members.containsKey(user)
                || !action.canReview(company, user));
        if (replacements.isEmpty()) throw denied();
        // 지정 거부권은 대체자에게 양도하지 않는다.
        stage.members.replaceAll((user, old) -> voted(l, stage, user)
                        || step.rejection() == Rejection.VETO && step.veto().contains(user)
                ? old
                : new Assignment(old.oid(), old.user(), old.sources(), old.assigned(), true));
        for (String user : replacements) {
            Set<Candidate> sources = new LinkedHashSet<>();
            if (step.quorum() == Quorum.GROUP) {
                for (Candidate group : step.candidates()) {
                    if (action.resolve(company, l.reference(), group).contains(user)) sources.add(group);
                }
                if (sources.isEmpty()) continue;
            }
            sources.add(step.replacement());
            stage.members.put(user, new Assignment(idGenerator.id(), user, Set.copyOf(sources), clock.millis(), false));
        }
        if (Collections.disjoint(replacements, stage.members.keySet())) throw denied();
        if (result(l, stage, action) != Status.PENDING) throw denied();
    }

    private void notifyDue(Action<?> action, String oid) {
        String company = scope(action);
        Ledger l = load(action, oid, true);
        if (!l.pendingSignal()) return;
        for (Audit audit : List.copyOf(l.history)) {
            if (!audit.event().type().startsWith("DUE_")
                    || l.history.stream()
                            .anyMatch(h -> Set.of("NOTIFIED", "NOTICE_SKIPPED")
                                            .contains(h.event().type())
                                    && audit.oid().equals(h.reference()))) continue;
            Stage stage = l.stages.stream()
                    .filter(s -> s.oid.equals(audit.reference()))
                    .findFirst()
                    .orElseThrow();
            if (stage != l.active()) {
                event(l, "NOTICE_SKIPPED", null, l.status.name(), l.status.name(), null, audit.oid());
                continue;
            }
            Deadline deadline = Deadline.valueOf(audit.event().type().substring(4));
            Set<String> recipients = new HashSet<>();
            if (deadline == Deadline.ESCALATE) {
                for (String manager : action.resolve(company, l.reference(), new Candidate(Kind.MANAGER, l.requester)))
                    if (!manager.equals(l.requester) && action.canReview(company, manager)) recipients.add(manager);
            } else {
                for (String user : stage.members.keySet())
                    if (eligible(action, company, l, stage, user) && !voted(l, stage, user)) recipients.add(user);
            }
            boolean deliver = !recipients.isEmpty();
            if (deliver) {
                Signal signal = new Signal(audit.oid(), l.oid, stage.number, deadline, Set.copyOf(recipients));
                if (noticeCenter.isPresent()) ApprovalNotices.deadline(noticeCenter.get(), company, signal);
                else action.notify(company, signal);
            }
            event(
                    l,
                    deliver ? "NOTIFIED" : "NOTICE_SKIPPED",
                    null,
                    l.status.name(),
                    l.status.name(),
                    null,
                    audit.oid());
        }
        save(l);
    }
}
