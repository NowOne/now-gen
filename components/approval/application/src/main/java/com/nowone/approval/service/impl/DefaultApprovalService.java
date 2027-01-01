package com.nowone.approval.service.impl;

import com.nowone.approval.inter.ApprovalService;
import com.nowone.approval.persistence.ApprovalRepository;
import com.nowone.approval.persistence.ApprovalRepository.Entry;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DefaultApprovalService implements ApprovalService {
    private final ApprovalRepository approvalRepository;
    private final LoggedInfoService loggedInfoService;
    private final IdGenerator idGenerator;

    public DefaultApprovalService(
            ApprovalRepository approvalRepository,
            @Qualifier("securityLoggedInfoService") LoggedInfoService loggedInfoService,
            IdGenerator idGenerator) {
        this.approvalRepository = approvalRepository;
        this.loggedInfoService = loggedInfoService;
        this.idGenerator = idGenerator;
    }

    private static CmException denied() {
        return new CmException(CmErrorCode.ACCESS_DENIED);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static void checkKey(String key) {
        if (key == null || !key.matches("[a-zA-Z0-9_-]{1,64}")) throw denied();
    }

    private CmUserInfo actor(Action<?> action) {
        CmRequestContext ctx = CmScopedHelper.ctx();
        CmUserInfo actor = loggedInfoService.loginUser();
        if (ctx == null
                || actor == null
                || blank(actor.getOid())
                || blank(actor.getCompOid())
                || !actor.getCompOid().equals(ctx.getCompOid())
                || CmConst.Tenant.isNoSchema(ctx.getSchemaId())) throw denied();
        action.checkScope(actor.getCompOid(), ctx.getSchemaId());
        approvalRepository.requireSchema(ctx.getSchemaId());
        return actor;
    }

    @Override
    public <T> Receipt request(Action<T> action, String key, T input) {
        CmUserInfo actor = actor(action);
        checkKey(key);
        String company = actor.getCompOid();
        Entry previous =
                approvalRepository.previous(action.name(), actor.getOid(), key).orElse(null);
        if (previous != null) {
            if (!action.matches(previous.oid(), input)) throw denied();
            return previous.receipt();
        }
        String oid = idGenerator.id();
        Subject subject = action.prepare(actor, oid, input);
        if (blank(subject.reviewer())
                || actor.getOid().equals(subject.reviewer())
                || !action.canReview(company, subject.reviewer())) throw denied();
        Entry entry = new Entry(oid, action.name(), actor.getOid(), key, subject, null, Status.PENDING, 0);
        approvalRepository.add(entry);
        return entry.receipt();
    }

    private Entry authorized(CmUserInfo actor, Action<?> action, String oid, boolean decide) {
        Entry entry = approvalRepository.get(action.name(), oid, decide).orElseThrow(DefaultApprovalService::denied);
        if (actor.getOid().equals(entry.requester())) {
            if (decide) throw denied();
        } else if (!actor.getOid().equals(entry.subject().reviewer())
                || !action.canReview(actor.getCompOid(), actor.getOid())) throw denied();
        return entry;
    }

    @Override
    @Transactional(readOnly = true)
    public Receipt get(Action<?> action, String oid) {
        return authorized(actor(action), action, oid, false).receipt();
    }

    @Override
    public Receipt decide(Action<?> action, String oid, Decision decision) {
        CmUserInfo actor = actor(action);
        Entry current = authorized(actor, action, oid, true);
        checkKey(decision.key());
        if (current.decision() != null) {
            if (decision.equals(current.decision())) return current.receipt();
            throw denied();
        }
        if (decision.version() != current.receipt().version()
                || (decision.status() != Status.APPROVED && decision.status() != Status.REJECTED)
                || (decision.status() == Status.REJECTED && blank(decision.reason()))
                || (decision.reason() != null && decision.reason().length() > 500)) throw denied();
        approvalRepository.finish(oid, actor.getOid(), decision);
        if (decision.status() == Status.APPROVED) {
            action.apply(actor.getCompOid(), current.requester(), oid, current.subject());
            approvalRepository.applied(oid, actor.getOid());
        }
        return new Receipt(oid, decision.status(), current.version() + 1);
    }
}
