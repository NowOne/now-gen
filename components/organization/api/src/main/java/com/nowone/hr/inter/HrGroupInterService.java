package com.nowone.hr.inter;

import com.nowone.hr.cmm.dto.HrGroup;
import java.util.List;
import java.util.Map;

/**
 * 부서 Interface Service
 *
 */
public interface HrGroupInterService {

    /**
     * 모든 부서 목록
     * @return
     */
    List<HrGroup.DTO> listDept();

    /**
     * 모든 가상 그룹 목록
     * @return
     */
    List<HrGroup.DTO> listVuGroup();

    /**
     * 이름 목록
     * @param groupOids
     * @return
     */
    Map<String, String> listNames(List<String> groupOids);

    /**
     * AM 캐시 무효화 후보로 ENABLED 소속의 사용자 OID를 반환한다.
     * 종료·예약 기간이나 그룹 상태로 후보를 좁히지 않으며 현재 사용자 수 집계와 구분한다.
     *
     * @return
     */
    List<String> listGroupUser(List<String> groupOidList);

    /**
     * AM 캐시 무효화 후보로 ENABLED 소속의 사용자 OID를 반환한다.
     * 종료·예약 기간이나 그룹 상태로 후보를 좁히지 않으며 현재 사용자 수 집계와 구분한다.
     *
     * @return
     */
    List<String> listGroupUser(String groupOid);

    /** 권한에 사용하는 활성 부서를 캐시 없이 조회한다. oid가 null이면 현재 회사의 활성 부서 전체를 조회한다. */
    default List<HrGroup.DTO> activeDepartments(String oid) {
        return List.of();
    }

    /** 해당 시각에 활성 그룹에 유효한 소속이 있는지 확인한다. 기존 구현은 판정 근거가 없어 거절한다. */
    default boolean hasActiveMembership(String userOid, List<String> groupOids, long at) {
        return false;
    }
}
