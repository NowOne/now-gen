package com.nowone.hr.inter;

import com.nowone.hr.cmm.dto.HrUser;
import java.util.List;
import java.util.Map;

/**
 * 사용자 정보 Interface Service
 *
 */
public interface HrUserInfoInterService {

    /**
     * oid를 이용한 사용자 정보
     * @param oid
     * @return
     */
    HrUser.DTO get(String oid);

    HrUser.DTO get(String oid, boolean isOrigin);

    /** 인증 시 계정 OID에 연결된 HR 사용자 상태를 캐시를 거치지 않고 조회한다. */
    HrUser.DTO getForAuthentication(String oid);

    /**
     * userId를 이용한 사용자 정보
     * @param userId
     * @return
     */
    HrUser.DTO getByUserId(String userId);

    HrUser.DTO getByUserId(String userId, boolean isOrigin);

    HrUser.DTO add(HrUser.DTO dto);

    /** 승인된 재사용 처리에서 퇴직 사용자의 기존 OID를 유지하고 이미 사용한 ID를 감사 필드에 기록한다. */
    void releaseRetiredUserId(String oid, String expectedId, String archivedId);

    /**
     * 이름목록
     * @param userOids
     * @return
     */
    Map<String, String> listNames(List<String> userOids);
}
