package com.nowone.cm.validate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.exception.ValidatorErrorCode;
import com.nowone.cm.validate.dto.ValidParam;
import com.nowone.cm.validate.impl.AlphaNumSpecialCharValidator;
import com.nowone.cm.validate.impl.CharContainValidator;
import com.nowone.cm.validate.impl.CharNotContainValidator;
import com.nowone.cm.validate.impl.ContinueCountValidator;
import com.nowone.cm.validate.impl.FirstEnglishCountValidator;
import com.nowone.cm.validate.impl.LowerCaseCountValidator;
import com.nowone.cm.validate.impl.MaxLengthValidator;
import com.nowone.cm.validate.impl.MinLengthValidator;
import com.nowone.cm.validate.impl.NumberCountValidator;
import com.nowone.cm.validate.impl.PatternValidator;
import com.nowone.cm.validate.impl.RepeatCountValidator;
import com.nowone.cm.validate.impl.SpecialCharCountValidator;
import com.nowone.cm.validate.impl.UpperCaseCountValidator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ValidatorContractTest {

    private static final String FIELD_ID = "sample.field";

    /** 중복 문자와 한글을 넣어 포함과 제외가 서로 반대이고 원래 정책값이 메시지에 유지되는지 확인한다. */
    @Test
    void checksCharacterMembershipWithOriginalArguments() {
        Validator required = new CharContainValidator(FIELD_ID);
        Validator forbidden = new CharNotContainValidator(FIELD_ID);
        String policy = "!!한";
        assertThat(required.check(param("Ab한", policy))).isTrue();
        assertThat(forbidden.check(param("Ab", policy))).isTrue();
        CmException absent =
                assertCmException(required, param("Ab", policy), ValidatorErrorCode.VALIDATOR_CHAR_CONTAIN_ERROR);
        CmException present =
                assertCmException(forbidden, param("Ab한", policy), ValidatorErrorCode.VALIDATOR_CHAR_NOT_CONTAIN_ERROR);
        assertThat(absent.getMsgArgs()).containsExactly(FIELD_ID, policy);
        assertThat(present.getMsgArgs()).containsExactly(FIELD_ID, policy);
    }

    /** 호출자가 지정한 필드명은 기본 이름보다 우선하며 규칙별 메시지 인자 개수와 임계값 표기를 유지한다. */
    @Test
    void preservesFieldOverrideAndErrorArguments() {
        ValidParam input = param("a!", "02").toBuilder().nameMsgId("custom").build();
        CmException tooFew =
                assertThrowsExactly(CmException.class, () -> new NumberCountValidator(FIELD_ID).check(input));
        assertThat(tooFew.getMsgNameId()).isEqualTo("custom");
        assertThat(tooFew.getMsgArgs()).containsExactly("custom", "02");
        CmException mismatch =
                assertThrowsExactly(CmException.class, () -> new PatternValidator(FIELD_ID).check(input));
        assertThat(mismatch.getMsgArgs()).containsExactly("custom");
        Validator allowed = new AlphaNumSpecialCharValidator(FIELD_ID);
        assertThat(allowed.check(param("a1!B", "!"))).isTrue();
        CmException invalid = assertCmException(
                allowed, param("a1!B", null), ValidatorErrorCode.VALIDATOR_ALPHA_NUM_SPECIAL_CHAR_ERROR);
        assertThat(invalid.getMsgArgs()).containsExactly(FIELD_ID, null);
    }

    @Test
    void lengthUsesUtf16UnitsAndIncludesThreshold() {
        Validator minimum = new MinLengthValidator(FIELD_ID);
        Validator maximum = new MaxLengthValidator(FIELD_ID);
        String value = "A\uD83D\uDE00";

        // 보조 평면 문자는 UTF-16 코드 단위 두 개를 차지하며, 길이 경계값은 허용한다.
        assertThat(minimum.check(param(value, "3"))).isTrue();
        assertThat(maximum.check(param(value, "3"))).isTrue();
        assertThat(minimum.check(param("", "0"))).isTrue();
        assertThat(maximum.check(param("", "0"))).isTrue();
        assertViolation(minimum, value, "4", ValidatorErrorCode.VALIDATOR_MIN_LENGTH_ERROR);
        assertViolation(maximum, value, "2", ValidatorErrorCode.VALIDATOR_MAX_LENGTH_ERROR);
    }

    @Test
    void prefixChecksOnlyAvailableAsciiLetters() {
        Validator prefix = new FirstEnglishCountValidator(FIELD_ID);

        // 입력이 임계값보다 짧으면 존재하는 문자만 검사하며, 비ASCII 문자는 영문으로 세지 않는다.
        assertThat(prefix.check(param("Az", "3"))).isTrue();
        assertThat(prefix.check(param("9", "0"))).isTrue();
        assertViolation(prefix, "Aé", "3", ValidatorErrorCode.VALIDATOR_FIRST_ENGLISH_COUNT_ERROR);
    }

    @Test
    void characterCountsIncludeThresholdAndUseExistingCharacterSets() {
        Validator lower = new LowerCaseCountValidator(FIELD_ID);
        Validator upper = new UpperCaseCountValidator(FIELD_ID);
        Validator number = new NumberCountValidator(FIELD_ID);
        Validator special = new SpecialCharCountValidator(FIELD_ID);
        String value = "aA1!éÉ١#";

        // 소문자·대문자·숫자는 ASCII만, 특수문자는 설정된 목록에 있는 문자만 센다.
        for (Validator validator : List.of(lower, upper, number, special)) {
            assertThat(validator.check(param(value, "1"))).isTrue();
        }
        assertViolation(lower, value, "2", ValidatorErrorCode.VALIDATOR_LOWER_CASE_COUNT_ERROR);
        assertViolation(upper, value, "2", ValidatorErrorCode.VALIDATOR_UPPER_CASE_COUNT_ERROR);
        assertViolation(number, value, "2", ValidatorErrorCode.VALIDATOR_NUMBER_COUNT_ERROR);
        assertViolation(special, value, "2", ValidatorErrorCode.VALIDATOR_SPECIAL_CHAR_COUNT_ERROR);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void nonpositiveCharacterCountsRemainDisabled(String threshold) {
        // 문자 개수 규칙을 직접 호출할 때 0 이하인 설정은 기존처럼 검사를 건너뛴다.
        List<Validator> validators = List.of(
                new LowerCaseCountValidator(FIELD_ID),
                new UpperCaseCountValidator(FIELD_ID),
                new NumberCountValidator(FIELD_ID),
                new SpecialCharCountValidator(FIELD_ID));
        for (Validator validator : validators) {
            assertThat(validator.check(param("", threshold))).isTrue();
        }
    }

    @Test
    void repeatedAndConsecutiveRunsRejectAtThreshold() {
        Validator repeated = new RepeatCountValidator(FIELD_ID);
        Validator consecutive = new ContinueCountValidator(FIELD_ID);

        // 끊어진 구간은 합산하지 않으며, 연속 구간이 임계값에 도달하면 기존 오류로 판정한다.
        assertThat(repeated.check(param("aabaa", "3"))).isTrue();
        assertThat(consecutive.check(param("ab!cd", "3"))).isTrue();
        assertViolation(repeated, "abb", "2", ValidatorErrorCode.VALIDATOR_CHAR_REPEAT_COUNT_ERROR);
        assertViolation(consecutive, "123", "3", ValidatorErrorCode.VALIDATOR_CHAR_CONTINUE_COUNT_ERROR);
    }

    @ParameterizedTest
    @ValueSource(strings = {"sample-number", "2147483648"})
    void invalidIntegerAndOverflowAreConfigurationErrors(String argument) {
        // 모든 수치 규칙은 안전한 구성 오류만 내보내며 파서의 예외를 원인으로 연결하지 않는다.
        List<Validator> validators = List.of(
                new MinLengthValidator(FIELD_ID),
                new MaxLengthValidator(FIELD_ID),
                new FirstEnglishCountValidator(FIELD_ID),
                new RepeatCountValidator(FIELD_ID),
                new ContinueCountValidator(FIELD_ID),
                new LowerCaseCountValidator(FIELD_ID),
                new UpperCaseCountValidator(FIELD_ID),
                new NumberCountValidator(FIELD_ID),
                new SpecialCharCountValidator(FIELD_ID));
        for (Validator validator : validators) {
            assertConfigurationError(validator, "abc", argument);
        }
    }

    @Test
    void outOfRangeThresholdsAreConfigurationErrorsEvenForEmptyInput() {
        // 길이와 접두사는 0부터, 반복과 연속 규칙은 2부터 유효하다.
        assertConfigurationError(new MinLengthValidator(FIELD_ID), "", "-1");
        assertConfigurationError(new MaxLengthValidator(FIELD_ID), "", "-1");
        assertConfigurationError(new FirstEnglishCountValidator(FIELD_ID), "", "-1");
        for (Validator validator : List.of(new RepeatCountValidator(FIELD_ID), new ContinueCountValidator(FIELD_ID))) {
            assertConfigurationError(validator, "", "-1");
            assertConfigurationError(validator, "", "0");
            assertConfigurationError(validator, "", "1");
        }
    }

    @Test
    void regexDistinguishesMismatchFromInvalidPolicySyntax() {
        Validator validator = new PatternValidator(FIELD_ID, ValidatorErrorCode.VALIDATOR_ALPHA_NUM_SPECIAL_CHAR_ERROR);
        Validator defaultValidator = new PatternValidator(FIELD_ID);
        String pattern = "[a-c]{2}";

        // 정상 정규식은 전체 문자열을 비교하며, 불일치는 지정된 오류 코드로 판정한다.
        assertThat(validator.check(param("ab", pattern))).isTrue();
        assertViolation(validator, "abc", pattern, ValidatorErrorCode.VALIDATOR_ALPHA_NUM_SPECIAL_CHAR_ERROR);
        assertViolation(defaultValidator, "abc", pattern, ValidatorErrorCode.VALIDATOR_PATTERN_ERROR);
        assertConfigurationError(validator, "ab", "[a-c");
    }

    @Test
    void requiredNullsKeepExistingErrorsBeforeParsing() {
        Validator minimum = new MinLengthValidator(FIELD_ID);
        Validator pattern = new PatternValidator(FIELD_ID);
        Validator special = new SpecialCharCountValidator(FIELD_ID);

        // 입력 값과 필수 인자 누락은 파싱보다 우선하며 기존 CmException 계약을 유지한다.
        ValidParam missingValue = ValidParam.builder().arg0("sample-number").build();
        assertCmException(minimum, missingValue, ValidatorErrorCode.VALIDATOR_VALUE_IS_NULL);
        assertViolation(minimum, "abc", null, ValidatorErrorCode.VALIDATOR_ARGUMENT_IS_NULL);
        assertViolation(pattern, "abc", null, ValidatorErrorCode.VALIDATOR_ARGUMENT_IS_NULL);
        ValidParam missingArg1 =
                ValidParam.builder().value(new char[] {'a'}).arg0("0").build();
        CmException exception = assertCmException(special, missingArg1, ValidatorErrorCode.VALIDATOR_ARGUMENT_IS_NULL);
        assertThat(exception.getMsgArgs()).containsExactly(FIELD_ID, "arg1");
    }

    private static ValidParam param(String value, String argument) {
        return ValidParam.builder()
                .value(value.toCharArray())
                .arg0(argument)
                .arg1("!?")
                .build();
    }

    private static void assertViolation(Validator validator, String value, String argument, ValidatorErrorCode code) {
        assertCmException(validator, param(value, argument), code);
    }

    private static CmException assertCmException(Validator validator, ValidParam param, ValidatorErrorCode code) {
        CmException exception = assertThrowsExactly(CmException.class, () -> validator.check(param));
        assertThat(exception.getErrorId()).isEqualTo(code.getErrorId());
        assertThat(exception.getMsgId()).isEqualTo(code.getMsgId());
        assertThat(exception.getMsgNameId()).isEqualTo(FIELD_ID);
        return exception;
    }

    private static void assertConfigurationError(Validator validator, String value, String argument) {
        IllegalArgumentException exception =
                assertThrowsExactly(IllegalArgumentException.class, () -> validator.check(param(value, argument)));
        assertThat(exception).hasMessageNotContaining(argument).hasNoCause();
    }
}
