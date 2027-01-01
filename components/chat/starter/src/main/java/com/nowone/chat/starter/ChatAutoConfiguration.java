package com.nowone.chat.starter;

import com.nowone.chat.persistence.ChatRepository;
import com.nowone.chat.service.*;
import com.nowone.chat.service.impl.DefaultChatService;
import com.nowone.chat.service.impl.YesNoCardHandler;
import java.util.List;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@AutoConfiguration
@EnableTransactionManagement
public class ChatAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    ChatNotifier chatNotifier(ApplicationEventPublisher applicationEventPublisher) {
        return applicationEventPublisher::publishEvent;
    }

    // 카드가 추가되어도 기존 예/아니오 타입은 유지하고 같은 이름으로 교체할 수 있게 한다.
    @Bean
    @ConditionalOnMissingBean(name = "yesNoCardHandler")
    ChatCardHandler yesNoCardHandler() {
        return new YesNoCardHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    ChatService chatService(
            ChatIdentity chatIdentity,
            ChatRepository chatRepository,
            ChatNotifier chatNotifier,
            List<ChatCardHandler> chatCardHandlers) {
        return new DefaultChatService(chatIdentity, chatRepository, chatNotifier, chatCardHandlers);
    }
}
