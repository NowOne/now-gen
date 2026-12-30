package com.nowone.cm.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CamelSnakeUtilTest {

    @Test
    void toSnakePreservesNullAndEmptyInput() {
        // 소문자·대문자 변환 모두 없는 값과 빈 값을 구분해 그대로 반환한다.
        assertThat(CamelSnakeUtil.toSnake(null)).isNull();
        assertThat(CamelSnakeUtil.toSnake("")).isEmpty();
        assertThat(CamelSnakeUtil.toSnake(null, true)).isNull();
        assertThat(CamelSnakeUtil.toSnake("", true)).isEmpty();
    }

    @Test
    void toSnakeSplitsOriginalUppercaseLetters() {
        // 일반 카멜 표기에서 대문자 앞을 나누며 대문자 모드에서도 분리 위치는 같다.
        assertThat(CamelSnakeUtil.toSnake("userName")).isEqualTo("user_name");
        assertThat(CamelSnakeUtil.toSnake("userName", true)).isEqualTo("USER_NAME");
        // 약어는 묶지 않으며 첫 대문자 앞에는 밑줄을 추가하지 않는다.
        assertThat(CamelSnakeUtil.toSnake("userID")).isEqualTo("user_i_d");
        assertThat(CamelSnakeUtil.toSnake("URLValue")).isEqualTo("u_r_l_value");
    }

    @Test
    void toSnakePreservesExistingUnderscoresAndSpaces() {
        // 기존 컬럼명 변환과 호환되도록 후행·연속 밑줄과 공백을 정리하지 않는다.
        assertThat(CamelSnakeUtil.toSnake("user_")).isEqualTo("user_");
        assertThat(CamelSnakeUtil.toSnake("user__name")).isEqualTo("user__name");
        assertThat(CamelSnakeUtil.toSnake(" user name ")).isEqualTo(" user name ");
    }

    @Test
    void toCamelPreservesNullAndEmptyInput() {
        // 첫 글자를 대문자로 바꾸도록 요청해도 null과 빈 문자열은 그대로 반환한다.
        assertThat(CamelSnakeUtil.toCamel(null)).isNull();
        assertThat(CamelSnakeUtil.toCamel("")).isEmpty();
        assertThat(CamelSnakeUtil.toCamel(null, true)).isNull();
        assertThat(CamelSnakeUtil.toCamel("", true)).isEmpty();
    }

    @Test
    void toCamelRemovesTrailingAndSeparatorOnlyUnderscores() {
        // 후행 구분자는 다음 문자가 없어도 제거되며, 구분자만 있으면 결과가 비어 있다.
        assertThat(CamelSnakeUtil.toCamel("_")).isEmpty();
        assertThat(CamelSnakeUtil.toCamel("__")).isEmpty();
        assertThat(CamelSnakeUtil.toCamel("user_")).isEqualTo("user");
        assertThat(CamelSnakeUtil.toCamel("user_id_")).isEqualTo("userId");
        // 구분자를 제거해 결과가 비어도 첫 글자 대문자 변환에서 예외가 나지 않는다.
        assertThat(CamelSnakeUtil.toCamel("__", true)).isEmpty();
    }

    @Test
    void toCamelCapitalizesAfterUnderscores() {
        // 연속 구분자는 하나처럼 처리하고, 선행 구분자 뒤의 첫 글자도 대문자로 바꾼다.
        assertThat(CamelSnakeUtil.toCamel("user__name")).isEqualTo("userName");
        assertThat(CamelSnakeUtil.toCamel("_user")).isEqualTo("User");
        // 첫 글자 대문자 옵션의 유무에 따라 기본 카멜 표기와 첫 글자가 대문자인 표기를 구분한다.
        assertThat(CamelSnakeUtil.toCamel("user_name")).isEqualTo("userName");
        assertThat(CamelSnakeUtil.toCamel("user_name", true)).isEqualTo("UserName");
    }

    @Test
    void firstLetterConversionsPreserveNullAndEmptyInput() {
        // 첫 글자가 없는 입력에 대소문자 변환을 시도하지 않는다.
        assertThat(CamelSnakeUtil.toCapital(null)).isNull();
        assertThat(CamelSnakeUtil.toCapital("")).isEmpty();
        assertThat(CamelSnakeUtil.toLower(null)).isNull();
        assertThat(CamelSnakeUtil.toLower("")).isEmpty();
    }

    @Test
    void firstLetterConversionsPreserveTheRestOfTheString() {
        // 첫 글자만 바꾸고 이후 글자의 대소문자와 약어를 유지한다.
        assertThat(CamelSnakeUtil.toCapital("user")).isEqualTo("User");
        assertThat(CamelSnakeUtil.toLower("User")).isEqualTo("user");
        assertThat(CamelSnakeUtil.toCapital("userID")).isEqualTo("UserID");
        assertThat(CamelSnakeUtil.toLower("UserID")).isEqualTo("userID");
    }
}
