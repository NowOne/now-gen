/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:45:55
 */

package com.nowone.am.service;

import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.am.cmm.dto.AmResource;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.service.CmTreeService;
import java.util.List;

/**
 * Interface
 * @Resource(name="${bean.am.resource.service:defaultAmResourceService}")
 */
public interface AmResourceService extends CmTreeService<AmResource.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    AmResource.DTO getByResId(String clientOid, String resId);

    // resUrl로 리소스 조회
    AmResource.DTO getByResUrl(String clientOid, String resUrl);

    /**
     * 퍼미션 추가
     * @param oid
     * @param permList
     * @return
     */
    AmResource.DTO addPermList(String oid, List<String> permList);

    /**
     * 퍼미션 삭제
     * @param oid
     * @param permOid
     * @return
     */
    AmResource.DTO removePerm(String oid, String permOid);

    /**
     * 퍼미션 목록
     * @param oid
     * @param searchParam
     * @return
     */
    List<AmPermHashList.DTO> listPerms(String oid, SearchParam searchParam);

    /**
     * 퍼미션 목록으로  메뉴 리소스 가져오기
     *
     * @param perms
     * @return
     */
    List<AmResource.DTO> listMenuByPerms(List<String> perms);

    /**
     * 퍼미션 및 client 로 리소스 목록 가져오기
     *
     * @param clientOid
     * @param perms
     * @return
     */
    List<AmResource.DTO> listMenuByPerms(String clientOid, List<String> perms);
}
