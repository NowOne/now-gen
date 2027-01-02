package com.nowone.hr.service.impl;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.cmm.dto.HrUserMeta;
import java.util.Optional;
import java.util.Set;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** 회사별 서버 설정으로 정의한다. 기존 메타 저장소와 원래 업무의 접근 검사를 그대로 사용한다. */
@Component
public class HrFields {
    private static final Set<String> STANDARD =
            Set.of(HrConst.UserMeta.PERSON_OID, HrConst.UserMeta.PLANNED_DEPT, HrConst.UserMeta.MANAGEMENT_DEPT);
    private final Environment environment;
    private final Optional<LoggedInfoService> login;

    public HrFields(Environment environment, Optional<LoggedInfoService> login) {
        this.environment = environment;
        this.login = login;
    }

    public record Workplace(String office) {}

    private static CmException denied() {
        return new CmException(CmErrorCode.ACCESS_DENIED);
    }

    private String prefix(String model, String key) {
        CmRequestContext ctx = CmScopedHelper.ctx();
        CmUserInfo actor = login.map(LoggedInfoService::loginUser).orElseThrow(HrFields::denied);
        if (actor.getOid() == null
                || actor.getOid().isBlank()
                || ctx == null
                || ctx.getCompOid() == null
                || !ctx.getCompOid().matches("[a-zA-Z0-9_-]+")
                || !ctx.getCompOid().equals(actor.getCompOid())
                || ctx.getSchemaId().isBlank()
                || !key.matches("X_[A-Z][A-Z0-9_]{0,17}")) throw denied();
        String base = "ssx.fields." + ctx.getCompOid() + ".";
        if (!actor.isAdminYn() && !actor.getOid().equals(environment.getProperty(base + "administrator")))
            throw denied();
        if (!ctx.getSchemaId().equals(environment.getProperty(base + "schema"))) throw denied();
        return base + model + "." + key + ".";
    }

    void check(String model, String oldKey, String key, String value) {
        if (key == null) key = oldKey;
        if (oldKey != null && !oldKey.equals(key) && (oldKey.startsWith("X_") || key.startsWith("X_"))) throw denied();
        if (oldKey != null && oldKey.equals(key) && !key.startsWith("X_")) return;
        if (key == null || "COMMON".equals(key) || ("user".equals(model) && STANDARD.contains(key))) return;
        String type = environment.getProperty(prefix(model, key) + "type");
        if (value == null
                || value.isBlank()
                || value.length() > 4000
                || !("TEXT".equals(type)
                        || "INTEGER".equals(type) && value.matches("-?[0-9]{1,18}")
                        || "BOOLEAN".equals(type) && ("true".equals(value) || "false".equals(value)))) throw denied();
    }

    private Workplace workplace(String model, String key, String value) {
        if (!"X_OFFICE".equals(key)) throw denied();
        check(model, null, key, value);
        String property = prefix(model, key);
        if (!"TEXT".equals(environment.getProperty(property + "type"))
                || !environment.getProperty(property + "reviewed", Boolean.class, false)) throw denied();
        return new Workplace(value);
    }

    /** 기존 권한으로 조회한 사용자 메타의 검토된 값을 정적 모델로 해석한다. */
    public Workplace workplace(HrUserMeta.DTO row) {
        return workplace("user", row.getMetaType(), row.getMetaValue());
    }

    /** 그룹도 동일한 정적 계약을 사용하고 원본과 이력을 유지한다. */
    public Workplace workplace(HrGroupMeta.DTO row) {
        return workplace("group", row.getMetaType(), row.getMetaValue());
    }
}
