package com.nowone.cm.data.jpa.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchParam;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class JpaCriteriaSupportTest {

    enum Sample {
        A,
        B,
        C
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Path<?> mockPath(Class<?> type) {
        Path<?> mock = mock(Path.class);
        when(mock.getJavaType()).thenReturn((Class) type);
        return mock;
    }

    /* =====================================================
     * parseSingleValue - 성공 케이스
     * ===================================================== */

    @Test
    void parsesStringValueAsIs() {
        Path<?> path = mockPath(String.class);

        assertThat(JpaCriteriaSupport.parseSingleValue(path, "hello")).isEqualTo("hello");
        assertThat(JpaCriteriaSupport.parseSingleValue(path, " hello ")).isEqualTo("hello");
    }

    @Test
    void parsesBooleanAcceptingYNAndTrueFalse() {
        Path<?> path = mockPath(Boolean.class);

        assertThat(JpaCriteriaSupport.parseSingleValue(path, CmConst.YES)).isEqualTo(Boolean.TRUE);
        assertThat(JpaCriteriaSupport.parseSingleValue(path, CmConst.YES.toLowerCase()))
                .isEqualTo(Boolean.TRUE);
        assertThat(JpaCriteriaSupport.parseSingleValue(path, "true")).isEqualTo(Boolean.TRUE);
        assertThat(JpaCriteriaSupport.parseSingleValue(path, "TRUE")).isEqualTo(Boolean.TRUE);
        assertThat(JpaCriteriaSupport.parseSingleValue(path, CmConst.NO)).isEqualTo(Boolean.FALSE);
        assertThat(JpaCriteriaSupport.parseSingleValue(path, "false")).isEqualTo(Boolean.FALSE);
    }

    @Test
    void parsesAllSupportedNumericAndDateTypes() {
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(Long.class), "123"))
                .isEqualTo(123L);
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(long.class), "123"))
                .isEqualTo(123L);
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(Integer.class), "42"))
                .isEqualTo(42);
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(int.class), "42"))
                .isEqualTo(42);
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(Double.class), "1.5"))
                .isEqualTo(1.5d);
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(double.class), "1.5"))
                .isEqualTo(1.5d);
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(BigDecimal.class), "1.23"))
                .isEqualTo(new BigDecimal("1.23"));
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(BigInteger.class), "42"))
                .isEqualTo(BigInteger.valueOf(42));
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(UUID.class), "00000000-0000-0000-0000-000000000001"))
                .isEqualTo(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(LocalDate.class), "2025-01-02"))
                .isEqualTo(LocalDate.of(2025, 1, 2));
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(LocalDateTime.class), "2025-01-02T03:04:05"))
                .isEqualTo(LocalDateTime.of(2025, 1, 2, 3, 4, 5));
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(Instant.class), "0"))
                .isEqualTo(Instant.EPOCH);
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(ZonedDateTime.class), "2025-01-02T03:04:05Z"))
                .isEqualTo(ZonedDateTime.parse("2025-01-02T03:04:05Z"));
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(OffsetDateTime.class), "2025-01-02T03:04:05Z"))
                .isEqualTo(OffsetDateTime.parse("2025-01-02T03:04:05Z"));
    }

    @Test
    void parsesEnumCaseInsensitive() {
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(Sample.class), "a"))
                .isEqualTo(Sample.A);
        assertThat(JpaCriteriaSupport.parseSingleValue(mockPath(Sample.class), "B"))
                .isEqualTo(Sample.B);
    }

    /* =====================================================
     * parseSingleValue - fail-fast 케이스
     * ===================================================== */

    @Test
    void rejectsNullPath() {
        assertThatThrownBy(() -> JpaCriteriaSupport.parseSingleValue(null, "x"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("path");
    }

    @Test
    void returnsNullForNullRaw() {
        Path<?> path = mockPath(String.class);

        assertThat(JpaCriteriaSupport.parseSingleValue(path, null)).isNull();
    }

    @Test
    void rejectsInvalidBoolean() {
        Path<?> path = mockPath(Boolean.class);

        assertThatThrownBy(() -> JpaCriteriaSupport.parseSingleValue(path, "yes"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid boolean value 'yes'");
    }

    @Test
    void rejectsInvalidLong() {
        Path<?> path = mockPath(Long.class);

        assertThatThrownBy(() -> JpaCriteriaSupport.parseSingleValue(path, "abc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid long value 'abc'");
    }

    @Test
    void rejectsEmptyStringForNonStringType() {
        Path<?> path = mockPath(Long.class);

        assertThatThrownBy(() -> JpaCriteriaSupport.parseSingleValue(path, ""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsInvalidLocalDate() {
        Path<?> path = mockPath(LocalDate.class);

        assertThatThrownBy(() -> JpaCriteriaSupport.parseSingleValue(path, "2025/01/02"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid LocalDate");
    }

    @Test
    void rejectsInvalidUuid() {
        Path<?> path = mockPath(UUID.class);

        assertThatThrownBy(() -> JpaCriteriaSupport.parseSingleValue(path, "not-a-uuid"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid UUID value");
    }

    @Test
    void rejectsInvalidEnumValue() {
        assertThatThrownBy(() -> JpaCriteriaSupport.parseSingleValue(mockPath(Sample.class), "Z"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid enum value 'Z'");
    }

    @Test
    void rejectsUnsupportedType() {
        assertThatThrownBy(() -> JpaCriteriaSupport.parseSingleValue(mockPath(java.time.Period.class), "P1D"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported search value type");
    }

    /* =====================================================
     * parseListValues
     * ===================================================== */

    @Test
    void returnsEmptyListForNullInput() {
        Path<?> path = mockPath(String.class);

        assertThat(JpaCriteriaSupport.parseListValues(path, null)).isEmpty();
    }

    @Test
    void returnsEmptyListForBlankInput() {
        Path<?> path = mockPath(String.class);

        assertThat(JpaCriteriaSupport.parseListValues(path, "   ")).isEmpty();
    }

    @Test
    void convertsEachElementUsingPathType() {
        Path<?> path = mockPath(Integer.class);

        List<?> values = JpaCriteriaSupport.parseListValues(path, "[\"1\",\"2\",\"3\"]");

        assertThat(values).asList().containsExactlyElementsOf(List.of(1, 2, 3));
    }

    /* =====================================================
     * buildPredicate (SearchColumn)
     * ===================================================== */

    @Test
    void buildPredicateReturnsNullForEmptyColumn() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<?> path = mockPath(String.class);
        SearchColumn sc = new SearchColumn("", "x", OpType.EQUAL);

        assertThat(JpaCriteriaSupport.buildPredicate(cb, path, sc)).isNull();
    }

    @Test
    void buildPredicateReturnsNullForMissingKeyword() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<?> path = mockPath(String.class);
        SearchColumn sc = new SearchColumn("name", "", OpType.EQUAL);

        assertThat(JpaCriteriaSupport.buildPredicate(cb, path, sc)).isNull();
    }

    @Test
    void buildPredicateAllowsMissingKeywordForNullOperators() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<?> path = mockPath(String.class);
        SearchColumn sc = new SearchColumn("name", null, OpType.NULL);
        Predicate predicate = mock(Predicate.class);

        when(cb.isNull(path)).thenReturn(predicate);

        assertThat(JpaCriteriaSupport.buildPredicate(cb, path, sc)).isSameAs(predicate);
    }

    @Test
    void buildPredicateInWithEmptyListReturnsDisjunction() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<?> path = mockPath(String.class);
        SearchColumn sc = new SearchColumn("name", "[]", OpType.IN);
        Predicate predicate = mock(Predicate.class);

        when(cb.disjunction()).thenReturn(predicate);

        assertThat(JpaCriteriaSupport.buildPredicate(cb, path, sc)).isSameAs(predicate);
    }

    @Test
    void buildPredicateNotInWithEmptyListReturnsConjunction() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<?> path = mockPath(String.class);
        SearchColumn sc = new SearchColumn("name", "[]", OpType.NOT_IN);
        Predicate predicate = mock(Predicate.class);

        when(cb.conjunction()).thenReturn(predicate);

        assertThat(JpaCriteriaSupport.buildPredicate(cb, path, sc)).isSameAs(predicate);
    }

    @Test
    void buildPredicateInWithEmptyJavaListReturnsDisjunction() {
        // 승인된 빈 집합 정책: Java 빈 List의 IN도 JSON "[]"와 같이 거짓 술어다.
        // AND에서는 0행으로 좁히고 OR에서는 다른 분기를 살린다.
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<?> path = mockPath(String.class);
        SearchColumn sc = new SearchColumn("name", List.of(), OpType.IN);
        Predicate predicate = mock(Predicate.class);

        when(cb.disjunction()).thenReturn(predicate);

        assertThat(JpaCriteriaSupport.buildPredicate(cb, path, sc)).isSameAs(predicate);
    }

    @Test
    void buildPredicateNotInWithEmptyJavaListReturnsConjunction() {
        // 승인된 빈 집합 정책: 빈 NOT_IN은 참 술어다. AND에서는 항등원, OR에서는 참이다.
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<?> path = mockPath(String.class);
        SearchColumn sc = new SearchColumn("name", List.of(), OpType.NOT_IN);
        Predicate predicate = mock(Predicate.class);

        when(cb.conjunction()).thenReturn(predicate);

        assertThat(JpaCriteriaSupport.buildPredicate(cb, path, sc)).isSameAs(predicate);
    }

    @Test
    void buildPredicateNormalizesJavaListElementsToPathType() {
        // Java List 요소도 JSON 값과 같은 경로 타입 파서를 거친다.
        Collection<Object> values = captureInValues(
                mock(CriteriaBuilder.class),
                mockPath(Long.class),
                new SearchColumn("amount", List.of("1", 2), OpType.IN));

        assertThat(values).asList().containsExactly(1L, 2L);
    }

    @Test
    void buildPredicateRejectsUnconvertibleJavaListElement() {
        // 변환 불가능한 요소는 JSON 값과 같은 방식으로 예외로 거부한다.
        assertThatThrownBy(() -> JpaCriteriaSupport.buildPredicate(
                        mock(CriteriaBuilder.class),
                        mockPath(Long.class),
                        new SearchColumn("amount", List.of("not-a-number"), OpType.IN)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid long value");
    }

    @Test
    void buildPredicateRemovesNullElementsFromJavaList() {
        // null 요소는 평가 전에 제거되고, 남은 요소만 정규화된다.
        Collection<Object> values = captureInValues(
                mock(CriteriaBuilder.class),
                mockPath(Long.class),
                new SearchColumn("amount", java.util.Arrays.asList(null, 2), OpType.IN));

        assertThat(values).asList().containsExactly(2L);
    }

    @Test
    void buildPredicateAppliesEmptySetPolicyWhenAllJavaListElementsAreNull() {
        // null 제거 후 집합이 비면 빈 집합 정책(IN → 거짓)을 따른다.
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Predicate predicate = mock(Predicate.class);
        when(cb.disjunction()).thenReturn(predicate);

        Predicate result = JpaCriteriaSupport.buildPredicate(
                cb, mockPath(Long.class), new SearchColumn("amount", Collections.singletonList(null), OpType.IN));

        assertThat(result).isSameAs(predicate);
    }

    @Test
    void buildPredicateTreatsBooleanListAndJsonIdentically() {
        // 불리언 컬럼에서 Java List와 JSON 표현이 같은 변환 결과를 내야 한다.
        Collection<Object> fromList = captureInValues(
                mock(CriteriaBuilder.class),
                mockPath(Boolean.class),
                new SearchColumn("useYn", List.of("Y"), OpType.IN));
        Collection<Object> fromJson = captureInValues(
                mock(CriteriaBuilder.class), mockPath(Boolean.class), new SearchColumn("useYn", "[\"Y\"]", OpType.IN));

        assertThat(fromList).asList().containsExactly(Boolean.TRUE);
        assertThat(fromJson).asList().containsExactly(Boolean.TRUE);
    }

    @Test
    void buildPredicateTreatsEnumListAndJsonIdentically() {
        // 열거형 컬럼에서도 Java List와 JSON 표현의 변환 결과가 같아야 한다.
        Collection<Object> fromList = captureInValues(
                mock(CriteriaBuilder.class),
                mockPath(Sample.class),
                new SearchColumn("status", List.of("A"), OpType.IN));
        Collection<Object> fromJson = captureInValues(
                mock(CriteriaBuilder.class), mockPath(Sample.class), new SearchColumn("status", "[\"A\"]", OpType.IN));

        assertThat(fromList).asList().containsExactly(Sample.A);
        assertThat(fromJson).asList().containsExactly(Sample.A);
    }

    @Test
    void buildPredicateRejectsNullInputs() {
        Path<?> path = mockPath(String.class);
        SearchColumn sc = new SearchColumn("name", "x", OpType.EQUAL);

        assertThatThrownBy(() -> JpaCriteriaSupport.buildPredicate(null, path, sc))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> JpaCriteriaSupport.buildPredicate(mock(CriteriaBuilder.class), null, sc))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> JpaCriteriaSupport.buildPredicate(mock(CriteriaBuilder.class), path, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void buildPredicateRejectsBadNumericValue() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path<?> path = mockPath(Long.class);
        SearchColumn sc = new SearchColumn("amount", "not-a-number", OpType.EQUAL);

        assertThatThrownBy(() -> JpaCriteriaSupport.buildPredicate(cb, path, sc))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid long value");
    }

    @Test
    void buildPredicateFunctionRejectsNullOperator() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);

        assertThatThrownBy(() -> JpaCriteriaSupport.buildPredicate(cb, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("OpType");
    }

    @Test
    void buildPredicateFunctionRejectsLikeOnNonString() {
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        @SuppressWarnings("unchecked")
        jakarta.persistence.criteria.Expression<Long> e = mock(jakarta.persistence.criteria.Expression.class);
        @SuppressWarnings("unchecked")
        jakarta.persistence.criteria.Expression<Long> v = mock(jakarta.persistence.criteria.Expression.class);

        org.mockito.Mockito.doReturn(Long.class).when(e).getJavaType();

        assertThatThrownBy(() -> JpaCriteriaSupport.buildPredicate(cb, OpType.LIKE, e, v))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("LIKE requires String");
    }

    /**
     * IN 후보 값을 캡처해 정규화 결과를 돌려준다.
     *
     * @param cb 조건 빌더 대역
     * @param path 조회 경로 대역
     * @param sc 검색 조건
     * @return 정규화되어 {@code in}에 전달된 값 목록
     */
    @SuppressWarnings("unchecked")
    private static Collection<Object> captureInValues(CriteriaBuilder cb, Path<?> path, SearchColumn sc) {
        Predicate predicate = mock(Predicate.class);
        when(path.in(anyCollection())).thenReturn(predicate);

        assertThat(JpaCriteriaSupport.buildPredicate(cb, path, sc)).isSameAs(predicate);

        ArgumentCaptor<Collection<?>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(path).in(captor.capture());
        return (Collection<Object>) captor.getValue();
    }

    /* =====================================================
     * extractPredicateJoinPaths
     * ===================================================== */

    @Test
    void extractPredicatePathsReturnsEmptyForNullSearchParam() {
        assertThat(JpaCriteriaSupport.extractPredicateJoinPaths(null)).isEmpty();
    }

    @Test
    void extractPredicatePathsSkipsSingleFieldColumns() {
        SearchParam param = SearchParam.builder().addColumn("name", "x").build();

        assertThat(JpaCriteriaSupport.extractPredicateJoinPaths(param)).isEmpty();
    }

    @Test
    void extractPredicatePathsCollectsNestedAssociationPaths() {
        SearchParam param = SearchParam.builder()
                .addColumn("dept.region.code", "KR")
                .addColumn("dept.deptName", "Sales")
                .build();

        assertThat(JpaCriteriaSupport.extractPredicateJoinPaths(param)).containsExactly("dept.region", "dept");
    }

    @Test
    void extractPredicatePathsDeduplicatesSamePrefix() {
        SearchParam param = SearchParam.builder()
                .addColumn("dept.deptName", "Sales")
                .addColumn("dept.deptId", "D1")
                .build();

        assertThat(JpaCriteriaSupport.extractPredicateJoinPaths(param)).containsExactly("dept");
    }

    @Test
    void extractPredicatePathsSkipsEmptyAndNullColumns() {
        SearchColumn empty = new SearchColumn("", "x", OpType.EQUAL);

        SearchParam param = SearchParam.builder()
                .addColumn("name", "x")
                .columnList(new java.util.ArrayList<>(java.util.Arrays.asList(empty, null)))
                .build();

        assertThat(JpaCriteriaSupport.extractPredicateJoinPaths(param)).isEmpty();
    }

    @Test
    void extractPredicatePathsSkipsNestedFilterWithBlankKeyword() {
        // 승인된 §2 생략 정책: 키워드가 빈 중첩 조건은 평가되지 않으므로 조인 계획에도 없어야 한다.
        SearchParam param = SearchParam.builder()
                .addColumn("dept.deptName", "", OpType.EQUAL)
                .build();

        assertThat(JpaCriteriaSupport.extractPredicateJoinPaths(param)).isEmpty();
    }

    @Test
    void extractPredicatePathsSkipsNestedFilterWithEmptyJavaList() {
        // 빈 집합은 경로 값을 참조하지 않는 상수 술어이므로 조인 경로를 계획하지 않는다.
        // 조인을 만들면 참인 빈 NOT_IN이 연관 없는 행을 탈락시켜 승인된 의미가 깨진다.
        SearchParam param = SearchParam.builder()
                .addColumn("dept.deptOid", List.of(), OpType.IN)
                .build();

        assertThat(JpaCriteriaSupport.extractPredicateJoinPaths(param)).isEmpty();
    }

    @Test
    void extractPredicatePathsSkipsJsonEmptyArrayNestedFilter() {
        // JSON "[]"도 같은 상수 술어이므로 조인 경로를 계획하지 않는다.
        SearchParam param =
                SearchParam.builder().addColumn("dept.deptOid", "[]", OpType.IN).build();

        assertThat(JpaCriteriaSupport.extractPredicateJoinPaths(param)).isEmpty();
    }

    @Test
    void extractPredicatePathsKeepsEffectiveNestedFilter() {
        // 실제 평가되는 필터의 조인 경로는 그대로 유지되어야 한다.
        SearchParam param = SearchParam.builder()
                .addColumn("dept.deptName", "Sales", OpType.EQUAL)
                .build();

        assertThat(JpaCriteriaSupport.extractPredicateJoinPaths(param)).containsExactly("dept");
    }

    /* =====================================================
     * isPathIndependentPredicate
     * ===================================================== */

    @Test
    void isPathIndependentPredicateDetectsEmptySets() {
        // 빈 Java List와 JSON "[]"는 경로 없이 평가되는 상수 술어진다.
        assertThat(JpaCriteriaSupport.isPathIndependentPredicate(new SearchColumn("dept.oid", List.of(), OpType.IN)))
                .isTrue();
        assertThat(JpaCriteriaSupport.isPathIndependentPredicate(
                        new SearchColumn("dept.oid", List.of(), OpType.NOT_IN)))
                .isTrue();
        assertThat(JpaCriteriaSupport.isPathIndependentPredicate(new SearchColumn("dept.oid", "[]", OpType.NOT_IN)))
                .isTrue();
    }

    @Test
    void isPathIndependentPredicateDetectsAllNullElements() {
        // null 요소만 있는 List는 제거 후 빈 집합이 되므로 상수 술어다.
        assertThat(JpaCriteriaSupport.isPathIndependentPredicate(
                        new SearchColumn("dept.oid", Collections.singletonList(null), OpType.IN)))
                .isTrue();
    }

    @Test
    void isPathIndependentPredicateKeepsValueFilters() {
        // 값이 있는 조건과 IN이 아닌 연산자는 경로 값을 참조하므로 상수 술어가 아니다.
        assertThat(JpaCriteriaSupport.isPathIndependentPredicate(
                        new SearchColumn("dept.oid", List.of("D1"), OpType.IN)))
                .isFalse();
        assertThat(JpaCriteriaSupport.isPathIndependentPredicate(new SearchColumn("dept.oid", "[]", OpType.EQUAL)))
                .isFalse();
        assertThat(JpaCriteriaSupport.isPathIndependentPredicate(new SearchColumn("dept.oid", null, OpType.IN)))
                .isFalse();
    }

    /* =====================================================
     * isPredicateOmitted
     * ===================================================== */

    @Test
    void isPredicateOmittedTreatsMissingColumnAsOmitted() {
        assertThat(JpaCriteriaSupport.isPredicateOmitted(null)).isTrue();
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("", "x", OpType.EQUAL)))
                .isTrue();
    }

    @Test
    void isPredicateOmittedKeepsMissingOperatorEvaluated() {
        // 연산자 누락은 생략이 아니라 조건 생성 단계의 오류로 유지한다.
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("name", "x", null)))
                .isFalse();
    }

    @Test
    void isPredicateOmittedKeepsNullOperatorsWithoutKeyword() {
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.oid", null, OpType.NULL)))
                .isFalse();
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.oid", null, OpType.NOT_NULL)))
                .isFalse();
    }

    @Test
    void isPredicateOmittedTreatsBlankKeywordAsOmitted() {
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.name", "", OpType.EQUAL)))
                .isTrue();
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.name", "   ", OpType.LIKE)))
                .isTrue();
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.name", null, OpType.EQUAL)))
                .isTrue();
    }

    @Test
    void isPredicateOmittedKeepsEmptyJavaListEvaluated() {
        // 승인된 빈 집합 정책: 빈 List는 생략이 아니라 거짓(IN)/참(NOT_IN) 술어로 평가된다.
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.oid", List.of(), OpType.IN)))
                .isFalse();
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.oid", List.of(), OpType.NOT_IN)))
                .isFalse();
    }

    @Test
    void isPredicateOmittedTreatsMissingInKeywordAsOmitted() {
        // 키워드 자체가 없는 IN/NOT_IN은 빈 집합이 아니라 조건 없음이므로 생략을 유지한다.
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.oid", null, OpType.IN)))
                .isTrue();
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.oid", "  ", OpType.NOT_IN)))
                .isTrue();
    }

    @Test
    void isPredicateOmittedKeepsNonEmptyListAndJsonArrayEvaluated() {
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.oid", List.of("D1"), OpType.IN)))
                .isFalse();
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.oid", "[]", OpType.IN)))
                .isFalse();
        assertThat(JpaCriteriaSupport.isPredicateOmitted(new SearchColumn("dept.oid", "[]", OpType.NOT_IN)))
                .isFalse();
    }

    /* =====================================================
     * buildFetchPlan
     * ===================================================== */

    @Test
    void buildFetchPlanReturnsEmptyForEmptyInputs() {
        JpaCriteriaSupport.FetchPlan plan =
                JpaCriteriaSupport.buildFetchPlan(Collections.emptySet(), Collections.emptyMap(), true);

        assertThat(plan.joins()).isEmpty();
        assertThat(plan.fetches()).isEmpty();
    }

    @Test
    void buildFetchPlanJoinsPredicatePathsOnlyWhenFetchDisabled() {
        Set<String> predicates = Set.of("dept", "owner");
        Map<String, JoinType> fetches = Map.of("items", JoinType.LEFT);

        JpaCriteriaSupport.FetchPlan plan = JpaCriteriaSupport.buildFetchPlan(predicates, fetches, false);

        assertThat(plan.joins()).containsOnlyKeys("dept", "owner", "items");
        assertThat(plan.fetches()).isEmpty();
    }

    @Test
    void buildFetchPlanFetchesAndJoinsWhenAllowed() {
        Set<String> predicates = Set.of("dept");
        Map<String, JoinType> fetches = Map.of("items", JoinType.LEFT);

        JpaCriteriaSupport.FetchPlan plan = JpaCriteriaSupport.buildFetchPlan(predicates, fetches, true);

        assertThat(plan.joins()).containsOnlyKeys("dept", "items");
        assertThat(plan.fetches()).containsOnlyKeys("items");
    }

    @Test
    void buildFetchPlanFiltersRootAndNullPaths() {
        Set<String> predicates = new java.util.LinkedHashSet<>(java.util.Arrays.asList("root", null, "dept"));
        Map<String, JoinType> fetches = new java.util.LinkedHashMap<>();
        fetches.put("root", JoinType.LEFT);
        fetches.put(null, JoinType.LEFT);
        fetches.put("items", JoinType.LEFT);

        JpaCriteriaSupport.FetchPlan plan = JpaCriteriaSupport.buildFetchPlan(predicates, fetches, true);

        assertThat(plan.joins()).containsOnlyKeys("dept", "items");
        assertThat(plan.fetches()).containsOnlyKeys("items");
    }

    @Test
    void buildFetchPlanDefaultsNullJoinTypeToLeft() {
        Map<String, JoinType> fetches = new java.util.LinkedHashMap<>();
        fetches.put("dept", null);

        JpaCriteriaSupport.FetchPlan plan = JpaCriteriaSupport.buildFetchPlan(Collections.emptySet(), fetches, true);

        assertThat(plan.joins()).containsEntry("dept", JoinType.LEFT);
        assertThat(plan.fetches()).containsEntry("dept", JoinType.LEFT);
    }

    @Test
    void buildFetchPlanFetchJoinTypeWinsOverPredicateForSharedPath() {
        Set<String> predicates = Set.of("dept");
        Map<String, JoinType> fetches = Map.of("dept", JoinType.LEFT);

        JpaCriteriaSupport.FetchPlan plan = JpaCriteriaSupport.buildFetchPlan(predicates, fetches, true);

        assertThat(plan.joins()).containsEntry("dept", JoinType.LEFT);
        assertThat(plan.fetches()).containsEntry("dept", JoinType.LEFT);
    }
}
