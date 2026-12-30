package com.nowone.solutions.access;

import java.util.List;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

/** 솔루션이 등록한 사용자 저장소를 먼저 선택하고, 없을 때만 계정 설정을 읽는다. */
@AutoConfigureBefore(UserDetailsServiceAutoConfiguration.class)
@Import(AccountController.class)
@EnableConfigurationProperties(SolutionAccounts.Settings.class)
public class SolutionAccounts {
    public enum Role {
        READER,
        EDITOR
    }

    @ConfigurationProperties("solution.access")
    public record Settings(List<Account> accounts) {}

    public record Account(String username, String password, Role role) {
        @Override
        public String toString() {
            return "Account[role=" + role + "]";
        }

        UserDetails toUser() {
            if (username == null
                    || !username.matches("[a-z0-9][a-z0-9_.-]{0,19}")
                    || role == null
                    || password == null
                    || !password.matches("\\$2[aby]\\$(?:0[4-9]|[12][0-9]|3[01])\\$[./A-Za-z0-9]{53}")) {
                throw new IllegalArgumentException("계정 ID, BCrypt 해시, READER 또는 EDITOR 권한을 지정해야 합니다.");
            }
            return User.withUsername(username)
                    .password(password)
                    .roles(role.name())
                    .build();
        }
    }

    @Bean
    @ConditionalOnMissingBean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @ConditionalOnMissingBean
    UserDetailsService userDetailsService(Settings settings) {
        if (settings.accounts() == null || settings.accounts().isEmpty()) {
            throw new IllegalArgumentException("solution.access.accounts 설정이 필요합니다.");
        }
        return new InMemoryUserDetailsManager(
                settings.accounts().stream().map(Account::toUser).toList());
    }
}
