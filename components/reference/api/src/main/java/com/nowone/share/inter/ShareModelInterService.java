package com.nowone.share.inter;

import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.cmm.dto.ShareIpFilter;
import java.util.List;
import java.util.Map;

/**
 * 공통
 * Resource(name="${bean.share.model.service:defaultShareModelService}")
 */
public interface ShareModelInterService {

    /**
     *  설정
     *
     * @return
     */
    Map<String, String> getConfig();

    /**
     * code를 Map형식으로 가져온다.
     *
     * @param codeType
     * @return
     */
    Map<String, String> getCodeMap(String codeType);

    /**
     * 이름 목록
     *
     * @param oidList
     * @return
     */
    Map<String, String> listCodeNames(List<String> oidList);

    /**
     * oid 목록 기준 ShareCode DTO Map을 가져온다.
     * 다른 프로젝트 서비스에서 ShareCode 원본 DTO가 필요할 때 사용한다.
     *
     * @param oidList
     * @return
     */
    Map<String, ShareCode.DTO> listShareCode(List<String> oidList);

    /**
     * common 타입과 연결된 IP 정보를 가져온다.
     *
     * @return
     */
    List<ShareIpFilter.DTO> listCommonIpFilter();

    /**
     * entity oid 와 타입과 연결된 IP 정보를 가져온다.
     *
     * @param entityType
     * @param entityOid
     * @return
     */
    List<ShareIpFilter.DTO> listIpFilter(String entityType, String entityOid);
}
