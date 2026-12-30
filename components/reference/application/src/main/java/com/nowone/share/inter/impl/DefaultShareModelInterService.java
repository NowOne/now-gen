package com.nowone.share.inter.impl;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.share.cmm.constant.ShareConst;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.cmm.dto.ShareIpFilter;
import com.nowone.share.inter.ShareModelInterService;
import com.nowone.share.service.ShareCodeService;
import com.nowone.share.service.ShareConfigService;
import com.nowone.share.service.ShareIpFilterService;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service("defaultShareModelInterService")
public class DefaultShareModelInterService implements ShareModelInterService {

    protected final ShareCodeService shareCodeService;

    protected final ShareConfigService shareConfigService;

    protected final ShareIpFilterService shareIpFilterService;

    protected final CmCache<Object> objectCache;

    public DefaultShareModelInterService(
            ShareCodeService shareCodeService,
            ShareConfigService shareConfigService,
            ShareIpFilterService shareIpFilterService,
            @Qualifier("cmObjectCache") CmCache<Object> objectCache) {

        this.shareCodeService = shareCodeService;
        this.shareConfigService = shareConfigService;
        this.shareIpFilterService = shareIpFilterService;

        this.objectCache = objectCache;
    }

    protected String currentCompOid() {
        return CmScopedHelper.ctx().getCompOid();
    }

    /**
     * Config를 Map형식으로 가져온다.
     *
     * @return
     */
    protected Map<String, String> getConfigMap() {
        SearchParam sp = SearchParam.builder()
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();
        List<ShareConfig.DTO> list = shareConfigService.list(sp);

        Map<String, String> result = new LinkedHashMap<>();
        if (list != null) {
            list.stream().filter(ShareConfig.DTO::isUse).forEach(row -> {
                if (result.put(row.getConfigId(), row.getConfigValue()) != null
                        && row.getConfigId().startsWith("ssx.")) {
                    throw new IllegalStateException("중복 설정 키");
                }
            });
        }
        // 별도 소유자의 설정은 ShareConfig에서 재정의하지 않는다.
        shareConfigService.resolveSettings(result, Map.of(), Map.of()).forEach(setting -> {
            if ("ShareConfig".equals(setting.owner())) result.put(setting.key(), setting.value());
            else result.remove(setting.key());
        });
        return Collections.unmodifiableMap(result);
    }

    protected Map<String, String> getCodeMapByCodeType(String codeType) {
        SearchParam sp = SearchParam.builder().addColumn("codeType", codeType).build();

        List<ShareCode.DTO> list = shareCodeService.list(sp);

        if (list == null || list.isEmpty()) {
            log.warn("ShareCode not found : codeType={}", codeType);
            return Collections.emptyMap();
        }

        Map<String, String> result = list.stream()
                .filter(ShareCode.DTO::isUse)
                .sorted(Comparator.comparingLong(ShareCode.DTO::getSortOrder))
                .collect(Collectors.toMap(
                        ShareCode.DTO::getOid, // key
                        ShareCode.DTO::getCodeName, // value
                        (_, newValue) -> newValue, // 중복 키 발생 시 최신 값(또는 기존 값)으로 덮어씀
                        LinkedHashMap::new // Map Factory (생성할 Map의 종류 지정)
                        ));

        return Collections.unmodifiableMap(result);
    }

    /** 쓰기 트랜잭션의 조회 결과는 커밋 전 상태일 수 있으므로 캐시 미스 시 호출자에게만 반환한다. */
    @SuppressWarnings("unchecked")
    private <T> T getOrLoad(String key, Supplier<T> loader) {
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && !TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            return (T) objectCache.get(key).orElseGet(loader);
        }
        return (T) objectCache.getOrLoad(key, _ -> Optional.of(loader.get())).orElseThrow();
    }

    @Override
    public Map<String, String> getConfig() {
        return getOrLoad(ShareConst.CacheKey.configMap(currentCompOid()), this::getConfigMap);
    }

    @Override
    public Map<String, String> getCodeMap(String codeType) {
        return getOrLoad(
                ShareConst.CacheKey.shareCode(currentCompOid(), codeType), () -> getCodeMapByCodeType(codeType));
    }

    @Override
    public Map<String, ShareCode.DTO> listShareCode(List<String> oidList) {

        if (oidList == null || oidList.isEmpty()) {
            return Collections.emptyMap();
        }

        SearchParam sp =
                SearchParam.builder().addColumn("oid", oidList, OpType.IN).build();

        List<ShareCode.DTO> list = shareCodeService.list(sp);
        if (list == null || list.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<String, ShareCode.DTO> result = list.stream()
                .filter(dto -> dto.getOid() != null)
                .collect(Collectors.toMap(
                        ShareCode.DTO::getOid, dto -> dto, (_, newValue) -> newValue // 중복 키 발생 시 최신 값(또는 기존 값)으로 덮어씀
                        ));

        return Collections.unmodifiableMap(result);
    }

    @Override
    public Map<String, String> listCodeNames(List<String> oidList) {
        if (oidList == null || oidList.isEmpty()) {
            return Collections.emptyMap();
        }

        return listShareCode(oidList).entrySet().stream()
                .filter(e -> e.getValue() != null)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> e.getValue().getCodeName(),
                        (_, newValue) -> newValue // 중복 키 발생 시 최신 값(또는 기존 값)으로 덮어씀
                        ));
    }

    /**
     *  cache 하지 않고 변경된 부분을 실시간을 가져온다.
     */
    @Override
    public List<ShareIpFilter.DTO> listIpFilter(String entityType, String entityOid) {
        SearchParam sp = SearchParam.builder()
                .addColumn("entityOid", entityOid)
                .addColumn("entityType", entityType)
                .build();

        return shareIpFilterService.list(sp);
    }

    @Override
    public List<ShareIpFilter.DTO> listCommonIpFilter() {
        return getOrLoad(ShareConst.CacheKey.commonIp(currentCompOid()), () -> {
            SearchParam sp = SearchParam.builder()
                    .addColumn("entityType", CmConst.IpGroupType.COMMON)
                    .build();
            List<ShareIpFilter.DTO> list = shareIpFilterService.list(sp);
            if (list == null || list.isEmpty()) {
                log.warn("CommonIp not found");
                return List.of();
            }
            return list;
        });
    }
}
