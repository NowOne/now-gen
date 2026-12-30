package com.nowone.web.cm.http.action.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.nowone.web.cm.http.action.HttpActionRegistry;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.validation.Validator;

class AbstractHttpActionRegistryTest {

    @Test
    void resolvesAliasesAndValidatorsFromConstructionTimeCopies() {
        Validator registered = mock(Validator.class);
        Validator fallback = mock(Validator.class);
        Map<String, String> aliases = new HashMap<>(Map.of("sample-alias", "sample"));
        Map<String, Validator> validators = new HashMap<>(Map.of("sample", registered));
        HttpActionRegistry registry = new AbstractHttpActionRegistry(aliases, validators) {};

        // 생성 뒤 호출자의 두 맵을 변경해도 기존 등록 정보는 유지된다.
        aliases.put("sample-alias", "changed");
        validators.put("sample", fallback);

        assertThat(registry.getActionName("sample-alias")).isEqualTo("sample");
        assertThat(registry.getValidator("sample", fallback)).isSameAs(registered);
    }

    @Test
    void returnsOriginalNameAndFallbackValidatorForMissingEntries() {
        Validator fallback = mock(Validator.class);
        HttpActionRegistry registry = new AbstractHttpActionRegistry(null, null) {};

        // 매핑이 없으면 호출자가 건넨 조회 이름과 기본 검증기를 그대로 사용한다.
        assertThat(registry.getActionName("unmapped")).isEqualTo("unmapped");
        assertThat(registry.getValidator("unmapped", fallback)).isSameAs(fallback);
    }
}
