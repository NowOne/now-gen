package com.nowone.cm.event.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.SuperBuilder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 프레임워크 없이 이벤트의 생성과 메타데이터 보존 계약을 검증한다. */
class AbstractEventContractTest {

    /** 빌더와 원본 맵을 바꿔도 이미 생성된 이벤트에는 반영되지 않아야 한다. */
    @Test
    @DisplayName("빌더 메타데이터는 수정할 수 없고 원본 맵과 분리된다")
    void builderParamsAreImmutableAndNotShared() {
        TestEvent singleton =
                TestEvent.builder().eventType("ADD").param("k", "v").build();
        assertThat(singleton.getParams()).containsExactlyEntriesOf(Map.of("k", "v"));
        assertThatThrownBy(() -> singleton.getParams().put("k", "changed"))
                .isInstanceOf(UnsupportedOperationException.class);

        Map<String, Object> original = new LinkedHashMap<>();
        original.put("source", "original");
        TestEvent.TestEventBuilder<?, ?> builder =
                TestEvent.builder().eventType("ADD").param("k", "v").params(original);
        TestEvent event = builder.build();

        original.put("source", "changed");
        builder.clearParams().param("later", "new");

        assertThat(event.getParams()).containsExactlyInAnyOrderEntriesOf(Map.of("k", "v", "source", "original"));
        assertThatThrownBy(() -> event.getParams().put("k", "changed"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    /** 항목을 넣지 않은 빌더의 기본값은 null이 아닌 빈 맵이다. */
    @Test
    @DisplayName("빌더에 항목을 주지 않으면 빈 수정 불가 맵을 저장한다")
    void builderWithoutParamsStoresAnImmutableEmptyMap() {
        TestEvent event = TestEvent.builder().eventType("ADD").build();

        assertThat(event.getParams()).isNotNull().isEmpty();
        assertThatThrownBy(() -> event.getParams().put("k", "v")).isInstanceOf(UnsupportedOperationException.class);
    }

    /** 맵의 항목은 복사하되 값 객체의 참조와 null 값은 유지한다. */
    @Test
    @DisplayName("수동 생성자는 원본 맵과 분리된 얕은 수정 불가 복사본을 저장한다")
    void constructorParamsAreAnImmutableShallowSnapshot() {
        List<String> value = new ArrayList<>();
        Map<String, Object> original = new LinkedHashMap<>();
        original.put("k", value);
        original.put("nullable", null);
        TestEvent event = new TestEvent("ADD", null, null, original);

        original.put("k", "changed");
        original.remove("nullable");
        original.put("later", "new");

        assertThat(event.getParams()).hasSize(2).containsEntry("nullable", null).doesNotContainKey("later");
        assertThat(event.getParams().get("k")).isSameAs(value);
        assertThatThrownBy(() -> event.getParams().put("k", "changed"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    /** 수동 호출에서 메타데이터를 생략한 상태는 빌더와 다르게 null을 유지한다. */
    @Test
    @DisplayName("수동 생성자는 null 메타데이터를 그대로 저장한다")
    void constructorPreservesNullParams() {
        TestEvent event = new TestEvent("ADD", null, null, null);

        assertThat(event.getParams()).isNull();
    }

    /** 두 생성 경로 모두 변경 전후 DTO를 복사하지 않는다. */
    @Test
    @DisplayName("빌더와 수동 생성자는 변경 전후 DTO의 참조를 그대로 저장한다")
    void bothEntryPointsPreserveDtoReferences() {
        Map<String, Object> dto = new LinkedHashMap<>();
        Map<String, Object> beforeDTO = new LinkedHashMap<>();
        TestEvent built = TestEvent.builder()
                .eventType("EDIT")
                .dto(dto)
                .beforeDTO(beforeDTO)
                .build();
        TestEvent constructed = new TestEvent("EDIT", dto, beforeDTO, null);

        assertThat(built.getDto()).isSameAs(dto);
        assertThat(built.getBeforeDTO()).isSameAs(beforeDTO);
        assertThat(constructed.getDto()).isSameAs(dto);
        assertThat(constructed.getBeforeDTO()).isSameAs(beforeDTO);
    }

    /** 다른 유형으로 새 이벤트를 만들어도 기존 이벤트의 최종 유형 필드는 유지된다. */
    @Test
    @DisplayName("이벤트 유형은 최종 필드이며 빌더 재사용으로 바뀌지 않는다")
    void eventTypeRemainsFinalWhenBuilderIsReused() throws NoSuchFieldException {
        TestEvent.TestEventBuilder<?, ?> builder = TestEvent.builder().eventType("ADD");
        TestEvent added = builder.build();
        TestEvent edited = builder.eventType("EDIT").build();

        assertThat(Modifier.isFinal(
                        AbstractEvent.class.getDeclaredField("eventType").getModifiers()))
                .isTrue();
        assertThat(added.getEventType()).isEqualTo("ADD");
        assertThat(edited.getEventType()).isEqualTo("EDIT");
    }

    /** 변경 전후 DTO를 맵으로 표현하는 테스트 이벤트. */
    @SuperBuilder(toBuilder = true)
    static final class TestEvent extends AbstractEvent<Map<String, Object>> {

        /** 수동 생성 경로를 검증하기 위해 인자를 그대로 전달한다. */
        private TestEvent(
                String eventType, Map<String, Object> dto, Map<String, Object> beforeDTO, Map<String, Object> params) {
            super(eventType, dto, beforeDTO, params);
        }

        /** 테스트용 대상 유형을 반환한다. */
        @Override
        public String getTargetType() {
            return "ContractTest";
        }

        /** 테스트용 대상 식별자를 반환한다. */
        @Override
        public String getTargetOid() {
            return "test-oid";
        }
    }
}
