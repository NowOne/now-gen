package com.nowone.login.inter.impl;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.login.cmm.constant.LoginConst;
import com.nowone.login.cmm.dto.LoginConfig;
import com.nowone.login.inter.LoginConfigInterService;
import com.nowone.login.service.LoginConfigService;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Slf4j
@Service("defaultLoginConfigInterService")
public class DefaultLoginConfigInterService implements LoginConfigInterService {

    protected final LoginConfigService loginConfigService;

    protected final CmCache<Object> objectCache;

    // public static final String CACHE_KEY_LOGIN_CONFIG_MAP = "LOGIN_CONFIG_MAP";

    public DefaultLoginConfigInterService(
            LoginConfigService loginConfigService, @Qualifier("cmObjectCache") CmCache<Object> objectCache) {
        this.loginConfigService = loginConfigService;

        this.objectCache = objectCache;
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
        List<LoginConfig.DTO> list = loginConfigService.list(sp);

        if (list == null || list.isEmpty()) {

            log.warn("LoginConfig is empty");

            return Collections.emptyMap();
        }

        Map<String, String> result = list.stream()
                .filter(LoginConfig.DTO::isUse)
                .collect(Collectors.toMap(
                        LoginConfig.DTO::getConfigId, // key
                        LoginConfig.DTO::getConfigValue, // value
                        (_, newValue) -> newValue, // 중복 키 발생 시 최신 값(또는 기존 값)으로 덮어씀
                        LinkedHashMap::new // Map Factory (생성할 Map의 종류 지정)
                        ));

        return Collections.unmodifiableMap(result);
    }

    @SuppressWarnings("unchecked")
    @Override
    public Map<String, String> getConfig() {
        String cacheOid = LoginConst.CacheKey.LOGIN_CONFIG_MAP;

        return (Map<String, String>) objectCache
                .getOrLoad(cacheOid, _ -> {
                    return Optional.of(getConfigMap());
                })
                .orElseThrow();
    }
}
