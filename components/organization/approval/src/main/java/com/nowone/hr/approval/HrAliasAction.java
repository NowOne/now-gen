package com.nowone.hr.approval;

import com.nowone.approval.inter.ApprovalPlan;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.cm.constant.UserStatusType;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.HrProfileService;
import jakarta.persistence.EntityManager;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class HrAliasAction implements AliasReview {
    private final Environment environment;
    private final HrUserRepository hrUserRepository;
    private final HrProfileService hrProfileService;
    private final CmAccessChecker cmAccessChecker;
    private final AliasGrant aliasGrant;
    private final EntityManager entityManager;

    public HrAliasAction(
            Environment environment,
            HrUserRepository hrUserRepository,
            HrProfileService hrProfileService,
            @Qualifier("defaultAmAccessChecker") CmAccessChecker cmAccessChecker,
            AliasGrant aliasGrant,
            EntityManager entityManager) {
        this.environment = environment;
        this.hrUserRepository = hrUserRepository;
        this.hrProfileService = hrProfileService;
        this.cmAccessChecker = cmAccessChecker;
        this.aliasGrant = aliasGrant;
        this.entityManager = entityManager;
    }

    private static CmException denied() {
        return new CmException(CmErrorCode.ACCESS_DENIED);
    }

    private String setting(String company, String field) {
        return environment.getProperty("ssx.profile." + company + ".userAlias." + field);
    }

    @Override
    public String name() {
        return "HR.PROFILE.CHANGE";
    }

    @Override
    public void checkScope(String company, String schema) {
        if (!schema.equals(setting(company, "schema"))
                || !environment.getProperty("ssx.profile." + company + ".userAlias.approval", Boolean.class, false))
            throw denied();
    }

    private boolean active(HrUser.DTO user, String company) {
        return user != null
                && UserStatusType.ACTIVE.isEquals(user.getUserStatus())
                && (user.getCompOid() == null || company.equals(user.getCompOid()));
    }

    private HrUser.DTO original(String company, String oid, String userId, String alias) {
        String access = setting(company, "access");
        if ((access != null && !"BOTH".equals(access) && !"SELF".equals(access))
                || alias == null
                || alias.isBlank()
                || alias.length() > 200) throw denied();
        HrUser.DTO user = hrUserRepository.getForUpdate(oid);
        if (!active(user, company)
                || !user.getUserId().equals(userId)
                || user.getUpdateTime() == null
                || alias.equals(user.getUserAlias())) throw denied();
        return user;
    }

    @Override
    public ApprovalPlan defaults(String company) {
        String reviewer = setting(company, "reviewer");
        if (reviewer == null || reviewer.isBlank()) throw denied();
        return ApprovalPlan.single(reviewer);
    }

    @Override
    public Preview preview(CmUserInfo actor, Reference request) {
        return new Preview("프로필 별칭 변경", null, null);
    }

    @Override
    public Preview detailPreview(CmUserInfo actor, Reference request) {
        return new Preview("프로필 별칭 변경", proposal(request.oid()).proposedValue, null);
    }

    @Override
    public boolean readable(CmUserInfo actor, Reference request) {
        return active(hrUserRepository.get(actor.getOid(), false), actor.getCompOid());
    }

    @Override
    public Subject prepare(CmUserInfo actor, String oid, String input) {
        HrUser.DTO user = original(actor.getCompOid(), actor.getOid(), actor.getUserId(), input);
        entityManager.persist(new HrProfileChangeEntity(
                oid, user.getOid(), user.getUserId(), user.getUpdateTime(), "userAlias", input));
        return new Subject(user.getOid(), user.getUpdateTime().toString(), setting(actor.getCompOid(), "reviewer"));
    }

    private HrProfileChangeEntity proposal(String oid) {
        HrProfileChangeEntity proposal = entityManager.find(HrProfileChangeEntity.class, oid);
        if (proposal == null || !"userAlias".equals(proposal.fieldName)) throw denied();
        return proposal;
    }

    @Override
    public Details details(com.nowone.approval.inter.ApprovalService.Receipt receipt) {
        HrProfileChangeEntity proposal = proposal(receipt.oid());
        return new Details(
                receipt.oid(), receipt.status(), receipt.version(), proposal.userOid, proposal.proposedValue);
    }

    @Override
    public boolean matches(String oid, String input) {
        return proposal(oid).proposedValue.equals(input);
    }

    @Override
    public boolean canReview(String company, String reviewer) {
        String candidates = setting(company, "reviewers");
        boolean allowed = reviewer.equals(setting(company, "reviewer"))
                || candidates != null
                        && Arrays.stream(candidates.split(","))
                                .map(String::trim)
                                .anyMatch(reviewer::equals);
        return allowed
                && cmAccessChecker.check(reviewer, "/adm/hr-dept-user")
                && active(hrUserRepository.get(reviewer, false), company);
    }

    @Override
    public void apply(String company, String requester, String oid, Subject subject) {
        HrProfileChangeEntity proposal = proposal(oid);
        if (proposal.applied()
                || !proposal.userOid.equals(requester)
                || !requester.equals(subject.target())
                || !Long.toString(proposal.baseTime).equals(subject.version())) throw denied();
        HrUser.DTO user = original(company, requester, proposal.userId, proposal.proposedValue);
        if (user.getUpdateTime() != proposal.baseTime) throw denied();
        CmUserInfo actor = CmUserInfo.builder()
                .compOid(company)
                .oid(requester)
                .userId(proposal.userId)
                .build();
        HrUser.DTO change = HrUser.DTO
                .builder()
                .oid(requester)
                .updateTime(proposal.baseTime)
                .userAlias(proposal.proposedValue)
                .build();
        aliasGrant.apply(company, proposal, () -> hrProfileService.change(actor, change, false));
        proposal.markApplied();
    }
}
