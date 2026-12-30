package com.nowone.common.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class AjaxGqlDTOTest {

    /** 읽기 전용 맵을 단건으로 담을 때 원본을 수정하지 않고 item 한 겹으로 감싼다. */
    @Test
    void wrapsReadOnlyItemWithoutSelfReference() {
        Map<String, Object> item = Map.of("oid", "u1");
        assertThat(new AjaxGqlDTO.Result(item, false).getData("item")).isSameAs(item);
        assertThat(new AjaxGqlDTO.Result(item, true).getData("oid")).isEqualTo("u1");
    }
}
