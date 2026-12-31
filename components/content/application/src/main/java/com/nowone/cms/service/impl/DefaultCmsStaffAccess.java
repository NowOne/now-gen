package com.nowone.cms.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.UserDivisionType;
import com.nowone.cm.constant.UserStatusType;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.cmm.util.CmsBoardPath;
import com.nowone.cms.persistence.CmsBoardRepository;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.inter.HrGroupInterService;
import com.nowone.hr.inter.HrUserInfoInterService;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class DefaultCmsStaffAccess implements CmsStaffAccess {
    private static final Rights DENIED = new Rights(false, false, false);
    private final CmsBoardRepository cmsBoardRepository;
    private final Optional<LoggedInfoService> loggedInfoService;
    private final Optional<CmAccessChecker> cmAccessChecker;
    private final Optional<HrUserInfoInterService> hrUserInfoInterService;
    private final Optional<HrGroupInterService> hrGroupInterService;

    public DefaultCmsStaffAccess(
            CmsBoardRepository cmsBoardRepository,
            Optional<LoggedInfoService> loggedInfoService,
            @Qualifier("cmAccessChecker") Optional<CmAccessChecker> cmAccessChecker,
            Optional<HrUserInfoInterService> hrUserInfoInterService,
            Optional<HrGroupInterService> hrGroupInterService) {
        this.cmsBoardRepository = cmsBoardRepository;
        this.loggedInfoService = loggedInfoService;
        this.cmAccessChecker = cmAccessChecker;
        this.hrUserInfoInterService = hrUserInfoInterService;
        this.hrGroupInterService = hrGroupInterService;
    }

    private static boolean present(String text) {
        return text != null && !text.isBlank();
    }

    private static boolean sameCompany(String company) {
        CmRequestContext context = CmScopedHelper.ctx();
        return context != null
                && present(context.getSchemaId())
                && present(context.getCompOid())
                && context.getCompOid().equals(company);
    }

    @Override
    public List<Department> departments() {
        return hrGroupInterService
                .map(groups -> groups.activeDepartments(null).stream()
                        .map(group -> new Department(group.getOid(), group.getGroupName()))
                        .toList())
                .orElseGet(List::of);
    }

    @Override
    public boolean isDepartment(String deptOid) {
        return present(deptOid)
                && hrGroupInterService
                        .map(groups -> groups.activeDepartments(deptOid).stream()
                                .anyMatch(dept -> deptOid.equals(dept.getOid())))
                        .orElse(false);
    }

    private record Decision(String actor, Rights rights) {}

    private static final Decision NONE = new Decision(null, DENIED);

    private Decision decide(String boardOid) {
        if (!present(boardOid)
                || loggedInfoService.isEmpty()
                || cmAccessChecker.isEmpty()
                || hrUserInfoInterService.isEmpty()
                || !loggedInfoService.get().isLogin()) return NONE;
        CmUserInfo actor = loggedInfoService.get().loginUser();
        if (actor == null
                || !present(actor.getOid())
                || !present(actor.getUserId())
                || !sameCompany(actor.getCompOid())) return NONE;
        String oid = actor.getOid();
        if (!cmAccessChecker.get().check(oid, "/staff/boards")) return NONE;
        CmsBoard.DTO board = cmsBoardRepository.get(boardOid);
        if (board == null
                || !boardOid.equals(board.getOid())
                || !CmConst.ItemStatus.ENABLED.equals(board.getItemStatus())
                || !CmsBoardPath.isStaff(board.getBoardType())
                || !configured(board.getWriteYn())
                || !configured(board.getCommentYn())
                || (present(board.getCompOid()) && !sameCompany(board.getCompOid()))) return NONE;
        // HR과 게시판은 요청 회사의 스키마를 사용한다. 로그인 당시의 부서·상태·역할을 재사용하지 않는다.
        HrUser.DTO user = hrUserInfoInterService.get().getForAuthentication(oid);
        if (user == null
                || !oid.equals(user.getOid())
                || !actor.getUserId().equals(user.getUserId())
                || !user.isUse()
                || !UserDivisionType.EMPLOYEE.isEquals(user.getDivision())
                || !UserStatusType.ACTIVE.isEquals(user.getUserStatus())
                || (present(user.getCompOid()) && !sameCompany(user.getCompOid()))) return NONE;
        if ("STAFF_DEPT".equals(board.getBoardType())) {
            String dept = board.getDeptOid();
            if (!isDepartment(dept)
                    || !hrGroupInterService
                            .orElseThrow()
                            .hasActiveMembership(oid, List.of(dept), System.currentTimeMillis())) return NONE;
        } else if (present(board.getDeptOid())) return NONE;
        return new Decision(
                oid,
                new Rights(true, CmConst.YES.equals(board.getWriteYn()), CmConst.YES.equals(board.getCommentYn())));
    }

    private static boolean configured(String flag) {
        return CmConst.YES.equals(flag) || CmConst.NO.equals(flag);
    }

    @Override
    public Rights rights(String boardOid) {
        try {
            return decide(boardOid).rights();
        } catch (RuntimeException unavailable) {
            // 조회 실패는 열람을 허용할 근거가 없다.
            return DENIED;
        }
    }

    @Override
    public String requireCreate(String boardOid, Item item) {
        Decision decision = decide(boardOid);
        if (item == null
                || !decision.rights().read()
                || !(item == Item.POST
                        ? decision.rights().write()
                        : decision.rights().comment())) throw new CmException(CmErrorCode.ACCESS_DENIED);
        return decision.actor();
    }

    @Override
    public String requireOwner(String boardOid, Item item, String storedAuthorOid) {
        String actor = requireCreate(boardOid, item);
        if (!actor.equals(storedAuthorOid)) throw new CmException(CmErrorCode.ACCESS_DENIED);
        return actor;
    }
}
