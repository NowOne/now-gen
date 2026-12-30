package com.nowone.cm.event.abst;

import com.nowone.cm.event.EventListener;

/**
 * {@link EventListener} 의 템플릿 메서드 기반 추상 구현체.
 * <p>
 * 단일 진입점 {@link #on(AbstractEvent)} 은 {@code ADD}, {@code EDIT}, {@code REMOVE} 를
 * 각각 {@link #onAdded(AbstractEvent)}, {@link #onEdited(AbstractEvent)}, {@link #onRemoved(AbstractEvent)} 로
 * 전달한다. 하위 클래스는 {@code on} 을 구현하지 않고 필요한 콜백만 오버라이드해도 컴파일된다.
 * </p>
 * <p>
 * 하위 클래스가 진입점을 오버라이드하면 기본 구현 대신 해당 메서드가 실행된다.
 * 기본 진입점에는 {@code @Async}, {@code @Transactional}, {@code @TransactionalEventListener} 가 없다.
 * 오버라이드한 메서드는 이 애노테이션을 상속하지 않으므로 필요한 경우 각 구현체에서 직접 선언하고 유지한다.
 * </p>
 *
 * @param <E> 수신할 이벤트 타입
 * @author bds-cm
 * @since 1.0.0
 */
public abstract class AbstractEventListener<E extends AbstractEvent<?>> implements EventListener<E> {

    private static final String EVENT_TYPE_ADDED = "ADD";
    private static final String EVENT_TYPE_EDITED = "EDIT";
    private static final String EVENT_TYPE_REMOVED = "REMOVE";

    /** 별도 초기화 없이 리스너의 기본 상태를 구성한다. */
    public AbstractEventListener() {}

    /**
     * 이벤트의 유형에 맞는 콜백에 전달한다. 이벤트나 유형이 {@code null} 이거나
     * 지원하지 않는 유형이면 아무 동작도 하지 않는다.
     *
     * @param event 수신한 이벤트 또는 {@code null}
     */
    @Override
    public void on(E event) {
        if (event == null) {
            return;
        }

        switch (event.getEventType()) {
            case EVENT_TYPE_ADDED -> onAdded(event);
            case EVENT_TYPE_EDITED -> onEdited(event);
            case EVENT_TYPE_REMOVED -> onRemoved(event);
            case null, default -> {
                // 지원하지 않는 이벤트는 무시한다.
            }
        }
    }

    /**
     * 입력(Added) 유형 이벤트 수신 시 호출된다.
     * <p>
     * 기본 구현은 아무 동작도 하지 않는다.
     * </p>
     *
     * @param event 수신한 이벤트
     */
    protected void onAdded(E event) {
        // 하위 클래스에서 필요할 때만 구현한다.
    }

    /**
     * 수정(Edited) 유형 이벤트 수신 시 호출된다.
     * <p>
     * 기본 구현은 아무 동작도 하지 않는다.
     * </p>
     *
     * @param event 수신한 이벤트
     */
    protected void onEdited(E event) {
        // 하위 클래스에서 필요할 때만 구현한다.
    }

    /**
     * 삭제(Removed) 유형 이벤트 수신 시 호출된다.
     * <p>
     * 기본 구현은 아무 동작도 하지 않는다.
     * </p>
     *
     * @param event 수신한 이벤트
     */
    protected void onRemoved(E event) {
        // 하위 클래스에서 필요할 때만 구현한다.
    }
}
