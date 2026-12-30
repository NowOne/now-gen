package com.nowone.web.notice;

import com.nowone.cm.constant.UserStatusType;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.service.NoticeAudience;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.hr.service.HrUserService;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** 인사 기준 수신 대상. 업무 객체 권한이 필요한 솔루션은 NoticeAudience를 추가로 제한한다. */
@Service
@Profile("notice-jdbc")
public class HrNoticeAudience implements NoticeAudience {
    private final HrUserService hrUserService;
    private final HrGroupService hrGroupService;
    private final HrGroupUserService hrGroupUserService;

    public HrNoticeAudience(
            HrUserService hrUserService, HrGroupService hrGroupService, HrGroupUserService hrGroupUserService) {
        this.hrUserService = hrUserService;
        this.hrGroupService = hrGroupService;
        this.hrGroupUserService = hrGroupUserService;
    }

    @Override
    public boolean eligible(String company, String recipient, String eventId) {
        if (!matchesContext(company)) return false;
        HrUser.DTO user = hrUserService.get(recipient);
        return active(company, user) && recipient.equals(user.getOid());
    }

    private static boolean matchesContext(String company) {
        var context = CmScopedHelper.ctx();
        return company != null && !company.isBlank() && (context == null || company.equals(context.getCompOid()));
    }

    /** 스키마별 HR 테이블에서는 회사 열이 없으므로 바인딩한 회사가 일치할 때만 행을 인정한다. */
    private static boolean sameCompany(String company, String rowCompany) {
        return rowCompany == null || rowCompany.isBlank()
                ? CmScopedHelper.ctx() != null && matchesContext(company)
                : company.equals(rowCompany);
    }

    private static boolean active(String company, HrUser.DTO user) {
        return user != null
                && user.isUse()
                && sameCompany(company, user.getCompOid())
                && UserStatusType.ACTIVE.isEquals(user.getUserStatus());
    }

    @Override
    public Set<String> resolve(
            String company, Collection<String> users, Collection<String> groups, boolean includeCompany) {
        if (!matchesContext(company)) return Set.of();
        Set<String> recipients = new LinkedHashSet<>(users);
        long now = System.currentTimeMillis();
        for (String groupId : new LinkedHashSet<>(groups)) {
            HrGroup.DTO group = hrGroupService.get(groupId);
            if (group == null || !group.isUse() || !sameCompany(company, group.getCompOid())) continue;
            SearchParam members = SearchParam.builder()
                    .isAll(true)
                    .addColumn("groupOid", groupId)
                    .build();
            for (HrGroupUser.DTO member : hrGroupUserService.list(members)) {
                if (member.isUse()
                        && groupId.equals(member.getGroupOid())
                        && member.getStartTime() != null
                        && member.getStartTime() <= now
                        && (member.getEndTime() == null || member.getEndTime() > now)) {
                    recipients.add(member.getUserOid());
                }
            }
        }
        recipients.removeIf(id -> id == null || !eligible(company, id, ""));
        if (includeCompany) {
            SearchParam query = SearchParam.builder().isAll(true).build();
            for (HrUser.DTO user : hrUserService.list(query)) {
                if (active(company, user)) recipients.add(user.getOid());
            }
        }
        return Set.copyOf(recipients);
    }
}
