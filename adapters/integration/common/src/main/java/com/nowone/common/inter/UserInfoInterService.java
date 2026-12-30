package com.nowone.common.inter;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.hr.cmm.dto.HrUser;
import java.util.Map;

/**
 * 사용자 상세 정보 서비스
 * Resource(name="${bean.user.info.service:defaultUserInfoService}")
 *
 * @author nowone
 *
 */
public interface UserInfoInterService {

    CmUserInfo add(HrUser.DTO dto);

    /**
     * 사용자 상세 정보를 가져온다.
     *
     * @param oid
     * @return
     */
    CmUserInfo get(String oid);

    CmUserInfo get(String oid, boolean isAdmin);

    /**
     * 사용자 상세 정보를 가져온다.
     *
     * @param userId
     * @return
     */
    CmUserInfo getById(String userId);

    CmUserInfo getById(String userId, boolean isAdmin);

    /**
     * map 형식으로 변경
     * @param userInfo
     * @return
     */
    Map<String, Object> toMap(CmUserInfo userInfo);
}
