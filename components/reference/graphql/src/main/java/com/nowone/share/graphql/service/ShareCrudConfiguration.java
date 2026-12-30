package com.nowone.share.graphql.service;

import com.nowone.cm.graphql.service.CrudGqlService;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.share.cmm.dto.ShareAuthCode;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.cmm.dto.ShareIpFilter;
import com.nowone.share.service.ShareAuthCodeService;
import com.nowone.share.service.ShareCodeService;
import com.nowone.share.service.ShareConfigService;
import com.nowone.share.service.ShareIpFilterService;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Fallback;

/** 별도 응답 조합이 없는 업무만 등록한다. 같은 DTO의 솔루션 구현이 있으면 그 구현이 우선한다. */
@Configuration(proxyBeanMethods = false)
class ShareCrudConfiguration {
    @Bean
    @Fallback
    GqlService<ShareAuthCode.DTO, String> defaultShareAuthCodeGqlService(ShareAuthCodeService shareAuthCodeService) {
        return new CrudGqlService<>(shareAuthCodeService);
    }

    @Bean
    @Fallback
    GqlService<ShareCode.DTO, String> defaultShareCodeGqlService(ShareCodeService shareCodeService) {
        return new CrudGqlService<>(shareCodeService);
    }

    @Bean
    @Fallback
    ShareSettingsGqlService defaultShareSettingsGqlService(ShareConfigService shareConfigService) {
        return () -> shareConfigService.currentSettings(Map.of(), Map.of());
    }

    @Bean
    @Fallback
    GqlService<ShareConfig.DTO, String> defaultShareConfigGqlService(ShareConfigService shareConfigService) {
        return new CrudGqlService<>(shareConfigService);
    }

    @Bean
    @Fallback
    GqlService<ShareIpFilter.DTO, String> defaultShareIpFilterGqlService(ShareIpFilterService shareIpFilterService) {
        return new CrudGqlService<>(shareIpFilterService);
    }
}
