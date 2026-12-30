package com.nowone.cm.validate.dto;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Singular;

@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class ValidParam {

    private String nameMsgId; // nameMsgId;
    private char[] value;
    private String arg0;
    private String arg1;

    @Singular("param")
    private Map<String, String> paramMap;

    public ValidParam(char[] value) {
        this(value, null);
    }

    public ValidParam(char[] value, String nameMsgId) {
        this.value = value;
        this.nameMsgId = nameMsgId;
    }

    /** 검증 값과 정책 인자를 진단 문자열에 포함하지 않는다. */
    @Override
    public String toString() {
        return "ValidParam";
    }

    /** 빌더 API는 Lombok이 생성하며 진단 문자열만 직접 정의한다. */
    public static class ValidParamBuilder {

        @Override
        public String toString() {
            return "ValidParamBuilder";
        }
    }
}
