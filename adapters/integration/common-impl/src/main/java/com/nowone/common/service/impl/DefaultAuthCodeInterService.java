package com.nowone.common.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.util.DateUtil;
import com.nowone.common.dto.AuthCode;
import com.nowone.common.inter.AuthCodeInterService;
import com.nowone.share.cmm.dto.ShareAuthCode;
import com.nowone.share.inter.ShareAuthCodeInterService;
import org.springframework.stereotype.Service;

@Service("defaultAuthCodeInterService")
public class DefaultAuthCodeInterService implements AuthCodeInterService {

    protected final ShareAuthCodeInterService shareAuthCodeInterService;

    public DefaultAuthCodeInterService(ShareAuthCodeInterService shareAuthCodeInterService) {
        this.shareAuthCodeInterService = shareAuthCodeInterService;
    }

    @Override
    public AuthCode.Response newAuthCode(AuthCode.Request request) {
        Long curTime = DateUtil.currentTime();
        ShareAuthCode.DTO newDTO = ShareAuthCode.DTO
                .builder()
                .oid(request.getOid())
                .userOid(request.getUserOid())
                .userId(request.getUserId())
                .clientOid(request.getClientOid())
                .clientId(request.getClientId())
                .sid(request.getSid())
                .queryString(request.getQueryString())
                .maxExpiredTime(request.getMaxExpiredTime())
                .customInfo(request.getCustomInfo())
                .expired(CmConst.NO)
                .expiredTime(0L)
                .insertTime(curTime)
                .build();

        ShareAuthCode.DTO dto = shareAuthCodeInterService.add(newDTO);

        return AuthCode.Response.builder()
                .oid(dto.getOid())
                .userOid(dto.getUserOid())
                .userId(dto.getUserId())
                .clientOid(dto.getClientOid())
                .clientId(dto.getClientId())
                .sid(dto.getSid())
                .queryString(dto.getQueryString())
                .customInfo(dto.getCustomInfo())
                .expiredTime(dto.getExpiredTime())
                .expired(dto.getExpired())
                .build();
    }

    @Override
    public AuthCode.Response checkAndInfo(AuthCode.Request request) {
        String oid = request.getOid();
        ShareAuthCode.DTO dto = shareAuthCodeInterService.get(oid);

        long curTime = DateUtil.currentTime();

        if (CmConst.YES.equalsIgnoreCase(dto.getExpired()) || curTime > dto.getMaxExpiredTime()) {
            return AuthCode.Response.builder()
                    .oid(dto.getOid())
                    .userOid(dto.getUserOid())
                    .userId(dto.getUserId())
                    .clientOid(dto.getClientOid())
                    .clientId(dto.getClientId())
                    .sid(dto.getSid())
                    .queryString(dto.getQueryString())
                    .customInfo(dto.getCustomInfo())
                    .expiredTime(dto.getExpiredTime())
                    .expired(dto.getExpired())
                    .build();
        }

        return AuthCode.Response.builder()
                .oid(dto.getOid())
                .userOid(dto.getUserOid())
                .userId(dto.getUserId())
                .clientOid(dto.getClientOid())
                .clientId(dto.getClientId())
                .sid(dto.getSid())
                .queryString(dto.getQueryString())
                .customInfo(dto.getCustomInfo())
                .expiredTime(dto.getExpiredTime())
                .expired(dto.getExpired())
                .build();
    }

    @Override
    public void expire(AuthCode.Request request) {
        String oid = request.getOid();

        ShareAuthCode.DTO savedDTO = shareAuthCodeInterService.get(oid);

        if (savedDTO == null) {
            return;
        }

        savedDTO = savedDTO.toBuilder()
                .expired(CmConst.YES)
                .expiredTime(DateUtil.currentTime())
                .build();

        shareAuthCodeInterService.edit(savedDTO);
    }
}
