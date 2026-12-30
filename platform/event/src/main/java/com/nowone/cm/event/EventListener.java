package com.nowone.cm.event;

import com.nowone.cm.event.abst.AbstractEvent;

/**
 * 도메인 이벤트를 수신하여 후처리를 수행하는 리스너의 추상화.
 * <p>
 * 일반적으로 {@link EventPublisher#publish(AbstractEvent)} 가 발행한 이벤트는
 * 하나 이상의 {@code EventListener} 구현체로 전달되며, 각 리스너는 자신의 책임
 * (예: 캐시 무효화, 알림 발송, 외부 시스템 동기화)을 처리한다.
 * </p>
 *
 * @param <E> 수신할 이벤트 타입
 * @author bds-cm
 * @since 1.0.0
 */
public interface EventListener<E extends AbstractEvent<?>> {

    /**
     * 이벤트를 수신하여 처리한다.
     * <p>
     * 구현체는 다음 사항을 고려해야 한다:</p>
     * <ul>
     *   <li>예외를 던지면 호출 측(퍼블리셔)의 트랜잭션/흐름에 영향을 줄 수 있다.</li>
     *   <li>멀티스레드 환경에서 {@code event} 를 변경해서는 안 된다(이벤트는 불변 객체).</li>
     * </ul>
     *
     * @param event 수신한 이벤트 (불변)
     */
    void on(E event);
}
