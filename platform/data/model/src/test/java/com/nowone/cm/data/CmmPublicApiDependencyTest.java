package com.nowone.cm.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.f4b6a3.uuid.alt.GUID;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonWriter;
import com.nowone.cm.util.UuidUtil;
import com.nowone.cm.util.json.CustomizedObjectTypeAdapter;
import com.nowone.cm.util.json.GsonMapDeserializer;
import java.io.IOException;
import java.io.StringWriter;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * now-cm-cmm 의 공개 API 가 노출하는 외부 타입(Gson, uuid-creator) 을 이 모듈이 직접 선언하지 않아도
 * 사용할 수 있는지 확인한다.
 *
 * <p>now-cm-data 는 gson 과 uuid-creator 를 build.gradle 에 직접 선언하지 않는다. 이 테스트가 컴파일되고
 * 통과하는 사실 자체가 now-cm-cmm 이 해당 의존성을 api 로 공개한다는 계약의 증거가 된다.
 */
class CmmPublicApiDependencyTest {

    @Test
    void derivesVersion3UuidFromPublicGuidType() {
        UUID uuid = UuidUtil.v3(GUID.v4(), "now-cm-data");

        assertNotNull(uuid);
    }

    @Test
    void derivesVersion5UuidFromPublicGuidType() {
        UUID uuid = UuidUtil.v5(GUID.v4(), "now-cm-data");

        assertNotNull(uuid);
    }

    @Test
    void exposesTypeAdapterAsPublicGsonExtension() throws IOException {
        TypeAdapter<Object> adapter = new CustomizedObjectTypeAdapter();

        // Gson 은 Object 타입의 기본 어댑터를 덮어쓸 수 없으므로 어댑터를 직접 구동해 확인한다.
        StringWriter out = new StringWriter();
        JsonWriter writer = new JsonWriter(out);
        adapter.write(writer, Map.of("count", 1));
        writer.flush();

        assertTrue(out.toString().contains("count"));
    }

    @Test
    void exposesJsonDeserializerAsPublicGsonExtension() {
        JsonDeserializer<Map<String, Object>> deserializer = new GsonMapDeserializer();
        Gson gson =
                new GsonBuilder().registerTypeAdapter(Map.class, deserializer).create();

        Map<String, Object> parsed = gson.fromJson("{\"count\":1}", Map.class);

        // 이 역직렬화기는 정수를 Long 으로 유지하고 소수점 없는 숫자만 정수로 변환한다.
        assertInstanceOf(Long.class, parsed.get("count"));
        assertEquals(1L, parsed.get("count"));
    }
}
