/*
 * Copyright 2024 ⓒNowOne Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-09-04 17:19:08
 */

package com.nowone.cm.service;

import com.nowone.cm.dto.CmmTree;

public interface CmTreeService<D, ID> extends CmService<D, ID> {

    /**
     * fullPath 구분자   "/";
     * @return
     */
    default String getDelim() {
        return CmmTree.delim();
    }

    /**
     * 부모 변경이나 순서 변경
     * @param oid
     * @param parentOid
     * @param preOid
     * @return
     */
    D changeParentOrder(ID oid, ID parentOid, ID preOid);

    /**
     * 사용여부를 변경한다 ( useYn = 'N' 자식도 모두 'N'으로 변경 )
     * (useYn= 'Y'로 변경시 부모에 'N' 있으면 변경 안됨)
     * @param oid
     * @param useYn
     * @return
     */
    D changeUseYn(ID oid, String useYn);

    /**
     * 자식의 모든 group path를 변경시킨다.
     * @param parentOid
     * @param depthOffset 변경된 depth 차이 (new - old)
     */
    void updateChildrenPath(ID parentOid, Integer depthOffset);
}
