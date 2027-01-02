package com.nowone.share.service.impl;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 서버에 설치된 모듈 정의만 현재 회사에 적용한다. */
@Service
public class CodeDeployment {
    private final DefaultShareCodeBatch defaultShareCodeBatch;
    private final DefaultShareCodeService defaultShareCodeService;

    public CodeDeployment(
            DefaultShareCodeBatch defaultShareCodeBatch, DefaultShareCodeService defaultShareCodeService) {
        this.defaultShareCodeBatch = defaultShareCodeBatch;
        this.defaultShareCodeService = defaultShareCodeService;
    }

    @Transactional
    public int deploy(String company) {
        CmUserInfo actor = defaultShareCodeBatch.authorize("GQL:ShareCodeQuery.list");
        if (!actor.getCompOid().equals(company)) throw new CmException(CmErrorCode.ACCESS_DENIED);
        defaultShareCodeBatch.authorize("GQL:ShareCodeMutation.add");
        defaultShareCodeBatch.authorize("GQL:ShareCodeMutation.edit");
        return defaultShareCodeService.applyCatalog(actor.getOid());
    }
}
