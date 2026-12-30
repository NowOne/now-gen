package com.nowone.hr.inter.impl;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.util.StringByteUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.inter.HrUserInfoInterService;
import com.nowone.hr.service.HrUserMetaService;
import com.nowone.hr.service.HrUserService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service("defaultHrUserInfoInterService")
public class DefaultHrUserInfoInterService implements HrUserInfoInterService {

    protected final HrUserService hrUserService;

    protected final HrUserMetaService hrUserMetaService;

    protected final CmSolidCache<HrUser.DTO> hrUserCache;

    protected final CmCache<String> idToOidCache;

    protected final StaticKeyCryptor staticKeyEncryptor;

    public DefaultHrUserInfoInterService(
            HrUserService hrUserService,
            HrUserMetaService hrUserMetaService,
            CmSolidCache<HrUser.DTO> hrUserCache,
            @Qualifier("idToOidCache") CmCache<String> idToOidCache,
            StaticKeyCryptor staticKeyEncryptor) {
        this.hrUserService = hrUserService;
        this.hrUserMetaService = hrUserMetaService;
        this.hrUserCache = hrUserCache;
        this.idToOidCache = idToOidCache;
        this.staticKeyEncryptor = staticKeyEncryptor;
    }

    @Override
    public HrUser.DTO get(String oid) {
        return get(oid, false);
    }

    @Override
    public HrUser.DTO get(String oid, boolean isOrigin) {
        Optional<HrUser.DTO> optHrUserDTO = hrUserCache.get(oid);

        if (optHrUserDTO.isPresent()) {
            return isOrigin ? decryptOrigin(optHrUserDTO.get(), true) : optHrUserDTO.get();
        }

        HrUser.DTO userDTO = hrUserService.get(oid);

        if (userDTO == null) {
            return null;
        }

        // 이력 조회는 유지하고 현재 사용자 정보에서만 비활성 메타를 제외한다.
        List<HrUserMeta.DTO> metaList = hrUserMetaService.listUser(oid);
        if (metaList != null) {
            metaList = metaList.stream()
                    .filter(meta -> !CmConst.ItemStatus.DISABLED.equals(meta.getItemStatus()))
                    .toList();
        }
        userDTO = userDTO.toBuilder().metaList(metaList).build();

        hrUserCache.put(oid, userDTO);

        return decryptOrigin(userDTO, isOrigin);
    }

    @Override
    public HrUser.DTO getForAuthentication(String oid) {
        return hrUserService.get(oid);
    }

    protected HrUser.DTO decryptOrigin(HrUser.DTO userDTO, boolean isOrigin) {
        if (!isOrigin || userDTO == null) {
            return userDTO;
        }

        boolean hasEnc = StringCheck.isNotEmpty(userDTO.getUserEmailEnc())
                || StringCheck.isNotEmpty(userDTO.getHandPhoneEnc())
                || StringCheck.isNotEmpty(userDTO.getPersonalEmailEnc())
                || StringCheck.isNotEmpty(userDTO.getHomePhoneEnc());
        if (!hasEnc) {
            return userDTO; // builder 생성 자체 회피
        }

        HrUser.DTO.DTOBuilder<?, ?> builder = userDTO.toBuilder();

        if (StringCheck.isNotEmpty(userDTO.getUserEmailEnc())) {
            builder.userEmail(decryptData(userDTO.getUserEmailEnc()));
        }

        if (StringCheck.isNotEmpty(userDTO.getHandPhoneEnc())) {
            builder.handPhone(decryptData(userDTO.getHandPhoneEnc()));
        }

        if (StringCheck.isNotEmpty(userDTO.getPersonalEmailEnc())) {
            builder.personalEmail(decryptData(userDTO.getPersonalEmailEnc()));
        }

        if (StringCheck.isNotEmpty(userDTO.getHomePhoneEnc())) {
            builder.homePhone(decryptData(userDTO.getHomePhoneEnc()));
        }

        return builder.build();
    }

    protected String decryptData(String encValue) {
        byte[] decBytes = staticKeyEncryptor.decrypt(encValue, EncodeType.BASE64URL);

        return StringByteUtil.toStr(decBytes);
    }

    @Override
    public HrUser.DTO getByUserId(String userId) {
        return getByUserId(userId, false);
    }

    @Override
    public HrUser.DTO getByUserId(String userId, boolean isOrigin) {
        String cacheId = HrConst.CacheKey.USER_ID_PREFIX + userId;
        Optional<String> optOid = idToOidCache.get(cacheId);

        if (optOid.isPresent()) {
            return get(optOid.get(), isOrigin);
        }

        String oid = hrUserService.getOid(userId);

        if (oid == null) {
            return null;
        }

        idToOidCache.put(cacheId, oid);

        return get(oid, isOrigin);
    }

    @Override
    public HrUser.DTO add(HrUser.DTO dto) {
        return hrUserService.add(dto);
    }

    @Override
    public void releaseRetiredUserId(String oid, String expectedId, String archivedId) {
        hrUserService.releaseRetiredUserId(oid, expectedId, archivedId);
    }

    @Override
    public Map<String, String> listNames(List<String> oidList) {

        SearchParam sp =
                SearchParam.builder().addColumn("oid", oidList, OpType.IN).build();

        List<HrUser.DTO> list = hrUserService.list(sp);

        if (list == null || list.isEmpty()) {
            return Map.of();
        }

        Map<String, String> map = new HashMap<>();
        for (HrUser.DTO dto : list) {
            map.put(dto.getOid(), dto.getUserName());
        }

        return map;
    }
}
