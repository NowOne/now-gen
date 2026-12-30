/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-09 10:48:32
 */

package com.nowone.am.service;

import com.nowone.am.cmm.dto.AmEntityHash;
import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.service.CmService;
import java.util.List;

/**
 * AmEntityHashService
 *
 */
public interface AmEntityHashService extends CmService<AmEntityHash.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    AmEntityHash.DTO save(AmEntityHash.DTO dto);

    /**
     * 전체 퍼미션 목록을 이용하여 저장
     * @param dto
     * @param permList
     * @return
     */
    AmEntityHash.DTO savePermList(AmEntityHash.DTO dto, List<String> permList);

    /**
     * 퍼미션 삭제
     * @param dto
     * @param permOid
     * @return
     */
    AmEntityHash.DTO removePerm(AmEntityHash.DTO dto, String permOid);

    /*
     * 퍼미션 목록
     * @param oid
     * @param searchParam
     * @return
     */
    List<AmPermHashList.DTO> listPerms(String oid, SearchParam searchParam);
}
