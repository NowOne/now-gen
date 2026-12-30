package com.nowone.common.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.common.inter.ConfigInterService;
import com.nowone.common.inter.ConfigLoginInterService;
import com.nowone.login.inter.LoginConfigInterService;
import com.nowone.share.inter.ShareModelInterService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfigInterServiceTest {

    private final ShareModelInterService shareModelInterService = mock(ShareModelInterService.class);
    private final LoginConfigInterService loginConfigInterService = mock(LoginConfigInterService.class);
    private final ConfigInterService company = new DefaultConfigInterService(shareModelInterService);
    private final ConfigLoginInterService login = new DefaultConfigLoginInterService(loginConfigInterService);

    /** 같은 키가 있어도 회사와 로그인 설정은 서로의 값이나 이전 요청의 값을 읽지 않는다. */
    @Test
    void resolvesEachSourceAtReadTime() {
        when(shareModelInterService.getConfig())
                .thenReturn(Map.of("limit", " 12 "))
                .thenReturn(Map.of("limit", "6"));
        when(loginConfigInterService.getConfig()).thenReturn(Map.of("limit", "3"));

        assertThat(company.getInt("limit")).isEqualTo(12);
        assertThat(login.getInt("limit")).isEqualTo(3);
        assertThat(company.getInt("limit")).isEqualTo(6);
    }

    /** 구분자에 정규식 문자를 쓰고 공백과 JSON을 섞어도 두 설정 원본은 동일한 형 변환 규칙을 따른다. */
    @Test
    void sharesScalarCollectionAndJsonConversions() {
        Map<String, String> values = Map.of(
                "list", "red | blue",
                "json", "{\"unit\":\"day\"}",
                "flag", "true",
                "decimal", "1.5",
                "long", "2147483648");
        when(shareModelInterService.getConfig()).thenReturn(values);
        when(loginConfigInterService.getConfig()).thenReturn(values);

        assertThat(company.getArrayString("list", "|")).containsExactly("red", "blue");
        assertThat(login.getListString("list", "\\|")).isEqualTo(List.of("red", "blue"));
        assertThat(company.getMap("json")).isEqualTo(Map.of("unit", "day"));
        assertThat(login.getMap("json")).isEqualTo(company.getMap("json"));
        assertThat(company.getBoolean("flag")).isTrue();
        assertThat(login.getDouble("decimal")).isEqualTo(1.5);
        assertThat(company.getLong("long")).isEqualTo(2147483648L);
    }

    /** 설정 자체가 없거나 명시적 null, 변환 불가 값이면 호출자가 지정한 기본값을 그대로 사용한다. */
    @Test
    void preservesFallbacks() {
        Map<String, String> values = new HashMap<>();
        values.put("unset", null);
        values.put("invalid", "not-a-number");
        when(shareModelInterService.getConfig()).thenReturn(null);
        when(loginConfigInterService.getConfig()).thenReturn(values);

        assertThat(company.get("missing", "default")).isEqualTo("default");
        assertThat(login.get("unset", "default")).isEqualTo("default");
        assertThat(login.getInt("invalid", 9)).isEqualTo(9);
        assertThat(login.getMap("invalid", values)).isSameAs(values);
        assertThat(company.getBoolean("missing", true)).isTrue();
        company.getListString("missing").add("changed");
        assertThat(company.getListString("missing")).isEmpty();
    }
}
