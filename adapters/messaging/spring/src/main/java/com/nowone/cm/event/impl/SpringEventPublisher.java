package com.nowone.cm.event.impl;

import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.event.abst.AbstractEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service("springEventPublisher")
public class SpringEventPublisher implements EventPublisher {

    private final ApplicationEventPublisher publisher;

    public SpringEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public <E extends AbstractEvent<?>> void publish(E event) {
        publisher.publishEvent(event);
    }
}
