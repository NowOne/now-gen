package com.nowone.hr.graphql.controller;

import static org.mockito.Mockito.*;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.service.HrGroupMetaService;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.hr.service.HrProfileService;
import com.nowone.hr.service.HrUserMetaService;
import com.nowone.hr.service.HrUserService;
import com.nowone.share.inter.ShareModelInterService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;

class HrGraphqlAssemblyTest {
    static class Solution {
        @Bean
        @SuppressWarnings("unchecked")
        GqlService<HrUserMeta.DTO, String> solutionMetadata() {
            return mock(GqlService.class);
        }
    }

    private AnnotationConfigApplicationContext assemble(boolean customized) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.registerBean(HrGroupMetaService.class, () -> mock(HrGroupMetaService.class));
        context.registerBean(HrUserMetaService.class, () -> mock(HrUserMetaService.class));
        context.registerBean(HrUserService.class, () -> mock(HrUserService.class));
        context.registerBean(HrGroupService.class, () -> mock(HrGroupService.class));
        context.registerBean(HrGroupUserService.class, () -> mock(HrGroupUserService.class));
        context.registerBean(HrProfileService.class, () -> mock(HrProfileService.class));
        context.registerBean(LoggedInfoService.class, () -> mock(LoggedInfoService.class));
        context.registerBean(ShareModelInterService.class, () -> mock(ShareModelInterService.class));
        if (customized) context.register(Solution.class);
        context.register(HrGroupMetaQueryGqlController.class, HrUserMetaQueryGqlController.class);
        context.scan("com.nowone.hr.graphql.service");
        context.refresh();
        return context;
    }

    /** 같은 ID로 서로 다른 두 기본 조회를 호출해 DTO 타입별로 정확한 업무 서비스에 전달되는지 검사한다. */
    @Test
    void dispatchesByDto() {
        try (AnnotationConfigApplicationContext context = assemble(false)) {
            context.getBean(HrUserMetaQueryGqlController.class).get("same", null);
            context.getBean(HrGroupMetaQueryGqlController.class).get("same", null);
            verify(context.getBean(HrUserMetaService.class)).get("same");
            verify(context.getBean(HrGroupMetaService.class)).get("same");
        }
    }

    /** 별도 솔루션이 사용자 조회만 교체해도 그룹은 원래 업무 서비스를 사용해야 한다. */
    @Test
    void overridesOnlyOneDto() {
        try (AnnotationConfigApplicationContext context = assemble(true)) {
            context.getBean(HrUserMetaQueryGqlController.class).get("same", null);
            context.getBean(HrGroupMetaQueryGqlController.class).get("same", null);
            verify(context.getBean("solutionMetadata", GqlService.class)).get("same");
            verifyNoInteractions(context.getBean(HrUserMetaService.class));
            verify(context.getBean(HrGroupMetaService.class)).get("same");
        }
    }
}
