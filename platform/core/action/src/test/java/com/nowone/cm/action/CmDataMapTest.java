package com.nowone.cm.action;

import static com.nowone.cm.action.support.CmExceptionAssert.assertErrorId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CmDataMapTest {

    @Test
    void getDataMap_isUnmodifiable() {
        CmDataMap map = CmDataMap.of(Map.of("a", 1));
        CmDataMap emptyMap = CmDataMap.of();

        // 데이터 유무와 관계없이 반환된 맵에 새 키를 추가할 수 없다.
        assertThat(emptyMap.getDataMap()).isEmpty();
        assertThrows(UnsupportedOperationException.class, () -> map.getDataMap().put("b", 2));
        assertThrows(
                UnsupportedOperationException.class, () -> emptyMap.getDataMap().put("b", 2));
    }

    @Test
    void get_name_class_typeMismatch_throwsCmException() {
        CmDataMap map = CmDataMap.of(Map.of("k", "text"));

        // 명시한 타입과 값의 타입이 다르면 진단에 키와 두 타입을 함께 남긴다.
        CmException exception =
                assertErrorId(CmErrorCode.TYPE_MISMATCH.getErrorId(), () -> map.get("k", Integer.class));
        assertThat(exception)
                .hasMessage("Attribute type mismatch. name=k, expected=java.lang.Integer, actual=java.lang.String");
    }

    @Test
    void getString_typeMismatch_throwsCmException() {
        CmDataMap map = CmDataMap.of(Map.of("k", 100));

        // 기본값 없는 문자열 조회는 문자열이 아닌 값을 명시적 타입 불일치로 거부한다.
        CmException exception = assertErrorId(CmErrorCode.TYPE_MISMATCH.getErrorId(), () -> map.getString("k"));
        assertThat(exception)
                .hasMessage("Attribute type mismatch. name=k, expected=java.lang.String, actual=java.lang.Integer");
    }

    @Test
    void getString_withNullDefault_typeMismatch_throwsCmException() {
        CmDataMap map = CmDataMap.of(Map.of("k", 100));

        // 기본값이 null이어도 String 타입을 검사하므로 ClassCastException이 새어 나오지 않는다.
        CmException exception = assertErrorId(CmErrorCode.TYPE_MISMATCH.getErrorId(), () -> map.getString("k", null));
        assertThat(exception)
                .hasMessage("Attribute type mismatch. name=k, expected=java.lang.String, actual=java.lang.Integer");
    }

    @Test
    void getString_withNonNullDefault_typeMismatch_returnsDefault() {
        CmDataMap map = CmDataMap.of(Map.of("k", 100));

        // null이 아닌 문자열 기본값이 있으면 타입 불일치 시 저장값 대신 기본값을 반환한다.
        assertThat(map.getString("k", "dflt")).isEqualTo("dflt");
    }

    @Test
    void getString_absent_returnsNullOrDefault() {
        CmDataMap map = CmDataMap.of(Map.of("k", "text"));

        // 없는 키는 기본값 없는 조회에서 null, 기본값을 지정한 조회에서 그 값을 반환한다.
        assertThat(map.getString("none")).isNull();
        assertThat(map.getString("none", "d")).isEqualTo("d");
    }

    @Test
    void get_nullDefault_rejectsNonNullValue() {
        CmDataMap map = CmDataMap.of(Map.of("k", 100));

        // 캐스트는 제네릭 오버로드를 선택하지만 런타임에 기대 타입을 전달하지는 않는다.
        CmException exception = assertErrorId(CmErrorCode.NULL_ERROR.getErrorId(), () -> map.get("k", (Integer) null));
        assertThat(exception).hasMessage("Null default value is not supported. Use get(name, Class). name=k");
    }

    @ParameterizedTest(name = "값이 없는 조회: {0}")
    @ValueSource(strings = {"absent", "storedNull"})
    void get_withoutValue_returnsNullOrDefault(String key) {
        CmDataMap map = CmDataMap.builder().attr("storedNull", null).build();

        // 누락 키와 명시적으로 null을 저장한 키는 각 오버로드에서 같은 결과를 낸다.
        assertThat(map.getString(key)).as("기본값 없는 문자열: %s", key).isNull();
        assertThat(map.getString(key, null)).as("null 문자열 기본값: %s", key).isNull();
        assertThat(map.getString(key, "d")).as("문자열 기본값: %s", key).isEqualTo("d");
        assertThat(map.get(key, String.class)).as("명시적 문자열 타입: %s", key).isNull();
        assertThat(map.get(key, (Integer) null)).as("null 제네릭 기본값: %s", key).isNull();
        assertThat(map.get(key, 0)).as("제네릭 기본값: %s", key).isZero();
    }

    @Test
    void getString_withStoredString_returnsStoredValueRegardlessOfDefault() {
        CmDataMap map = CmDataMap.of(Map.of("k", "text"));

        // 저장값이 문자열이면 기본값 유무와 관계없이 원래 값을 반환한다.
        assertThat(map.getString("k")).as("기본값 미지정").isEqualTo("text");
        assertThat(map.getString("k", null)).as("null 기본값").isEqualTo("text");
        assertThat(map.getString("k", "d")).as("문자열 기본값").isEqualTo("text");
    }

    @Test
    void get_name_class_compatibleType_returnsStoredValue() {
        CmDataMap map = CmDataMap.of(Map.of("k", 100));

        // 정확한 타입뿐 아니라 값을 받을 수 있는 상위 타입도 허용한다.
        assertThat(map.get("k", Integer.class)).as("정확한 타입").isEqualTo(100);
        assertThat(map.get("k", Number.class)).as("상위 타입").isEqualTo(100);
    }

    @ParameterizedTest(name = "null Class 거부: {0}")
    @ValueSource(strings = {"present", "absent", "storedNull"})
    void get_name_nullClass_rejectsBeforeLookup(String key) {
        CmDataMap map = CmDataMap.builder()
                .attr("present", 100)
                .attr("storedNull", null)
                .build();

        // 타입 검증이 값 조회보다 앞서므로 키가 없거나 저장값이 null이어도 거부한다.
        CmException exception =
                assertErrorId(CmErrorCode.NULL_ERROR.getErrorId(), () -> map.get(key, (Class<Integer>) null));
        assertThat(exception).as("null 타입 진단: %s", key).hasMessage("Class type must not be null. name=" + key);
    }

    @ParameterizedTest(name = "무캐스트 null의 Class 오버로드 선택: {0}")
    @ValueSource(strings = {"present", "absent"})
    void get_uncastNull_selectsClassOverload(String key) {
        CmDataMap map = CmDataMap.of(Map.of("present", 100));

        // Class 경로의 메시지로 두 오버로드를 구분한다. 키가 없어도 null 타입 검증은 수행된다.
        CmException exception = assertErrorId(CmErrorCode.NULL_ERROR.getErrorId(), () -> map.get(key, null));
        assertThat(exception).as("Class 오버로드 진단: %s", key).hasMessage("Class type must not be null. name=" + key);
    }

    @ParameterizedTest(name = "정수 기본값 조회: {0}")
    @CsvSource({"integer, 100", "string, 0"})
    void get_nonNullDefault_usesRuntimeType(String key, int expected) {
        CmDataMap map = CmDataMap.of(Map.of("integer", 100, "string", "text"));

        // 기본값의 런타임 타입과 호환되면 저장값, 아니면 기본값을 반환한다.
        assertThat(map.get(key, 0)).as("정수 기본값을 사용한 조회: %s", key).isEqualTo(expected);
    }

    @Test
    void get_name_returnsOriginalObject() {
        Object storedValue = new Object();
        CmDataMap map = CmDataMap.of(Map.of("k", storedValue));

        // 원시 조회는 타입 검사나 변환 없이 저장한 객체를 그대로 반환한다.
        assertThat(map.get("k")).isSameAs(storedValue);
    }

    @Test
    void constructor_defensivelyCopiesAndHandlesNull() {
        Map<String, Object> source = new HashMap<>();
        source.put("k", "original");
        CmDataMap map = new CmDataMap(source);

        // 원본에서 기존 값을 바꾸거나 새 키를 추가해도 생성 시점의 복사본에는 반영되지 않는다.
        source.put("k", "changed");
        source.put("added", 1);
        assertThat(map.getDataMap()).containsOnly(Map.entry("k", "original"));

        // null 원본으로 생성한 인스턴스도 비어 있으며 수정할 수 없다.
        CmDataMap nullSourceMap = CmDataMap.of((Map<String, Object>) null);
        assertThat(nullSourceMap.getDataMap()).isEmpty();
        assertThrows(
                UnsupportedOperationException.class,
                () -> nullSourceMap.getDataMap().put("added", 1));
    }

    @Test
    void of_emptySource_returnsEmptyUnmodifiableMap() {
        Map<String, Object> source = new HashMap<>();
        CmDataMap map = CmDataMap.of(source);

        // 빈 원본을 나중에 채워도 팩터리가 만든 맵은 계속 비어 있고 수정할 수 없다.
        source.put("added", 1);
        assertThat(map.getDataMap()).isEmpty();
        assertThrows(UnsupportedOperationException.class, () -> map.getDataMap().put("added", 1));
    }

    @Test
    void builder_defensivelyCopiesSourceAndBuildsSnapshot() {
        Map<String, Object> source = new HashMap<>(Map.of("k", "original"));
        CmDataMap.Builder builder = CmDataMap.builder(source);

        // 빌더에 입력한 맵을 바꿔도 빌드 결과에는 최초의 키와 값만 들어간다.
        source.put("k", "changed");
        source.put("sourceOnly", 1);
        CmDataMap map = builder.build();
        assertThat(map.getDataMap()).containsOnly(Map.entry("k", "original"));

        // 빌드 후에 빌더를 재사용해도 이미 만든 맵의 구조는 바뀌지 않는다.
        builder.attr("k", "new").attr("builderOnly", 2);
        assertThat(map.getDataMap()).containsOnly(Map.entry("k", "original"));
    }

    @Test
    void getDataMap_preservesMutableValueReference() {
        char[] characters = {'a', 'b'};
        CmDataMap map = CmDataMap.of(Map.of("characters", characters));
        Map<String, Object> dataMap = map.getDataMap();
        char[] storedCharacters = (char[]) dataMap.get("characters");

        // 맵 구조만 불변이다. 배열은 복사하거나 소거하지 않으므로 호출자가 수명과 변경을 관리한다.
        assertThat(storedCharacters).isSameAs(characters).containsExactly('a', 'b');
        characters[0] = 'z';
        assertThat((char[]) map.getDataMap().get("characters")).containsExactly('z', 'b');
    }
}
