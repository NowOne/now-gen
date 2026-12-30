package com.nowone.cm.event.abst;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** 외부 컨텍스트 없이 기본 라우팅과 진입점 재정의 호환성을 검증한다. */
class AbstractEventListenerRoutingTest {

    /** 각 표준 유형은 대응 콜백만 정확히 한 번 호출하고, 원본 이벤트 참조를 전달한다. */
    @ParameterizedTest
    @ValueSource(strings = {"ADD", "EDIT", "REMOVE"})
    @DisplayName("표준 이벤트 유형은 대응 콜백 하나에 원본 이벤트를 전달한다")
    void listenerRoutesSupportedEventType(String eventType) {
        RecordingListener listener = new RecordingListener();
        TestEvent event = new TestEvent(eventType);

        listener.on(event);

        assertThat(listener.callbacks).containsExactly(eventType);
        assertThat(listener.receivedEvent).isSameAs(event);
    }

    /** 발행자가 식별자를 제공하지 않아도 한 이벤트의 모든 소비자는 같은 키를 읽는다. */
    @Test
    void stableTraceWithoutCallerMetadata() {
        TestEvent event = new TestEvent("ADD");
        assertThat(event.getTraceId()).isNotBlank().isEqualTo(event.getTraceId());
        assertThat(new TestEvent("ADD").getTraceId()).isNotEqualTo(event.getTraceId());
        assertThat(event.getParams()).isNull();
    }

    /** 빈 값, 알 수 없는 값, 대소문자가 다른 값 및 null 유형은 처리하지 않는다. */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"UNKNOWN", "add"})
    @DisplayName("지원하지 않는 이벤트 유형은 콜백을 호출하지 않는다")
    void listenerIgnoresUnsupportedEventType(String eventType) {
        RecordingListener listener = new RecordingListener();

        listener.on(new TestEvent(eventType));

        assertThat(listener.callbacks).isEmpty();
    }

    /** 이벤트 자체가 null이어도 예외를 던지거나 콜백을 호출하지 않는다. */
    @Test
    @DisplayName("null 이벤트는 예외 없이 무시한다")
    void listenerIgnoresNullEvent() {
        RecordingListener listener = new RecordingListener();

        listener.on(null);

        assertThat(listener.callbacks).isEmpty();
    }

    /** 기본 구현이면 등록 콜백을 호출할 유형으로 기존 재정의가 라우팅을 완전히 대체하는지 확인한다. */
    @Test
    @DisplayName("하위 클래스가 on을 재정의하면 기본 라우팅은 호출되지 않는다")
    void overriddenOnReplacesDefaultRouting() {
        OverridingListener overridingListener = new OverridingListener();
        RecordingListener listener = overridingListener;
        TestEvent event = new TestEvent("ADD");

        listener.on(event);

        assertThat(overridingListener.directlyReceivedEvents).containsExactly(event);
        assertThat(listener.callbacks).isEmpty();
    }

    /** 라우팅에 필요한 이벤트 유형만 주입하는 테스트 이벤트. */
    private static final class TestEvent extends AbstractEvent<Object> {

        private TestEvent(String eventType) {
            super(eventType, null, null, null);
        }

        @Override
        public String getTargetType() {
            return "RoutingTest";
        }

        @Override
        public String getTargetOid() {
            return "test-oid";
        }
    }

    /** 진입점을 재정의하지 않고 실제 호출된 콜백과 전달받은 이벤트를 기록한다. */
    private static class RecordingListener extends AbstractEventListener<TestEvent> {

        private final List<String> callbacks = new ArrayList<>();
        private TestEvent receivedEvent;

        /** 등록 콜백 호출을 기록한다. */
        @Override
        protected void onAdded(TestEvent event) {
            callbacks.add("ADD");
            receivedEvent = event;
        }

        /** 수정 콜백 호출을 기록한다. */
        @Override
        protected void onEdited(TestEvent event) {
            callbacks.add("EDIT");
            receivedEvent = event;
        }

        /** 삭제 콜백 호출을 기록한다. */
        @Override
        protected void onRemoved(TestEvent event) {
            callbacks.add("REMOVE");
            receivedEvent = event;
        }
    }

    /** 기존 방식으로 진입점을 직접 구현하되 기본 콜백의 호출 여부는 상위 픽스처로 기록한다. */
    private static final class OverridingListener extends RecordingListener {

        private final List<TestEvent> directlyReceivedEvents = new ArrayList<>();

        /** 상위 구현에 위임하지 않고 이벤트를 직접 받는다. */
        @Override
        public void on(TestEvent event) {
            directlyReceivedEvents.add(event);
        }
    }
}
