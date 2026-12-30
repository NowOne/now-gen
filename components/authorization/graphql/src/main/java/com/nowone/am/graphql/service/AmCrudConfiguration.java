package com.nowone.am.graphql.service;

import com.nowone.am.cmm.dto.AmEntityHash;
import com.nowone.am.cmm.dto.AmPerm;
import com.nowone.am.cmm.dto.AmPermHash;
import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.am.cmm.dto.AmPermSubject;
import com.nowone.am.cmm.dto.AmRole;
import com.nowone.am.cmm.dto.AmRolePerm;
import com.nowone.am.cmm.dto.AmRoleSubject;
import com.nowone.am.service.AmEntityHashService;
import com.nowone.am.service.AmPermHashListService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmPermService;
import com.nowone.am.service.AmPermSubjectService;
import com.nowone.am.service.AmRolePermService;
import com.nowone.am.service.AmRoleService;
import com.nowone.am.service.AmRoleSubjectService;
import com.nowone.cm.graphql.service.CrudGqlService;
import com.nowone.cm.graphql.service.GqlService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Fallback;

/** 별도 응답 조합이 없는 업무만 등록한다. 같은 DTO의 솔루션 구현이 있으면 그 구현이 우선한다. */
@Configuration(proxyBeanMethods = false)
class AmCrudConfiguration {
    @Bean
    @Fallback
    GqlService<AmEntityHash.DTO, String> defaultAmEntityHashGqlService(AmEntityHashService amEntityHashService) {
        return new CrudGqlService<>(amEntityHashService);
    }

    @Bean
    @Fallback
    GqlService<AmPerm.DTO, String> defaultAmPermGqlService(AmPermService amPermService) {
        return new CrudGqlService<>(amPermService);
    }

    @Bean
    @Fallback
    GqlService<AmPermHash.DTO, String> defaultAmPermHashGqlService(AmPermHashService amPermHashService) {
        return new CrudGqlService<>(amPermHashService);
    }

    @Bean
    @Fallback
    GqlService<AmPermHashList.DTO, String> defaultAmPermHashListGqlService(
            AmPermHashListService amPermHashListService) {
        return new CrudGqlService<>(amPermHashListService);
    }

    @Bean
    @Fallback
    GqlService<AmPermSubject.DTO, String> defaultAmPermSubjectGqlService(AmPermSubjectService amPermSubjectService) {
        return new CrudGqlService<>(amPermSubjectService);
    }

    @Bean
    @Fallback
    GqlService<AmRole.DTO, String> defaultAmRoleGqlService(AmRoleService amRoleService) {
        return new CrudGqlService<>(amRoleService);
    }

    @Bean
    @Fallback
    GqlService<AmRolePerm.DTO, String> defaultAmRolePermGqlService(AmRolePermService amRolePermService) {
        return new CrudGqlService<>(amRolePermService);
    }

    @Bean
    @Fallback
    GqlService<AmRoleSubject.DTO, String> defaultAmRoleSubjectGqlService(AmRoleSubjectService amRoleSubjectService) {
        return new CrudGqlService<>(amRoleSubjectService);
    }
}
