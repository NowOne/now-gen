package com.nowone.hr.service;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.hr.cmm.dto.HrUser;
import java.util.List;

/** 사용자 세션의 본인 변경과 권한 검사를 통과한 인사 관리 요청을 구분한다. */
public interface HrProfileService {
    record View(
            String userName,
            String userLocale,
            String userAlias,
            String userPicture,
            String userEmail,
            String handPhone,
            List<String> editable,
            List<String> required,
            boolean verification,
            boolean aliasApproval) {}

    /** 현재 계정에 연결한 인사 정보 중 표시 가능한 값과 수정 허용 항목만 읽는다. */
    View current(CmUserInfo actor);

    /** 관리자 여부는 인가를 통과한 서버 진입점에서 지정한다. */
    HrUser.DTO change(CmUserInfo actor, HrUser.DTO input, boolean administrator);

    /** 유효한 본인 인증 요청을 소진하고 같은 트랜잭션에서 해당 연락처만 교체한다. */
    HrUser.DTO confirm(CmUserInfo actor, HrContactPolicy.Channel channel, String value, String reference, String code);
}
