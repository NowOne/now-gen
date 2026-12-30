package com.nowone.solutions.access;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

class SolutionAccountsTest {
    private final ApplicationContextRunner context =
            new ApplicationContextRunner().withConfiguration(AutoConfigurations.of(SolutionAccounts.class));

    @ComponentScan(basePackageClasses = SolutionAccess.class)
    static class PackageScan {}

    /** 공통 라이브러리가 클래스패스에 있어도 명시적으로 가져오지 않은 앱의 보안 정책은 그대로 유지한다. */
    @Test
    void doesNotActivateByPackageScan() {
        new ApplicationContextRunner()
                .withUserConfiguration(PackageScan.class)
                .run(app -> assertThat(app)
                        .doesNotHaveBean(SecurityFilterChain.class)
                        .doesNotHaveBean(UserDetailsService.class)
                        .doesNotHaveBean(AccountController.class));
    }

    /** 아무 계정도 지정하지 않은 배포는 기본 비밀번호 계정 없이 시작에 실패해야 한다. */
    @Test
    void requiresExplicitAccounts() {
        context.run(app -> assertThat(app.getStartupFailure())
                .hasRootCauseInstanceOf(IllegalArgumentException.class)
                .hasStackTraceContaining("solution.access.accounts"));
    }

    /** 진단 로그에 계정 설정을 출력해도 입력된 비밀번호나 해시가 노출되지 않는다. */
    @Test
    void omitsCredentialsFromDiagnostics() {
        String input = "diagnostic-test-only";
        var account = new SolutionAccounts.Account("editor", input, SolutionAccounts.Role.EDITOR);
        assertThat(new SolutionAccounts.Settings(List.of(account)).toString()).doesNotContain(input);
    }

    /** 평문이나 비용 범위를 벗어난 BCrypt 형식은 계정 생성 전에 거부한다. */
    @Test
    void rejectsInvalidCredentials() {
        for (String password : new String[] {"plaintext", "$2a$99$" + "A".repeat(53)}) {
            context.withPropertyValues(
                            "solution.access.accounts[0].username=editor",
                            "solution.access.accounts[0].password=" + password,
                            "solution.access.accounts[0].role=EDITOR")
                    .run(app -> assertThat(app.getStartupFailure())
                            .hasRootCauseInstanceOf(IllegalArgumentException.class)
                            .hasStackTraceContaining("BCrypt"));
        }
    }

    /** 별도 사용자 저장소를 공급한 솔루션에서는 계정 설정 없이 해당 구현 하나만 주입한다. */
    @Test
    void usesSolutionDirectory() {
        UserDetailsService directory = new InMemoryUserDetailsManager();
        context.withBean("directory", UserDetailsService.class, () -> directory).run(app -> {
            assertThat(app).hasSingleBean(UserDetailsService.class);
            assertThat(app.getBean(UserDetailsService.class)).isSameAs(directory);
        });
    }
}
