package com.nowone.web.mvc.spring.config;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.CmClientRoutes;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.inter.CtInterService;
import com.nowone.ct.inter.CtModelInterService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.util.UrlPathHelper;

final class RequestClientResolver implements CmClientResolver {
    private final ClientRules.Condition admission;
    private final String defaultOid;
    private final CmClientRoutes cmClientRoutes;
    private final CtModelInterService ctModelInterService;
    private final CtInterService ctInterService;

    RequestClientResolver(
            String defaultOid,
            CmClientRoutes cmClientRoutes,
            CtModelInterService ctModelInterService,
            CtInterService ctInterService) {
        this(
                defaultOid,
                cmClientRoutes,
                ctModelInterService,
                ctInterService,
                (client, user) -> user != null && !user.isBlank());
    }

    RequestClientResolver(
            String defaultOid,
            CmClientRoutes cmClientRoutes,
            CtModelInterService ctModelInterService,
            CtInterService ctInterService,
            ClientRules.Condition admission) {
        this.admission = admission;
        this.defaultOid = defaultOid;
        this.cmClientRoutes = cmClientRoutes;
        this.ctModelInterService = ctModelInterService;
        this.ctInterService = ctInterService;
    }

    @Override
    public String resolve(String userOid, String explicitOid) {
        try {
            String oid = select(explicitOid);
            if (oid == null || oid.isBlank()) {
                return null;
            }
            CtClient.DTO client = ctModelInterService.getClient(oid);
            if (client == null || !client.isUse()) {
                return null;
            }
            long now = System.currentTimeMillis();
            Long start = client.getStartTime();
            Long end = client.getEndTime();
            if ((start != null && start > now) || (end != null && end > 0 && end < now)) {
                return null;
            }
            if (client.isCheckUser()
                    && (userOid == null || userOid.isBlank() || !ctInterService.isExistUser(oid, userOid))) {
                return null;
            }
            return admission.allows(oid, userOid) ? oid : null;
        } catch (CmException denied) {
            // CT는 미등록 Client와 허용되지 않은 사용자를 업무 예외로 알린다.
            return null;
        }
    }

    private String select(String explicitOid) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
            String selected = cmClientRoutes.select(request.getServerName(), path, explicitOid);
            return selected == null ? defaultOid : selected;
        }
        return explicitOid == null ? defaultOid : explicitOid;
    }
}
