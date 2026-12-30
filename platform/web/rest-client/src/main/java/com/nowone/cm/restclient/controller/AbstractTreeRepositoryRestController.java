/*
 * Copyright 2024 ⓒNowOne Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-09-04 17:19:08
 */

package com.nowone.cm.restclient.controller;

import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.dto.CmmTree;
import com.nowone.cm.persistence.CmTreeRepository;

public abstract class AbstractTreeRepositoryRestController<D extends CmmTree.DTO, I extends CmmTree.Input>
        extends AbstractRepositoryRestController<D, I, String> {

    protected CmTreeRepository<D, String> getCmTreeRepository() {
        return (CmTreeRepository<D, String>) getCmRepository();
    }

    protected CmmDTO.Response<Integer> plusSiblingSortOrder(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            I input = request.getData();

            String valueStr = request.getParams().get("value");
            Integer value = Integer.parseInt(valueStr);

            return getCmTreeRepository().plusSiblingSortOrder(input.getParentOid(), input.getSortOrder(), value);
        });
    }

    protected CmmDTO.Response<Long> countParentUseYn(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            I input = request.getData();

            String oid = input.getOid();
            String useYn = input.getUseYn();

            return getCmTreeRepository().countParentUseYn(oid, useYn);
        });
    }

    protected CmmDTO.Response<Long> countSelfAndChildrenUseYn(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            I input = request.getData();

            String oid = input.getOid();
            String useYn = input.getUseYn();

            return getCmTreeRepository().countSelfAndChildrenUseYn(oid, useYn);
        });
    }

    protected CmmDTO.Response<Boolean> changeSelfAndChildrenUseYn(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            I input = request.getData();

            String oid = input.getOid();
            String useYn = input.getUseYn();

            getCmTreeRepository().changeSelfAndChildrenUseYn(oid, useYn);

            return Boolean.TRUE;
        });
    }

    protected CmmDTO.Response<Integer> updateChildrenPath(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            I input = request.getData();

            String parentOid = input.getParentOid();

            Integer depthOffset = input.getNodeDepth();

            return getCmTreeRepository().updateChildrenPath(parentOid, depthOffset);
        });
    }
}
