package com.nowone.common.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.corp.inter.CorpModelInterService;
import org.springframework.stereotype.Service;

@Service("defaultSchemaInterService")
public class DefaultSchemaInterService implements SchemaInterService {

    protected CorpModelInterService corpModelInterService;

    public DefaultSchemaInterService(CorpModelInterService corpModelInterService) {
        this.corpModelInterService = corpModelInterService;
    }

    @Override
    public String get(String compOid, String defaultValue) {

        if (compOid == null || compOid.isBlank()) {
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }

        String schemaId = corpModelInterService.getSchema(compOid);

        if (schemaId == null) {
            return defaultValue;
        }
        if (CmConst.Tenant.isNoSchema(schemaId)) {
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }
        return schemaId;
    }
}
