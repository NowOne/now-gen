package com.nowone.solutions.desk;

import com.nowone.chat.service.ChatNotifier;
import com.nowone.web.chat.ChatSignals;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 시험 전용 대체 경로. Spring 이벤트 버스를 통하지 않고 등록한 두 수신기에 순서대로 전달한다. */
@Configuration
@ConditionalOnProperty(name = "probe.direct", havingValue = "true")
class DirectDelivery {
    @Bean
    ChatNotifier directNotifier(ChatProbe chatProbe, ChatSignals chatSignals) {
        return changed -> {
            chatProbe.record(changed);
            chatSignals.changed(changed);
        };
    }
}
