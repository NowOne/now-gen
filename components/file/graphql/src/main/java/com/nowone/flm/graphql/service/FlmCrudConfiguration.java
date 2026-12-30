package com.nowone.flm.graphql.service;

import com.nowone.cm.graphql.service.CrudGqlService;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFileAsset;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.flm.service.FlmFileAssetService;
import com.nowone.flm.service.FlmFileItemService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Fallback;

/** 별도 응답 조합이 없는 업무만 등록한다. 같은 DTO의 솔루션 구현이 있으면 그 구현이 우선한다. */
@Configuration(proxyBeanMethods = false)
class FlmCrudConfiguration {
    @Bean
    @Fallback
    GqlService<FlmAttach.DTO, String> defaultFlmAttachGqlService(FlmAttachService flmAttachService) {
        return new CrudGqlService<>(flmAttachService);
    }

    @Bean
    @Fallback
    GqlService<FlmFileAsset.DTO, String> defaultFlmFileAssetGqlService(FlmFileAssetService flmFileAssetService) {
        return new CrudGqlService<>(flmFileAssetService);
    }

    @Bean
    @Fallback
    GqlService<FlmFileItem.DTO, String> defaultFlmFileItemGqlService(FlmFileItemService flmFileItemService) {
        return new CrudGqlService<>(flmFileItemService);
    }
}
