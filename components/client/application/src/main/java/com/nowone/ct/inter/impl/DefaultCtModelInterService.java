package com.nowone.ct.inter.impl;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.cmm.dto.CtClientUri;
import com.nowone.ct.inter.CtModelInterService;
import com.nowone.ct.service.CtClientService;
import com.nowone.ct.service.CtClientUriService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service("defaultCtModelInterService")
public class DefaultCtModelInterService implements CtModelInterService {

    protected final CtClientService ctClientService;

    protected final CtClientUriService ctClientUriService;

    protected final CmSolidCache<CtClient.DTO> ctClientSolidCache;

    protected final CmSolidCache<String> stringSolidCache;

    protected final Long clientUrlMapValidTime; // 초단위

    public DefaultCtModelInterService(
            CtClientService ctClientService,
            CtClientUriService ctClientUriService,
            CmCache<CtClient.DTO> ctClientCache,
            @Qualifier("ctClientSolidCache") CmSolidCache<CtClient.DTO> ctClientSolidCache,
            @Qualifier("stringSolidCache") CmSolidCache<String> stringSolidCache,
            @Value("${soild.cache.ct.clienturl.map.seconds:300}") long clientUrlMapValidTime) {
        this.ctClientService = ctClientService;
        this.ctClientUriService = ctClientUriService;

        this.ctClientSolidCache = ctClientSolidCache;

        this.stringSolidCache = stringSolidCache;

        this.clientUrlMapValidTime = clientUrlMapValidTime;
    }

    /**
     * client uri를 Map 형식으로 변환한다.
     * @param clientOid
     * @return
     */
    protected Map<String, String> getClientUriMap(String clientOid) {
        SearchParam sp = SearchParam.builder()
                .addColumn("clientOid", clientOid)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        List<CtClientUri.DTO> list = ctClientUriService.list(sp);

        if (list == null || list.isEmpty()) {
            return new HashMap<>();
        }

        return list.stream()
                .filter(CtClientUri.DTO::isUse)
                .collect(Collectors.toMap(CtClientUri.DTO::getUriType, CtClientUri.DTO::getClientUri));
    }

    @Override
    public CtClient.DTO getClient(String clientOid) {

        Optional<CtClient.DTO> optCtClientDTO = ctClientSolidCache.get(clientOid);

        if (optCtClientDTO.isPresent()) {
            return optCtClientDTO.get();
        }

        CtClient.DTO clientDTO = ctClientService.get(clientOid);
        if (clientDTO == null) {
            return null;
        }

        ctClientSolidCache.put(clientOid, clientDTO);

        return clientDTO;
    }

    @Override
    public Map<String, String> getUriMap(String clientOid) {

        String cacheOid = "CLIENT_URI_" + clientOid;

        Optional<String> optCacheData = stringSolidCache.get(cacheOid);
        if (optCacheData.isPresent()) {
            return JsonUtil.toStringMap(optCacheData.get());
        }

        Map<String, String> clientUriMap = getClientUriMap(clientOid);

        if (clientUriMap == null) {
            return null;
        }

        String cacheData = JsonUtil.objectToString(clientUriMap);

        stringSolidCache.put(cacheOid, cacheData, clientUrlMapValidTime);

        return clientUriMap;
    }
}
