package com.nowone.common.service.impl;

import com.nowone.common.inter.abst.AbstractConfigLoginInterService;
import com.nowone.login.inter.LoginConfigInterService;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service("defaultConfigLoginInterService")
public class DefaultConfigLoginInterService extends AbstractConfigLoginInterService {

    protected final LoginConfigInterService loginConfigInterService;

    public DefaultConfigLoginInterService(LoginConfigInterService loginConfigInterService) {
        this.loginConfigInterService = loginConfigInterService;
    }

    @Override
    public String get(String key, String defaultValue) {
        Map<String, String> configMap = loginConfigInterService.getConfig();

        String value = configMap == null || configMap.isEmpty() ? null : configMap.get(key);
        return value == null ? defaultValue : value;
    }
}
