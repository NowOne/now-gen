package com.nowone.web.mvc.spring.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.nowone.web.cm.http.action.HtmlAction;
import com.nowone.web.mvc.cm.http.action.MenuHtmlAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.service.impl.CmCookieService;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class SolutionAssemblyTest {
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(CmWebMvcAutoConfiguration.class))
            .withUserConfiguration(AdminBeanConfig.class)
            .withBean("defaultAdminHttpModelService", HttpModelService.class, () -> mock(HttpModelService.class))
            .withBean("defaultPageTemplateHtmlHttpAction", HtmlAction.class, () -> mock(HtmlAction.class))
            .withBean("defaultAdminTemplateHtmlHttpAction", MenuHtmlAction.class, () -> mock(MenuHtmlAction.class));

    /** 기본 조립은 쿠키 경로만 바꾸더라도 보호 옵션과 엄격한 필드 매핑, 기존 화면 액션을 유지한다. */
    @Test
    void usesMvcDefaults() {
        context.withPropertyValues("ssx.cookie.default.path=/solution").run(app -> {
            assertThat(app).hasSingleBean(CmCookieService.class).hasSingleBean(ModelMapper.class);
            CmCookieService cookies = app.getBean(CmCookieService.class);
            assertThat(cookies.getDefaultPath()).isEqualTo("/solution");
            assertThat(cookies.isDefaultHttpOnly()).isTrue();
            assertThat(cookies.isDefaultSecure()).isTrue();
            assertThat(app.getBean(ModelMapper.class).getConfiguration().getMatchingStrategy())
                    .isSameAs(MatchingStrategies.STRICT);
            assertThat(app.getBean("adminTemplateHtmlHttpAction"))
                    .isSameAs(app.getBean("defaultAdminTemplateHtmlHttpAction"));
        });
    }

    /** 별도 솔루션이 같은 계약을 구현하면 공통 기본 빈은 중복 등록되지 않고 지정한 화면 액션만 선택된다. */
    @Test
    void usesSolutionOverrides() {
        ModelMapper mapper = new ModelMapper();
        CmCookieService cookies = new CmCookieService("example.org");
        MenuHtmlAction action = mock(MenuHtmlAction.class);
        context.withBean("solutionMapper", ModelMapper.class, () -> mapper)
                .withBean("solutionCookies", CmCookieService.class, () -> cookies)
                .withBean("solutionAction", MenuHtmlAction.class, () -> action)
                .withPropertyValues("bean.admin.template-action=solutionAction")
                .run(app -> {
                    assertThat(app.getBean(ModelMapper.class)).isSameAs(mapper);
                    assertThat(app.getBean(CmCookieService.class)).isSameAs(cookies);
                    assertThat(app.getBean("adminTemplateHtmlHttpAction")).isSameAs(action);
                });
    }

    /** 존재하지 않는 액션 이름은 기본 권한 정책으로 대체하지 않고 기동 단계에서 거부한다. */
    @Test
    void rejectsMissingAction() {
        context.withPropertyValues("bean.admin.template-action=missing")
                .run(app -> assertThat(app.getStartupFailure())
                        .hasRootCauseInstanceOf(IllegalStateException.class)
                        .hasStackTraceContaining("missing"));
    }
}
