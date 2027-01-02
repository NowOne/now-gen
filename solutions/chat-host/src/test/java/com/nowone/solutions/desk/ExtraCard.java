package com.nowone.solutions.desk;

import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.service.ChatCardHandler;
import com.nowone.chat.service.ChatException;
import com.nowone.web.chat.ChatCardProvider;
import com.nowone.web.chat.ChatCardView;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** A2UI 표시 정의와 업무 처리기를 함께 설치하거나 제거하는 조립 시험. */
@Configuration
@ConditionalOnProperty(name = "probe.extension", havingValue = "true")
class ExtraCard {
    @Bean
    ChatCardProvider acknowledgementView(@Value("${probe.confirm:확인}") String confirm) {
        return () -> new ChatCardView("ACK", 1, "확인 요청", List.of(new ChatCardView.Choice(confirm, "ACK")));
    }

    @Bean
    ChatCardHandler acknowledgement() {
        return new ChatCardHandler() {
            @Override
            public boolean supports(String type, int version) {
                return "ACK".equals(type) && version == 1;
            }

            @Override
            public void validate(Content content) {
                if (content.body().length() > 500) throw new ChatException(ChatException.Code.INVALID);
            }

            @Override
            public void validateAnswer(Actor actor, Message message, String value) {
                if (actor.user().equals(message.sender())) throw new ChatException(ChatException.Code.DENIED);
                if (!"ACK".equals(value)) throw new ChatException(ChatException.Code.INVALID);
            }
        };
    }
}
