package com.nowone.web.mvc.spring.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.annotation.PropertySources;

@Configuration("commonSettingConfig")
@PropertySources({
    @PropertySource("classpath:config/cfg.server.settings.xml"),
    @PropertySource("classpath:config/gql-access.properties"),
    @PropertySource(value = "classpath:config/optional/cms-writing.properties", ignoreResourceNotFound = true),
    @PropertySource(value = "classpath:config/optional/gql-access.properties", ignoreResourceNotFound = true),
    @PropertySource("classpath:config/cfg.bean.settings.xml"),
    @PropertySource("classpath:config/cfg.template.mappings.xml"),
    @PropertySource("classpath:config/cfg.uimenu.settings.xml"),
    @PropertySource("classpath:config/cfg.action.url.mapping.xml"),
    @PropertySource(value = "classpath:config/optional/cfg.template.mappings.xml", ignoreResourceNotFound = true),
    @PropertySource(value = "classpath:config/optional/cfg.action.url.mapping.xml", ignoreResourceNotFound = true),
    @PropertySource(value = "classpath:dbquery/db.query.common.xml", ignoreResourceNotFound = true),
    @PropertySource(value = "classpath:dbquery/db.query.${custapp.dbname}.xml", ignoreResourceNotFound = true),
    @PropertySource(value = "classpath:config/cfg.datasync.settings.xml", ignoreResourceNotFound = true),
    @PropertySource(
            value = "classpath:config/${custapp.profiles.active}/cfg.server.settings.xml",
            ignoreResourceNotFound = true),
    @PropertySource(
            value = "classpath:config/${custapp.profiles.active}/cfg.bean.settings.xml",
            ignoreResourceNotFound = true),
    @PropertySource(
            value = "classpath:config/${custapp.profiles.active}/cfg.rsocket.settings.xml",
            ignoreResourceNotFound = true),
    @PropertySource(value = "${custapp.extprop.path}", ignoreResourceNotFound = true)
})
public class CommonSettingConfig {}
