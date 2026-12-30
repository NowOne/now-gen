package com.nowone.cm.event.abst;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** 생성 허용과 소비 경계에서의 필수 필드 검증을 분리하는 계약을 검증한다. */
class AbstractEventTargetValidationTest {

    /** 대상 정보가 유효해도 이벤트 유형이 없거나 공백뿐이면 소비 경계 검증에 실패한다. */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t\n", "\u2003"})
    @DisplayName("누락되거나 공백뿐인 이벤트 유형은 유효하지 않다")
    void rejectsMissingOrBlankEventType(String eventType) {
        TestEvent event = new TestEvent(eventType, "Member", "member-1");

        assertThat(event.hasValidTarget()).isFalse();
    }

    /** 대상 유형만 무효인 이벤트를 생성할 수는 있지만 검증 결과는 거짓이어야 한다. */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t\n", "\u2003"})
    @DisplayName("누락되거나 공백뿐인 대상 유형은 유효하지 않다")
    void rejectsMissingOrBlankTargetType(String targetType) {
        TestEvent event = new TestEvent("ADD", targetType, "member-1");

        assertThat(event.hasValidTarget()).isFalse();
    }

    /** 대상 식별자만 비었거나 null 또는 공백뿐이어도 생성은 막지 않고 검증에서 걸러낸다. */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t\n", "\u2003"})
    @DisplayName("누락되거나 공백뿐인 식별자는 유효하지 않다")
    void rejectsMissingOrBlankTargetOid(String targetOid) {
        TestEvent event = new TestEvent("ADD", "Member", targetOid);

        assertThat(event.hasValidTarget()).isFalse();
    }

    /** 세 값에 모두 내용이 있으면 표준 라우팅에 없는 이벤트 유형도 검증을 통과한다. */
    @ParameterizedTest
    @ValueSource(strings = {"ADD", "CUSTOM"})
    @DisplayName("필수 필드가 채워지면 이벤트 유형의 종류와 무관하게 유효하다")
    void acceptsAllRequiredFields(String eventType) {
        TestEvent event = new TestEvent(eventType, "Member", "member-1");

        assertThat(event.hasValidTarget()).isTrue();
    }

    /** 검증 대상 필드를 정규화하지 않고 그대로 반환하는 테스트 이벤트. */
    private static final class TestEvent extends AbstractEvent<Object> {

        private final String targetType;
        private final String targetOid;

        private TestEvent(String eventType, String targetType, String targetOid) {
            super(eventType);
            this.targetType = targetType;
            this.targetOid = targetOid;
        }

        @Override
        public String getTargetType() {
            return targetType;
        }

        @Override
        public String getTargetOid() {
            return targetOid;
        }
    }
}
