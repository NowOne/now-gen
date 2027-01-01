package com.nowone.web.chat;

import com.nowone.solutions.access.SolutionAccounts;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@ImportAutoConfiguration(SolutionAccounts.class)
@Import({ChatSession.class, ChatController.class, ChatSignals.class})
@EnableConfigurationProperties(EmployeeDirectory.class)
public class ChatWeb {
    @Bean
    SecurityFilterChain chatLogin(HttpSecurity httpSecurity) throws Exception {
        return httpSecurity
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .formLogin(Customizer.withDefaults())
                .build();
    }
}
