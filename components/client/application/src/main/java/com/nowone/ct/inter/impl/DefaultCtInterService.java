package com.nowone.ct.inter.impl;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.ct.cmm.dto.CtClientUser;
import com.nowone.ct.inter.CtInterService;
import com.nowone.ct.service.CtClientService;
import com.nowone.ct.service.CtClientUriService;
import com.nowone.ct.service.CtClientUserService;
import org.springframework.stereotype.Service;

@Service("defaultCtInterService")
public class DefaultCtInterService implements CtInterService {

    protected final CtClientService ctClientService;

    protected final CtClientUriService ctClientUriService;

    protected final CtClientUserService ctClientUserService;

    public DefaultCtInterService(
            CtClientService ctClientService,
            CtClientUriService ctClientUriService,
            CtClientUserService ctClientUserService) {
        this.ctClientService = ctClientService;
        this.ctClientUriService = ctClientUriService;
        this.ctClientUserService = ctClientUserService;
    }

    @Override
    public boolean isExistUser(String clientOid, String userOid) {
        CtClientUser.DTO clientUserDto = ctClientUserService.get(clientOid, userOid);

        if (clientUserDto == null) {
            throw CmException.builder()
                    .errorCode(CmErrorCode.CLIENT_USER_NOT_ALLOWED)
                    .build();
        }

        if (!clientUserDto.isUse()) {
            // 사용자 허용하지 않음
            throw CmException.builder()
                    .errorCode(CmErrorCode.CLIENT_USER_NOT_ALLOWED)
                    .build();
        }

        return true;
    }
}
