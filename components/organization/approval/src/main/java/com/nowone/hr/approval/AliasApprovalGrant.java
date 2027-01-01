package com.nowone.hr.approval;

import org.springframework.stereotype.Component;

/** 승인된 변경안을 반영하는 동기 호출 범위에서만 기존 프로필 저장 검사를 통과시킨다. */
@Component
public class AliasApprovalGrant implements AliasGrant {
    private record Grant(String company, HrProfileChangeEntity proposal) {}

    private final ScopedValue<Grant> current = ScopedValue.newInstance();

    @Override
    public void apply(String company, HrProfileChangeEntity proposal, Runnable change) {
        ScopedValue.where(current, new Grant(company, proposal)).run(change);
    }

    @Override
    public boolean approved(String company, String actor, String target, String field, String value) {
        if (!current.isBound()) return false;
        Grant grant = current.get();
        HrProfileChangeEntity proposal = grant.proposal();
        return grant.company().equals(company)
                && proposal.userOid.equals(actor)
                && proposal.userOid.equals(target)
                && !proposal.applied()
                && proposal.fieldName.equals(field)
                && "userAlias".equals(field)
                && proposal.proposedValue.equals(value);
    }
}
