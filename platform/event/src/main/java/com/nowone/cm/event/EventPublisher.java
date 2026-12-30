package com.nowone.cm.event;

import com.nowone.cm.event.abst.AbstractEvent;

/**
 * 도메인 이벤트를 발행하는 퍼블리셔의 추상화.
 * <p>
 * 구현체는 동기/비동기/메시지 큐 등 다양한 채널을 통해 이벤트를 전파할 수 있다.
 * 일반적으로 {@link com.nowone.cm.event.abst.AbstractEventListener} 와 1:N 으로 결합된다.
 * </p>
 *
 * @author bds-cm
 * @since 1.0.0
 */
public interface EventPublisher {

    /**
     * 이벤트를 발행한다.
     * <p>
     * 호출자는 발행 결과를 기다릴 필요가 없도록 비동기 정책을 채택할 수 있으나,
     * 그 여부는 구현체에 따라 다르다.
     * </p>
     *
     * @param event 발행할 도메인 이벤트 (불변)
     * @param <E>   구체 이벤트 타입
     */
    <E extends AbstractEvent<?>> void publish(E event);
}
