package com.nowone.am.inter.impl;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.inter.AmAccessRestriction;
import com.nowone.am.inter.AmModelInterService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmResourceService;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.util.StringCheck;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 사용자가 특정 Path 에 접근 가능여부
 */
@Service("defaultAmAccessChecker")
public class DefaultAmAccessChecker implements CmAccessChecker {

    protected final AmModelInterService amModelInterService;

    protected final AmResourceService amResourceService;

    protected final AmPermHashService amPermHashService;

    private final CmClientResolver cmClientResolver;
    private final List<AmAccessRestriction> restrictions;

    public DefaultAmAccessChecker(
            AmModelInterService amModelInterService,
            AmResourceService amResourceService,
            AmPermHashService amPermHashService,
            CmClientResolver cmClientResolver) {
        this(amModelInterService, amResourceService, amPermHashService, cmClientResolver, List.of());
    }

    @Autowired
    public DefaultAmAccessChecker(
            AmModelInterService amModelInterService,
            AmResourceService amResourceService,
            AmPermHashService amPermHashService,
            CmClientResolver cmClientResolver,
            List<AmAccessRestriction> restrictions) {
        this.restrictions = List.copyOf(restrictions);

        this.amModelInterService = amModelInterService;
        this.amResourceService = amResourceService;
        this.amPermHashService = amPermHashService;

        this.cmClientResolver = cmClientResolver;
    }

    @Override
    public boolean check(String userOid, String requestPath) {
        if (StringCheck.isEmpty(userOid) || StringCheck.isEmpty(requestPath)) {
            return false;
        }

        if (restrictions.stream().anyMatch(rule -> rule.denies(userOid, requestPath))) return false;
        String clientOid = cmClientResolver.resolve(userOid, null);
        if (clientOid == null) {
            return false;
        }
        AmResource.DTO resource = amResourceService.getByResUrl(clientOid, requestPath);
        if (resource == null) {
            // 클라이언트에 등록되지 않은 리소스는 접근을 거부한다.
            return false;
        }

        if (!CmConst.ItemStatus.ENABLED.equals(resource.getItemStatus())) {
            return false;
        }

        String permHashOid = resource.getPermHashOid();
        if (StringCheck.isEmpty(permHashOid, true)) {
            return false;
        }

        List<String> userPerms = amModelInterService.listPerms(userOid);
        if (userPerms == null || userPerms.isEmpty()) {
            return false;
        }

        List<String> resourcePerms = amPermHashService.listPerms(permHashOid);
        if (resourcePerms == null || resourcePerms.isEmpty()) {
            return false;
        }

        for (String perm : userPerms) {
            if (resourcePerms.contains(perm)) {
                return true;
            }
        }

        return false;
    }
}
