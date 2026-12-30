package com.nowone.corp.inter.impl;

import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.corp.cmm.dto.CorpCompany;
import com.nowone.corp.cmm.dto.CorpSchema;
import com.nowone.corp.inter.CorpModelInterService;
import com.nowone.corp.service.CorpCompanyService;
import com.nowone.corp.service.CorpSchemaService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service("defaultCorpModelInterService")
public class DefaultCorpModelInterService implements CorpModelInterService {

    protected static final String CORP_SCHEMA_MAP_CACHE_ID = "CORP_COMP_SCHEMA_MAP";

    protected final CorpCompanyService corpCompanyService;

    protected final CorpSchemaService corpSchemaService;

    protected final CmSolidCache<CorpCompany.DTO> corpCompanySolidCache;

    protected final CmSolidCache<String> stringSolidCache;

    protected final Long schemeMapCacheTime; // 초단위

    public DefaultCorpModelInterService(
            CorpCompanyService corpCompanyService,
            CorpSchemaService corpSchemaService,
            @Qualifier("corpCompanySolidCache") CmSolidCache<CorpCompany.DTO> corpCompanySolidCache,
            @Qualifier("stringSolidCache") CmSolidCache<String> stringSolidCache,
            @Value("${soild.cache.corp.scheme.map.seconds:0}") long schemeMapCacheTime) {

        this.corpCompanyService = corpCompanyService;
        this.corpSchemaService = corpSchemaService;

        this.corpCompanySolidCache = corpCompanySolidCache;
        this.stringSolidCache = stringSolidCache;

        this.schemeMapCacheTime = schemeMapCacheTime;
    }

    /**
     * Config를 Map형식으로 가져온다.
     *
     * @return
     */
    protected Map<String, String> getSourceSchemaMap() {
        SearchParam sp = SearchParam.builder()
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();
        List<CorpSchema.DTO> list = corpSchemaService.list(sp);

        if (list == null) {
            list = List.of();
        }

        return list.stream()
                .filter(CorpSchema.DTO::isUse)
                .collect(Collectors.toMap(CorpSchema.DTO::getOid, CorpSchema.DTO::getSchemaId));
    }

    @Override
    public Map<String, String> getSchemaMap() {

        String cacheOid = CORP_SCHEMA_MAP_CACHE_ID;

        Optional<String> optCacheData = stringSolidCache.get(cacheOid);
        if (optCacheData.isPresent()) {
            return JsonUtil.toStringMap(optCacheData.get());
        }

        Map<String, String> configMap = getSourceSchemaMap();

        if (configMap != null) {
            String cacheData = JsonUtil.objectToString(configMap);
            stringSolidCache.put(cacheOid, cacheData, schemeMapCacheTime);
        }

        return configMap;
    }

    @Override
    public String getSchema(String compOid) {

        String cacheOid = CORP_SCHEMA_MAP_CACHE_ID + "." + compOid;

        Optional<String> optCacheData = stringSolidCache.get(cacheOid);
        if (optCacheData.isPresent()) {
            return optCacheData.get();
        }

        SearchParam sp = SearchParam.builder()
                .addColumn("compOid", compOid)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        CorpSchema.DTO dto = corpSchemaService.getFirst(sp);

        if (dto == null) {
            // 첫 매핑을 등록한 직후에도 이전의 빈 목록 캐시로 기본 연결을 허용하지 않는다.
            SearchParam active = SearchParam.builder()
                    .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                    .build();
            if (corpSchemaService.count(active) == 0) {
                return null;
            }
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }

        String schemaId = dto.getSchemaId();
        if (CmConst.Tenant.isNoSchema(schemaId)) {
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }
        stringSolidCache.put(cacheOid, schemaId, schemeMapCacheTime);

        return dto.getSchemaId();
    }

    @Override
    public CorpCompany.DTO getCompany(String compOid) {

        Optional<CorpCompany.DTO> optCompanyDTO = corpCompanySolidCache.get(compOid);

        if (optCompanyDTO.isPresent()) {
            return optCompanyDTO.get();
        }

        CorpCompany.DTO companyDTO = corpCompanyService.get(compOid);

        if (companyDTO == null) {
            return null;
        }

        corpCompanySolidCache.put(compOid, companyDTO);

        return companyDTO;
    }
}
