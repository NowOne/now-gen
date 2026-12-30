package com.nowone.common.service.impl;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.inter.HrUserInfoInterService;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service("defaultUserInfoInterService")
public class DefaultUserInfoInterService implements UserInfoInterService {

    protected final HrUserInfoInterService hrUserInfoInterService;

    public DefaultUserInfoInterService(HrUserInfoInterService hrUserInfoInterService) {
        this.hrUserInfoInterService = hrUserInfoInterService;
    }

    protected CmUserInfo toUserInfo(HrUser.DTO dto, boolean isAdmin) {

        String userType = isAdmin ? "ADMIN" : "USER";
        String role = isAdmin ? "ADMIN" : "USER";
        return CmUserInfo.builder()
                .oid(dto.getOid())
                .compOid(dto.getCompOid())
                .userId(dto.getUserId())
                .userName(dto.getUserName())
                .userEmail(dto.getUserEmail())
                .userLocale(dto.getUserLocale())
                .userType(userType)
                .role(role)
                .build();
    }

    @Override
    public CmUserInfo get(String oid) {
        return get(oid, false);
    }

    @Override
    public CmUserInfo get(String oid, boolean isAdmin) {
        HrUser.DTO hrUserDTO = hrUserInfoInterService.get(oid);

        if (hrUserDTO == null) {
            return null;
        }

        // List<String> roleList = List.of("admin");

        return toUserInfo(hrUserDTO, isAdmin);
    }

    @Override
    public CmUserInfo getById(String userId) {
        return getById(userId, false);
    }

    @Override
    public CmUserInfo getById(String userId, boolean isAdmin) {
        HrUser.DTO hrUserDTO = hrUserInfoInterService.getByUserId(userId);

        if (hrUserDTO == null) {
            return null;
        }

        return toUserInfo(hrUserDTO, isAdmin);
    }

    @Override
    public Map<String, Object> toMap(CmUserInfo userInfo) {
        return userInfo.toMap();
    }

    @Override
    public CmUserInfo add(HrUser.DTO dto) {
        HrUser.DTO hrUserDTO = hrUserInfoInterService.add(dto);

        if (hrUserDTO == null) {
            return null;
        }

        return toUserInfo(hrUserDTO, false);
    }
}
