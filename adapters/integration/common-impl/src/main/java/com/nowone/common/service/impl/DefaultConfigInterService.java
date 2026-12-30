package com.nowone.common.service.impl;

import com.nowone.common.inter.abst.AbstractConfigInterService;
import com.nowone.share.inter.ShareModelInterService;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service("defaultConfigInterService")
public class DefaultConfigInterService extends AbstractConfigInterService {

    protected final ShareModelInterService shareModelService;

    public DefaultConfigInterService(ShareModelInterService shareModelService) {
        this.shareModelService = shareModelService;
    }

    @Override
    public String get(String key, String defaultValue) {
        Map<String, String> configMap = shareModelService.getConfig();

        String value = configMap == null || configMap.isEmpty() ? null : configMap.get(key);
        return value == null ? defaultValue : value;
    }
}
