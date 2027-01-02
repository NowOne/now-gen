package com.nowone.web.chat;

import com.nowone.solutions.access.SolutionAccounts;
import java.util.List;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@ImportAutoConfiguration(SolutionAccounts.class)
@Import({
    ChatAssistant.class,
    ChatSession.class,
    ChatController.class,
    ChatSignals.class,
    ChatFiles.class,
    ChatPush.class,
    WebPushTransport.class
})
@EnableConfigurationProperties(EmployeeDirectory.class)
public class ChatWeb {
    @Bean
    ChatCardProvider yesNoView() {
        return () -> new ChatCardView(
                "YES_NO",
                1,
                "예·아니오 질문",
                List.of(new ChatCardView.Choice("예", "YES"), new ChatCardView.Choice("아니오", "NO")));
    }

    @Bean
    SecurityFilterChain chatLogin(HttpSecurity httpSecurity) throws Exception {
        return httpSecurity
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .formLogin(Customizer.withDefaults())
                .build();
    }

    @Bean
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
            name = "now.chat.tasks",
            havingValue = "true")
    LocalWorkProvider taskProvider(com.nowone.chat.persistence.ChatRepository chatRepository) {
        return new LocalWorkProvider(chatRepository, "TASK", "업무");
    }

    @Bean
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
            name = "now.chat.meetings",
            havingValue = "true")
    LocalWorkProvider meetingProvider(com.nowone.chat.persistence.ChatRepository chatRepository) {
        return new LocalWorkProvider(chatRepository, "MEETING", "일정");
    }

    @Bean
    ChatAssistantModel localAssistantModel() {
        return new LocalAssistantModel();
    }

    @Bean
    ChatAssistantModel.Policy assistantPolicy(
            List<ChatAssistantModel> models,
            @org.springframework.beans.factory.annotation.Value("${now.chat.assist-models:}") String policy) {
        var allowed =
                java.util.Arrays.stream(policy.split(",")).map(String::strip).toList();
        return actor -> {
            var matches = models.stream()
                    .filter(m -> allowed.contains(actor.company() + "/" + m.name()))
                    .toList();
            return matches.size() == 1 ? java.util.Optional.of(matches.getFirst()) : java.util.Optional.empty();
        };
    }
}
