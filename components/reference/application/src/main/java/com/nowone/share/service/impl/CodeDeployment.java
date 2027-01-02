package com.nowone.share.service.impl;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 서버에 설치된 모듈 정의만 현재 회사에 적용한다. */
@Service
public class CodeDeployment {
    private final AuthorizedCodeBatch batch;
    private final CodeCatalogWriter writer;

    public CodeDeployment(AuthorizedCodeBatch batch, CodeCatalogWriter writer) {
        this.batch = batch;
        this.writer = writer;
    }

    @Transactional
    public int deploy(String company) {
        CmUserInfo actor = batch.authorize("GQL:ShareCodeQuery.list");
        if (!actor.getCompOid().equals(company)) throw new CmException(CmErrorCode.ACCESS_DENIED);
        batch.authorize("GQL:ShareCodeMutation.add");
        batch.authorize("GQL:ShareCodeMutation.edit");
        return writer.applyCatalog(actor.getOid());
    }
}
