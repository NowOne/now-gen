package com.nowone.web.admin.http.action.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.corp.cmm.dto.CorpCompany;
import com.nowone.corp.inter.CorpModelInterService;
import com.nowone.web.cm.http.action.HttpParam;
import com.nowone.web.mvc.cm.http.action.abst.AbstractRestHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.service.CmMessages;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.convert.ConversionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.validation.SmartValidator;

/**
 * 선택된 회사 변경
 * 결국은 tenant 변경과 같다.
 */
@Slf4j
@Service("defaultChangeCompanyRestHttpAction")
public class DefaultChangeCompanyRestHttpAction extends AbstractRestHttpAction {

    protected final CorpModelInterService corpModelInterService;
    protected final SchemaInterService schemaInterService;

    public DefaultChangeCompanyRestHttpAction(
            @Qualifier("adminHttpModelService") HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            SmartValidator validator,
            CorpModelInterService corpModelInterService,
            SchemaInterService schemaInterService) {
        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator);

        this.corpModelInterService = corpModelInterService;
        this.schemaInterService = schemaInterService;
    }

    @Override
    public ResponseEntity<?> processApi(HttpParam param) {
        String compOid = param.getParam("compOid");

        if (compOid == null) {
            // compOid 파라미터가 없을 경우
            throw new CmException(CmErrorCode.PARAM_NOT_FOUND, new String[] {"compOid"});
        }

        CorpCompany.DTO compDTO = corpModelInterService.getCompany(compOid);

        if (compDTO == null) {
            // compOid 파라미터가 없을 경우
            log.error("Data Not Found!, compOid:{}", compOid);
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"compOid"});
        }

        // 사용자에게 매핑된 schema로 변경
        String schemaId = schemaInterService.get(compOid, null);

        if (schemaId == null) {
            log.warn("SchemaId Not Found!, compOid:{}", compOid);
            schemaId = CmConst.Tenant.NO_SCHEMA;
        }

        param.setSessionAttr(CmConst.SESSION_SCHEMA, schemaId);

        // CmScopedHelper.ctx().setSchemaId(schemaId);

        param.setSessionAttr(CmConst.SESSION_COMPOID, compOid);

        return new ResponseEntity<>(HttpStatus.OK);
    }
}
