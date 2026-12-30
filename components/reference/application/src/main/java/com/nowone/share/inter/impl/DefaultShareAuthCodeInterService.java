package com.nowone.share.inter.impl;

import com.nowone.share.cmm.dto.ShareAuthCode.DTO;
import com.nowone.share.inter.ShareAuthCodeInterService;
import com.nowone.share.service.ShareAuthCodeService;
import org.springframework.stereotype.Service;

@Service("defaultShareAuthCodeInterService")
public class DefaultShareAuthCodeInterService implements ShareAuthCodeInterService {

    protected final ShareAuthCodeService shareAuthCodeService;

    public DefaultShareAuthCodeInterService(ShareAuthCodeService shareAuthCodeService) {
        this.shareAuthCodeService = shareAuthCodeService;
    }

    @Override
    public DTO get(String oid) {
        return shareAuthCodeService.get(oid);
    }

    @Override
    public DTO add(DTO dto) {
        return shareAuthCodeService.add(dto);
    }

    @Override
    public DTO edit(DTO dto) {
        return shareAuthCodeService.edit(dto);
    }
}
