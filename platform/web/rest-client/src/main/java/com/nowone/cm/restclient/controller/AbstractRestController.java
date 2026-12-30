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
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public abstract class AbstractRestController {

    /**
     * 에러 처리
     * @param <T>
     * @param t
     * @return
     */
    protected <T> CmmDTO.Response<T> processError(Throwable t) {

        log.error("RestController error: {}", t);

        CmException ce = null;

        if (t instanceof CmException) {
            ce = (CmException) t;
        } else {
            ce = CmException.builder()
                    .errorCode(CmErrorCode.REST_ERROR)
                    .cause(t)
                    .build();
        }

        return new CmmDTO.Response<T>(ce);
    }
}
