package com.nowone.hr.approval;

import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.hr.service.HrFieldDefinitions;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** 신청 시점과 반영 시점에 동일한 원본과 허용 범위를 요구한다. */
@Component
public class HrFieldAction implements Action<HrFieldAction.Change>, HrFieldDefinitions {
    public record Change(String model, String key, long version, String type) {}

    private record State(long version, String type) {}

    private final Environment env;
    private final EntityManager em;
    private final CmAccessChecker access;

    public HrFieldAction(
            Environment env, EntityManager em, @Qualifier("defaultAmAccessChecker") CmAccessChecker access) {
        this.env = env;
        this.em = em;
        this.access = access;
    }

    private static CmException denied() {
        return new CmException(CmErrorCode.ACCESS_DENIED);
    }

    private String setting(String company, String key) {
        return env.getProperty("ssx.fields." + company + "." + key);
    }

    @Override
    public String name() {
        return "HR.FIELD.CHANGE";
    }

    @Override
    public void checkScope(String company, String schema) {
        if (schema == null || schema.isBlank() || !schema.equals(setting(company, "schema"))) throw denied();
    }

    private State state(String company, String field) {
        if (!field.matches("(user|group)\\.X_[A-Z][A-Z0-9_]{0,17}")
                || !"true".equals(setting(company, field + ".managed"))) throw denied();
        List<HrFieldChangeEntity> versions = em.createQuery(
                        "select c from HrFieldChangeEntity c where c.fieldKey=:field and c.appliedVersion is not null order by c.appliedVersion desc",
                        HrFieldChangeEntity.class)
                .setParameter("field", field)
                .setMaxResults(1)
                .getResultList();
        if (!versions.isEmpty()) return new State(versions.getFirst().appliedVersion, versions.getFirst().nextType);
        String type = setting(company, field + ".type");
        return new State(0, type == null ? "ABSENT" : type);
    }

    @Override
    public String type(String model, String key) {
        if (CmScopedHelper.ctx() == null) throw denied();
        String company = CmScopedHelper.ctx().getCompOid();
        checkScope(company, CmScopedHelper.ctx().getSchemaId());
        return state(company, model + "." + key).type();
    }

    private long inspect(String field, String next) {
        String query = field.startsWith("user.")
                ? "select m.metaValue from HrUserMetaEntity m where m.metaType=:key"
                : "select m.metaValue from HrGroupMetaEntity m where m.metaType=:key";
        try (Stream<String> values = em.createQuery(query, String.class)
                .setParameter("key", field.substring(field.indexOf('.') + 1))
                .getResultStream()) {
            return values.mapToLong(value -> {
                        if (!"DELETED".equals(next) && !HrFieldDefinitions.accepts(next, value)) throw denied();
                        return 1;
                    })
                    .sum();
        }
    }

    private boolean authorized(String company, String role, String user) {
        return user != null && user.equals(setting(company, role)) && access.check(user, "/adm/hr-dept-user");
    }

    @Override
    public boolean canReview(String company, String reviewer) {
        return authorized(company, "reviewer", reviewer) && !reviewer.equals(setting(company, "administrator"));
    }

    @Override
    public boolean mayRequest(String company, Reference request) {
        return authorized(company, "administrator", request.requester());
    }

    @Override
    public Subject prepare(CmUserInfo actor, String oid, Change input) {
        String company = actor.getCompOid();
        if (!authorized(company, "administrator", actor.getOid())
                || input == null
                || input.type() == null
                || !Set.of("TEXT", "INTEGER", "BOOLEAN", "DELETED").contains(input.type())) throw denied();
        String field = input.model() + "." + input.key();
        State base = state(company, field);
        if (base.version() != input.version()
                || base.type().equals(input.type())
                || ("ABSENT".equals(base.type()) && "DELETED".equals(input.type()))) throw denied();
        HrFieldChangeEntity change = new HrFieldChangeEntity();
        change.oid = oid;
        change.fieldKey = field;
        change.baseType = base.type();
        change.baseVersion = base.version();
        change.nextType = input.type();
        change.rowCount = inspect(field, input.type());
        em.persist(change);
        return new Subject(field, Long.toString(base.version()), setting(company, "reviewer"));
    }

    private HrFieldChangeEntity proposal(String oid) {
        HrFieldChangeEntity change = em.find(HrFieldChangeEntity.class, oid);
        if (change == null) throw denied();
        return change;
    }

    @Override
    public boolean matches(String oid, Change input) {
        HrFieldChangeEntity row = proposal(oid);
        return input != null
                && row.fieldKey.equals(input.model() + "." + input.key())
                && row.baseVersion == input.version()
                && row.nextType.equals(input.type());
    }

    @Override
    public Preview preview(CmUserInfo actor, Reference request) {
        HrFieldChangeEntity row = proposal(request.oid());
        String operation = "DELETED".equals(row.nextType)
                ? "삭제"
                : Set.of("ABSENT", "DELETED").contains(row.baseType) ? "추가" : "유형 변경";
        String impact = switch (operation) {
            case "추가" -> "폼 입력과 검색 조건 추가 · 새 이력 시작";
            case "삭제" -> "폼 입력 중지 · 기존 검색 조건과 이력 보존";
            default -> "폼 검증 및 검색 조건의 유형 재검토 · 기존 이력 보존";
        };
        return new Preview(
                "필드 " + operation + " · " + row.fieldKey,
                "버전 " + row.baseVersion + " · " + row.baseType + " → " + row.nextType + " · 저장값 " + row.rowCount
                        + "건 · " + impact,
                null);
    }

    @Override
    public boolean current(String company, Reference request) {
        HrFieldChangeEntity row = proposal(request.oid());
        return mayRequest(company, request)
                && canReview(company, request.subject().reviewer())
                && row.appliedVersion == null
                && row.fieldKey.equals(request.subject().target())
                && Long.toString(row.baseVersion).equals(request.subject().version())
                && state(company, row.fieldKey).equals(new State(row.baseVersion, row.baseType))
                && inspect(row.fieldKey, row.nextType) == row.rowCount;
    }

    @Override
    public void apply(String company, String requester, String oid, Subject subject) {
        if (!current(company, new Reference(oid, requester, subject))) throw denied();
        HrFieldChangeEntity row = proposal(oid);
        row.appliedVersion = row.baseVersion + 1;
    }
}
