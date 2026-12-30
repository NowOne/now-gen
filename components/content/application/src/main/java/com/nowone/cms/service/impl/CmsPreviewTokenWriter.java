package com.nowone.cms.service.impl;

import com.nowone.cms.cmm.dto.CmsPreviewToken;

/** 발급 서비스 내부에서만 접근하는 독립 트랜잭션 경계. */
interface CmsPreviewTokenWriter {
    /** 발급한 해시만 새 트랜잭션에 저장하고 충돌을 발급자에게 전달한다. */
    CmsPreviewToken.DTO saveIssuedToken(CmsPreviewToken.DTO dto);
}
