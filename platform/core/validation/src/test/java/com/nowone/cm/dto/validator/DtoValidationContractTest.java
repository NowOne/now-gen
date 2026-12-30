package com.nowone.cm.dto.validator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.dto.validator.impl.CmCompositeValidator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DtoValidationContractTest {

    @Test
    void returnsNullWhenOptionalDataWasNotProvided() {
        ValidTarget<String> dtoOnly = new ValidTarget<>("current");
        ValidTarget<String> withPrevious = new ValidTarget<>("current", "previous");

        // 추가 데이터를 생략하는 두 생성 경로에서 선택 키 조회는 똑같이 null을 반환한다.
        assertThat(dtoOnly.<String>get("optional")).isNull();
        assertThat(withPrevious.<String>get("optional")).isNull();
        assertThat(withPrevious.otherDTO).isEqualTo("previous");
    }

    @Test
    void returnsTypedValueAndTreatsAbsentKeyAsOptional() {
        ValidTarget<String> target = new ValidTarget<>("current", null, Map.of("order", 7));

        // 맵을 제공한 소비자의 타입 지정 조회는 유지되며, 미등록 키도 선택 값으로 취급한다.
        assertThat(target.<Integer>get("order")).isEqualTo(7);
        assertThat(target.<Integer>get("optional")).isNull();
    }

    @Test
    void invokesValidatorsInRegistrationOrder() {
        List<String> calls = new ArrayList<>();
        CmValidator<String> first = (target, type) -> calls.add("first:" + target + ":" + type);
        CmValidator<String> second = (target, type) -> calls.add("second:" + target + ":" + type);
        CmCompositeValidator<String> composite = new CmCompositeValidator<>(List.of(first, second));

        // 조합기가 입력과 작업 유형을 바꾸지 않고 등록 순서대로 전달하는지 확인한다.
        composite.validate("sample", "edit");

        assertThat(calls).containsExactly("first:sample:edit", "second:sample:edit");
    }

    @Test
    void stopsAfterFirstFailureAndPropagatesTheSameException() {
        List<String> calls = new ArrayList<>();
        IllegalArgumentException expected = new IllegalArgumentException("validation failed");
        CmValidator<String> first = (target, type) -> calls.add("first");
        CmValidator<String> failing = (target, type) -> {
            calls.add("failing");
            throw expected;
        };
        CmValidator<String> last = (target, type) -> calls.add("last");
        CmCompositeValidator<String> composite = new CmCompositeValidator<>(first, failing, last);

        // 이미 실패한 대상은 이후 검증기로 전달하지 않으며, 첫 오류의 식별 정보도 그대로 유지한다.
        IllegalArgumentException actual =
                assertThrows(IllegalArgumentException.class, () -> composite.validate("sample", "edit"));

        assertThat(actual).isSameAs(expected);
        assertThat(calls).containsExactly("first", "failing");
    }
}
