/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.data.template;

import java.util.Map;
import org.apache.commons.text.StringSubstitutor;

/**
 * https://simplesolution.dev/java-substitute-a-string-in-java-by-replace-variables-map-to-template-string/ 참고
 * String templateString = "Hello ${username}, you have ${count:-0} messages.";
 * @author nowon
 *
 */
public class StringVarUtil {

    public static String replace(String template, Map<String, String> valuesMap) {
        return replace(template, valuesMap, false);
    }

    public static String replace(String template, Map<String, String> valuesMap, boolean isThrow) {

        return replace(template, valuesMap, "${", "}", isThrow);
    }

    public static String replace(
            final String template, final Map<String, String> valuesMap, final String prefix, final String suffix) {

        return replace(template, valuesMap, prefix, suffix, false);
    }

    public static String replace(
            final String template,
            final Map<String, String> valuesMap,
            final String prefix,
            final String suffix,
            boolean isThrow) {

        if (template == null) {
            return null;
        }

        // null 맵도 빈 맵처럼 기본값과 엄격 모드의 적용을 받는다.
        Map<String, String> replacementValues = valuesMap == null ? Map.of() : valuesMap;
        StringSubstitutor stringSubstitutor = new StringSubstitutor(replacementValues, prefix, suffix);

        stringSubstitutor.setEnableUndefinedVariableException(isThrow);

        return stringSubstitutor.replace(template);
    }
}
