package com.nowone.cm.validate.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.exception.ValidatorErrorCode;
import com.nowone.cm.validate.impl.RepeatCountValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ValidParamDiagnosticsTest {

    @Test
    void paramDiagnosisContainsOnlyTypeName() {
        char[] value = "sample".toCharArray();
        ValidParam validParam = sampleBuilder(value).build();

        // 모든 필드를 채워도 진단 문자열은 고정되며, 검증용 값에는 그대로 접근할 수 있다.
        assertThat(validParam.toString()).isEqualTo("ValidParam");
        assertThat(validParam.getValue()).containsExactly(value);
    }

    @Test
    void builderDiagnosisContainsOnlyTypeName() {
        ValidParam.ValidParamBuilder builder = sampleBuilder("sample".toCharArray());

        // 새 빌더와 기존 객체에서 복사한 빌더 모두 타입 이름만 출력한다.
        assertThat(builder.toString()).isEqualTo("ValidParamBuilder");
        assertThat(builder.build().toBuilder().toString()).isEqualTo("ValidParamBuilder");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "sample.field")
    void repeatViolationReportsOnlyFieldAndThreshold(String fieldId) {
        String defaultFieldId = "sample.defaultField";
        String expectedFieldId = fieldId == null ? defaultFieldId : fieldId;
        RepeatCountValidator repeatCountValidator = new RepeatCountValidator(defaultFieldId);
        ValidParam validParam = ValidParam.builder()
                .nameMsgId(fieldId)
                .value("abbbc".toCharArray())
                .arg0("3")
                .build();

        // 임계값에 도달한 합성 입력으로 오류 분류와 진단 인자 순서를 확인한다.
        CmException exception = assertThrows(CmException.class, () -> repeatCountValidator.check(validParam));
        ValidatorErrorCode errorCode = ValidatorErrorCode.VALIDATOR_CHAR_REPEAT_COUNT_ERROR;
        assertThat(exception.getErrorId()).isEqualTo(errorCode.getErrorId());
        assertThat(exception.getMsgId()).isEqualTo(errorCode.getMsgId());
        assertThat(exception.getMsgNameId()).isEqualTo(expectedFieldId);
        assertThat(exception.getMsgArgs()).containsExactly(expectedFieldId, "3");
    }

    private static ValidParam.ValidParamBuilder sampleBuilder(char[] value) {
        return ValidParam.builder()
                .nameMsgId("sample.field")
                .value(value)
                .arg0("3")
                .arg1("sample.argument")
                .param("sample.key", "sample.metadata");
    }
}
