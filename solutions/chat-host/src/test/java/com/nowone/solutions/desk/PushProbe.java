package com.nowone.solutions.desk;

import com.nowone.chat.service.ChatNotifier;
import com.nowone.web.chat.PushTransport;
import java.net.URI;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.*;

@RestController
@ConditionalOnProperty(name = "probe.push", havingValue = "true")
public class PushProbe implements PushTransport {
    record Delivery(String name, String topic) {}

    private final List<Delivery> sent = new CopyOnWriteArrayList<>();

    public String publicKey() {
        return "probe";
    }

    public int send(URI endpoint, String topic) {
        String name = endpoint.getPath().substring(endpoint.getPath().lastIndexOf('/') + 1);
        sent.add(new Delivery(name, topic));
        if (name.equals("gone")) return 410;
        if (name.equals("fail")) throw new IllegalStateException("provider down");
        return name.equals("retry") && sent.size() == 1 ? 503 : 201;
    }

    @GetMapping("/api/deliveries")
    List<Delivery> deliveries() {
        return List.copyOf(sent);
    }

    @Bean
    @ConditionalOnProperty(name = "probe.drop", havingValue = "true")
    ChatNotifier offline() {
        return change -> {
            throw new IllegalStateException("delivery disabled");
        };
    }
}
