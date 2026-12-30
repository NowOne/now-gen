package com.nowone.cm.data.jpa.support;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.json.JsonUtil;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.FetchParent;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Criteria API Join / Fetch 경로 관리 및 Predicate 변환 지원.
 *
 * <p>값 변환은 fail-fast 정책이다. 인식할 수 없는 문자열이 전달되면 즉시
 * {@link IllegalArgumentException}을 던지며, 변환 실패를 조용히 무시하지 않는다.</p>
 */
public final class JpaCriteriaSupport {

    private JpaCriteriaSupport() {}

    /** strict 모드 파서. 인식할 수 없는 값은 즉시 예외를 던진다. */
    private static final Map<Class<?>, Function<String, Object>> PARSERS = new HashMap<>();

    static {
        Function<String, Object> stringParser = s -> s;
        Function<String, Object> booleanParser = JpaCriteriaSupport::parseBoolean;
        Function<String, Object> longParser = JpaCriteriaSupport::parseLong;
        Function<String, Object> intParser = JpaCriteriaSupport::parseInt;
        Function<String, Object> doubleParser = JpaCriteriaSupport::parseDouble;
        Function<String, Object> bigDecimalParser = JpaCriteriaSupport::parseBigDecimal;
        Function<String, Object> bigIntegerParser = JpaCriteriaSupport::parseBigInteger;
        Function<String, Object> uuidParser = JpaCriteriaSupport::parseUuid;
        Function<String, Object> instantParser = JpaCriteriaSupport::parseInstant;
        Function<String, Object> localDateParser = JpaCriteriaSupport::parseLocalDate;
        Function<String, Object> localDateTimeParser = JpaCriteriaSupport::parseLocalDateTime;
        Function<String, Object> zonedDateTimeParser = JpaCriteriaSupport::parseZonedDateTime;
        Function<String, Object> offsetDateTimeParser = JpaCriteriaSupport::parseOffsetDateTime;

        PARSERS.put(String.class, stringParser);
        PARSERS.put(Boolean.class, booleanParser);
        PARSERS.put(boolean.class, booleanParser);
        PARSERS.put(Long.class, longParser);
        PARSERS.put(long.class, longParser);
        PARSERS.put(Integer.class, intParser);
        PARSERS.put(int.class, intParser);
        PARSERS.put(Double.class, doubleParser);
        PARSERS.put(double.class, doubleParser);
        PARSERS.put(BigDecimal.class, bigDecimalParser);
        PARSERS.put(BigInteger.class, bigIntegerParser);
        PARSERS.put(UUID.class, uuidParser);
        PARSERS.put(Instant.class, instantParser);
        PARSERS.put(LocalDate.class, localDateParser);
        PARSERS.put(LocalDateTime.class, localDateTimeParser);
        PARSERS.put(ZonedDateTime.class, zonedDateTimeParser);
        PARSERS.put(OffsetDateTime.class, offsetDateTimeParser);
    }

    public static class Paths {
        private final Map<String, From<?, ?>> joins = new HashMap<>();
        private final Map<String, FetchParent<?, ?>> fetches = new HashMap<>();

        public Map<String, From<?, ?>> joins() {
            return joins;
        }

        public Map<String, FetchParent<?, ?>> fetches() {
            return fetches;
        }
    }

    /**
     * fetch/join 경로 계획.
     *
     * <ul>
     *   <li>{@code joins()} - 실제 SQL JOIN으로 만들어야 할 경로. predicate와 fetch가 모두 들어간다.</li>
     *   <li>{@code fetches()} - 즉시 로딩(fetch join) 대상 경로. {@code joins()}의 부분집합이다.</li>
     * </ul>
     *
     * <p>{@code joins()}에 포함된 경로 중 {@code fetches()}에도 있는 경로는
     * {@code ensureFetch()}만 호출하면 Hibernate가 JOIN과 fetch 그래프를 함께 만든다.
     * 별도로 {@code ensureJoin()}을 호출하면 동일한 association에 대해 중복 JOIN이
     * 발생하므로 호출 측에서 이를 피해야 한다.</p>
     */
    public static class FetchPlan {
        private final Map<String, JoinType> joins;
        private final Map<String, JoinType> fetches;

        public FetchPlan(Map<String, JoinType> joins, Map<String, JoinType> fetches) {
            this.joins = Collections.unmodifiableMap(new LinkedHashMap<>(joins));
            this.fetches = Collections.unmodifiableMap(new LinkedHashMap<>(fetches));
        }

        public Map<String, JoinType> joins() {
            return joins;
        }

        public Map<String, JoinType> fetches() {
            return fetches;
        }
    }

    /* =====================================================
     * public factory
     * ===================================================== */

    public static <E> Paths createPaths() {
        return new Paths();
    }

    /**
     * 이 검색 조건이 실제 WHERE 절 평가에서 생략되는지 판정한다.
     *
     * <p>조인 경로 계획({@link #extractPredicateJoinPaths(SearchParam)}), 조건 생성
     * ({@link #buildPredicate(CriteriaBuilder, Path, SearchColumn)}), 그리고 어댑터의 경로 해석
     * 단계가 모두 이 판정을 공유해야 한다. 조인 계획만 조건 생략을 인식하지 못하면 평가되지 않는
     * 연관 경로에 INNER JOIN이 먼저 만들어져, 연관이 없는 행이 결과에서 탈락할 수 있다.</p>
     *
     * <p>판정 기준: 컬럼이 없거나 비었으면 생략, 연산자가 없으면 생략하지 않는다(조건 생성이 예외로
     * 실패해야 하므로). {@code NULL}/{@code NOT_NULL}은 키워드가 필요 없어 생략하지 않는다. 그 밖의
     * 연산자는 키워드가 없거나 빈 문자열이면 생략한다. {@code IN}/{@code NOT_IN}의 <b>빈 집합</b>은
     * 생략이 아니라 집합 연산으로 평가한다(빈 {@code IN} → 거짓, 빈 {@code NOT_IN} → 참). 이는 Java
     * {@code List}와 JSON {@code "[]"} 두 표현에 동일하게 적용된다.</p>
     *
     * @param searchColumn 판정할 검색 컬럼. {@code null}이면 생략으로 본다.
     * @return 조건이 평가되지 않고 생략되면 {@code true}
     */
    public static boolean isPredicateOmitted(SearchColumn searchColumn) {
        if (searchColumn == null) {
            return true;
        }
        if (StringCheck.isEmpty(searchColumn.getColumn())) {
            return true;
        }
        OpType opType = searchColumn.getOpType();
        if (opType == null) {
            // 연산자 누락은 생략이 아니라 오류다. 조건 생성 단계에서 예외로 드러나야 한다.
            return false;
        }
        if (opType == OpType.NULL || opType == OpType.NOT_NULL) {
            return false;
        }
        Object keyword = searchColumn.getKeyword();
        // 빈 집합은 생략하지 않는다. IN/NOT_IN의 빈 List·"[]"는 조건 생성 단계에서
        // 각각 거짓/참 술어로 평가된다. 키워드 자체가 없는 경우만 생략한다.
        return keyword == null || (keyword instanceof String text && StringCheck.isEmpty(text));
    }

    /**
     * 조건이 조회 경로의 값을 참조하지 않는 상수 술어인지 판정한다.
     *
     * <p>빈 집합({@code IN}/{@code NOT_IN})은 값 목록이 없어 경로를 읽지 않고 거짓/참으로만
     * 평가된다. 이런 조건에 조인을 계획하면 평가 결과와 무관하게 INNER JOIN이 만들어져,
     * 선택적(nullable) 연관이 없는 행이 탈락할 수 있다. 특히 빈 {@code NOT_IN}은 참(항등원)이므로
     * 행을 줄이면 승인된 빈 집합 의미가 깨진다. 따라서 상수 술어는 조인 계획에서 제외하고 경로
     * 해석도 하지 않는다.</p>
     *
     * @param searchColumn 판정할 검색 컬럼
     * @return 경로 값 없이 평가되는 상수 술어이면 {@code true}
     */
    public static boolean isPathIndependentPredicate(SearchColumn searchColumn) {
        if (isPredicateOmitted(searchColumn)) {
            return false;
        }
        OpType opType = searchColumn.getOpType();
        if (opType != OpType.IN && opType != OpType.NOT_IN) {
            return false;
        }
        Object keyword = searchColumn.getKeyword();
        if (keyword instanceof List<?> rawValues) {
            return rawValues.stream().allMatch(Objects::isNull);
        }
        if (keyword instanceof String text) {
            return JsonUtil.toStringList(text).isEmpty();
        }
        return false;
    }

    /**
     * WHERE 조건에 사용된 association 경로들을 추출한다.
     *
     * <p>{@code columnList}에서 {@code "a.b"} 형식의 컬럼을 찾아 직전 association 경로
     * (예: {@code "a"})를 중복 없이 모은다. 최상위 필드는 제외하며, 생략되는 조건
     * ({@link #isPredicateOmitted(SearchColumn)})과 경로 값을 참조하지 않는 상수 술어
     * ({@link #isPathIndependentPredicate(SearchColumn)})의 경로는 넣지 않는다.</p>
     */
    public static Set<String> extractPredicateJoinPaths(SearchParam searchParam) {
        if (searchParam == null) {
            return Collections.emptySet();
        }
        List<SearchColumn> columns = searchParam.allColumns().toList();
        if (columns == null || columns.isEmpty()) {
            return Collections.emptySet();
        }

        Set<String> paths = new LinkedHashSet<>();
        for (SearchColumn sc : columns) {
            if (sc == null || isPredicateOmitted(sc) || isPathIndependentPredicate(sc)) {
                continue;
            }
            String column = sc.getColumn();
            if (StringCheck.isEmpty(column)) {
                continue;
            }
            int lastIndex = column.lastIndexOf('.');
            if (lastIndex <= 0) {
                continue;
            }
            String joinName = column.substring(0, lastIndex);
            if (!"root".equals(joinName)) {
                paths.add(joinName);
            }
        }
        return paths;
    }

    /**
     * predicate 경로와 fetch 경로를 결합해 fetch join 정책을 적용한 {@link FetchPlan}을 만든다.
     *
     * <ul>
     *   <li>predicate 경로는 항상 {@code joins}에 포함된다 (기본 INNER).</li>
     *   <li>{@code fetchPaths}는 {@code allowFetch=true}일 때만 {@code fetches}에 포함된다.</li>
     *   <li>fetch 경로가 fetch 대상일 때는 {@code joins}에도 포함되어 SQL JOIN이 만들어진다.</li>
     *   <li>fetch 경로가 fetch 대상이 아니어도 {@code joins}에 포함되어 WHERE 절에서 사용할 수 있다.</li>
     *   <li>동일 경로가 predicate와 fetch 양쪽에 있을 때는 fetch의 JoinType이 우선한다.</li>
     * </ul>
     */
    public static FetchPlan buildFetchPlan(
            Collection<String> predicatePaths, Map<String, JoinType> fetchPaths, boolean allowFetch) {

        Map<String, JoinType> joins = new LinkedHashMap<>();

        if (fetchPaths != null) {
            for (Map.Entry<String, JoinType> e : fetchPaths.entrySet()) {
                String path = e.getKey();
                if (path == null || path.isEmpty() || "root".equals(path)) {
                    continue;
                }
                JoinType jt = e.getValue() != null ? e.getValue() : JoinType.LEFT;
                joins.put(path, jt);
            }
        }

        if (predicatePaths != null) {
            for (String path : predicatePaths) {
                if (path == null || path.isEmpty() || "root".equals(path)) {
                    continue;
                }
                joins.putIfAbsent(path, JoinType.INNER);
            }
        }

        Map<String, JoinType> fetches = new LinkedHashMap<>();
        if (allowFetch && fetchPaths != null) {
            for (Map.Entry<String, JoinType> e : fetchPaths.entrySet()) {
                String path = e.getKey();
                if (path == null || path.isEmpty() || "root".equals(path)) {
                    continue;
                }
                JoinType jt = e.getValue() != null ? e.getValue() : JoinType.LEFT;
                fetches.put(path, jt);
            }
        }

        return new FetchPlan(joins, fetches);
    }

    /* =====================================================
     * join fetch builder
     * ===================================================== */

    public static <E> void ensureJoin(Root<E> root, String path, JoinType joinType, Paths ctx) {
        traversePath(root, path, ctx.joins, (parent, part) -> ((From<?, ?>) parent).join(part, joinType));
    }

    public static <E> void ensureFetch(Root<E> root, String path, JoinType joinType, Paths ctx) {
        traversePath(root, path, ctx.fetches, (parent, part) -> parent.fetch(part, joinType));
    }

    private static final Pattern DOT_PATTERN = Pattern.compile("\\.");

    private static <T> void traversePath(T root, String path, Map<String, T> cache, BiFunction<T, String, T> creator) {
        if (StringCheck.isEmpty(path) || "root".equals(path)) return;

        T current = root;
        String[] parts = DOT_PATTERN.split(path);
        StringBuilder acc = new StringBuilder();

        for (String part : parts) {
            if (acc.length() > 0) acc.append(".");
            acc.append(part);

            String key = acc.toString();
            if (cache.containsKey(key)) {
                current = cache.get(key);
            } else {
                current = creator.apply(current, part);
                cache.put(key, current);
            }
        }
    }

    /* =====================================================
     * value parsing (predicate용)
     * ===================================================== */

    /**
     * raw 문자열을 path의 Java 타입에 맞게 변환한다. 변환 실패 시 즉시 예외를 던진다.
     * null 입력은 null을 반환한다.
     */
    public static Object parseSingleValue(Path<?> path, String raw) {
        if (path == null) {
            throw new IllegalArgumentException("path must not be null");
        }
        if (raw == null) {
            return null;
        }

        Class<?> type = path.getJavaType();
        if (type == null) {
            throw new IllegalArgumentException("Path has no Java type: " + path);
        }

        String value = raw.trim();

        Function<String, Object> parser = PARSERS.get(type);
        if (parser != null) {
            return parser.apply(value);
        }

        if (type.isEnum()) {
            return parseEnum(type, value);
        }

        throw new IllegalArgumentException(
                "Unsupported search value type " + type.getName() + " for value '" + raw + "'");
    }

    /**
     * Object keyword 오버로드. Number/Boolean은 그대로, String은 기존 {@link #parseSingleValue(Path, String)}로 위임.
     * H-5: int/long 키워드의 String 왕복 제거.
     */
    public static Object parseSingleValue(Path<?> path, Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number || raw instanceof Boolean) {
            return raw; // Integer/Long/BigDecimal 등 직접 사용
        }
        return parseSingleValue(path, raw.toString());
    }

    public static List<?> parseListValues(Path<?> path, String rawJsonArray) {
        if (path == null) {
            throw new IllegalArgumentException("path must not be null");
        }
        if (rawJsonArray == null || rawJsonArray.isBlank()) {
            return Collections.emptyList();
        }

        List<String> rawList = JsonUtil.toStringList(rawJsonArray);
        if (rawList == null || rawList.isEmpty()) {
            return Collections.emptyList();
        }

        List<Object> converted = new ArrayList<>(rawList.size());
        for (String raw : rawList) {
            converted.add(parseSingleValue(path, raw));
        }
        return converted;
    }

    /**
     * {@code IN}/{@code NOT_IN} 조건의 값을 두 표현(Java {@code List}, JSON 문자열)에서 같은
     * 타입 규칙으로 해석한다.
     *
     * <p>Java {@code List} 요소도 JSON 값과 동일한 경로 타입 파서를 거친다. 변환할 수 없는
     * 타입은 JSON 값과 같은 방식으로 {@link IllegalArgumentException}으로 거부하고, {@code null}
     * 요소는 평가 전에 제거한다. 남은 집합이 비면 빈 집합 정책(빈 {@code IN} → 거짓,
     * 빈 {@code NOT_IN} → 참)이 적용된다.</p>
     *
     * @param path 조회 경로. 값 변환의 타입 기준이다.
     * @param rawKeyword Java {@code List} 또는 JSON 배열 문자열
     * @return 정규화된 값 목록. 비어 있을 수 있다.
     */
    private static List<?> resolveListValues(Path<?> path, Object rawKeyword) {
        if (!(rawKeyword instanceof List<?> rawValues)) {
            return parseListValues(path, (String) rawKeyword);
        }
        List<Object> normalized = new ArrayList<>(rawValues.size());
        for (Object rawValue : rawValues) {
            if (rawValue == null) {
                continue;
            }
            normalized.add(parseSingleValue(path, String.valueOf(rawValue)));
        }
        return normalized;
    }

    /* =====================================================
     * strict type parsers
     * ===================================================== */

    private static Boolean parseBoolean(String value) {
        if (CmConst.YES.equalsIgnoreCase(value) || "true".equalsIgnoreCase(value)) {
            return Boolean.TRUE;
        }
        if (CmConst.NO.equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)) {
            return Boolean.FALSE;
        }
        throw new IllegalArgumentException("Invalid boolean value '" + value + "' (expected Y/N or true/false)");
    }

    private static Long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid long value '" + value + "'", e);
        }
    }

    private static Integer parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid int value '" + value + "'", e);
        }
    }

    private static Double parseDouble(String value) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid double value '" + value + "'", e);
        }
    }

    private static BigDecimal parseBigDecimal(String value) {
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid BigDecimal value '" + value + "'", e);
        }
    }

    private static BigInteger parseBigInteger(String value) {
        try {
            return new BigInteger(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid BigInteger value '" + value + "'", e);
        }
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid UUID value '" + value + "'", e);
        }
    }

    private static Instant parseInstant(String value) {
        try {
            return Instant.ofEpochMilli(Long.parseLong(value));
        } catch (NumberFormatException e) {
            try {
                return Instant.parse(value);
            } catch (DateTimeParseException ex) {
                throw new IllegalArgumentException("Invalid Instant value '" + value + "'", ex);
            }
        }
    }

    private static LocalDate parseLocalDate(String value) {
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Invalid LocalDate value '" + value + "' (expected ISO-8601 yyyy-MM-dd)", e);
        }
    }

    private static LocalDateTime parseLocalDateTime(String value) {
        try {
            return LocalDateTime.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid LocalDateTime value '" + value + "' (expected ISO-8601)", e);
        }
    }

    private static ZonedDateTime parseZonedDateTime(String value) {
        try {
            return ZonedDateTime.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid ZonedDateTime value '" + value + "' (expected ISO-8601)", e);
        }
    }

    private static OffsetDateTime parseOffsetDateTime(String value) {
        try {
            return OffsetDateTime.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid OffsetDateTime value '" + value + "' (expected ISO-8601)", e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object parseEnum(Class<?> enumType, String value) {
        Class<? extends Enum> type = (Class<? extends Enum>) enumType;
        for (Object constant : type.getEnumConstants()) {
            if (((Enum<?>) constant).name().equalsIgnoreCase(value)) {
                return constant;
            }
        }
        throw new IllegalArgumentException("Invalid enum value '" + value + "' for type " + enumType.getName());
    }

    /* =====================================================
     * comparable predicate (LT/LE/GT/GE)
     * ===================================================== */

    /**
     * Hibernate 6에서 p.as(Comparable.class) 같은 인터페이스 캐스팅은 예외가 날 수 있으므로
     * Expression 제네릭 캐스팅 방식으로 비교 연산을 구성한다.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Predicate buildComparablePredicate(CriteriaBuilder cb, Path<?> p, OpType op, Object keyword) {
        if (keyword == null) {
            throw new IllegalArgumentException("Missing keyword for comparable operator " + op + " on path " + p);
        }

        Object v = parseSingleValue(p, keyword);
        if (v == null) {
            throw new IllegalArgumentException("Null value for comparable operator " + op + " on path " + p);
        }

        if (!(v instanceof Comparable)) {
            throw new IllegalArgumentException("Not comparable type: " + p.getJavaType());
        }

        Expression<? extends Comparable> cp = (Expression<? extends Comparable>) p;
        Comparable cv = (Comparable) v;

        return switch (op) {
            case LT -> cb.lessThan(cp, cv);
            case LE -> cb.lessThanOrEqualTo(cp, cv);
            case GT -> cb.greaterThan(cp, cv);
            case GE -> cb.greaterThanOrEqualTo(cp, cv);
            default -> throw new IllegalArgumentException("Unsupported comparable operator: " + op);
        };
    }

    /* =====================================================
     * predicate builder
     * ===================================================== */

    public static <T extends Comparable<? super T>> Predicate buildPredicate(
            CriteriaBuilder cb, OpType op, Expression<T> e, Expression<T> v) {

        if (op == null) {
            throw new IllegalArgumentException("OpType must not be null");
        }

        return switch (op) {
            case LT -> cb.lessThan(e, v);
            case LE -> cb.lessThanOrEqualTo(e, v);
            case GT -> cb.greaterThan(e, v);
            case GE -> cb.greaterThanOrEqualTo(e, v);
            case LIKE -> {
                if (!e.getJavaType().equals(String.class)) {
                    throw new IllegalArgumentException("LIKE requires String path but was "
                            + e.getJavaType().getName());
                }
                yield cb.like(e.as(String.class), v.as(String.class));
            }
            default -> cb.equal(e, v);
        };
    }

    public static Predicate buildPredicate(CriteriaBuilder cb, Path<?> p, SearchColumn sc) {
        if (cb == null) {
            throw new IllegalArgumentException("CriteriaBuilder must not be null");
        }
        if (p == null) {
            throw new IllegalArgumentException("Path must not be null");
        }
        if (sc == null) {
            throw new IllegalArgumentException("SearchColumn must not be null");
        }

        String orgColumn = sc.getColumn();
        OpType op = sc.getOpType();
        Object rawKeyword = sc.getKeyword();

        if (StringCheck.isEmpty(orgColumn)) {
            return null;
        }
        if (op == null) {
            throw new IllegalArgumentException("OpType must not be null for column '" + orgColumn + "'");
        }

        // 조인 계획·경로 해석과 같은 생략 판정을 공유한다. Stage 1에서는 기존 계약
        // (Java 빈 List는 생략, JSON "[]"는 집합 연산으로 처리)을 그대로 유지한다.
        if (isPredicateOmitted(sc)) {
            return null;
        }

        return switch (op) {
            case LIKE -> cb.like(p.as(String.class), String.valueOf(rawKeyword));
            case LIKE_FIRST -> cb.like(p.as(String.class), "%" + rawKeyword);
            case LIKE_LAST -> cb.like(p.as(String.class), rawKeyword + "%");
            case LIKE_BOTH -> cb.like(p.as(String.class), "%" + rawKeyword + "%");

            case LT, LE, GT, GE -> buildComparablePredicate(cb, p, op, rawKeyword);

            case NOT_EQUAL -> cb.notEqual(p, parseSingleValue(p, rawKeyword));
            case NULL -> cb.isNull(p);
            case NOT_NULL -> cb.isNotNull(p);

            case IN -> {
                // 빈 집합 정책: Java List와 JSON "[]" 모두 빈 IN은 거짓 술어다.
                // AND 결합이면 0행으로 좁히고, OR 결합이면 다른 분기만 남겨 결과를 넓히지 않는다.
                List<?> values = resolveListValues(p, rawKeyword);
                yield values.isEmpty() ? cb.disjunction() : p.in(values);
            }
            case NOT_IN -> {
                // 빈 집합 정책: 빈 NOT_IN은 참 술어다. AND에서는 항등원이라 행을 줄이지 않고,
                // OR에서는 참이 되어 전체를 허용한다.
                List<?> values = resolveListValues(p, rawKeyword);
                yield values.isEmpty() ? cb.conjunction() : cb.not(p.in(values));
            }

            default -> cb.equal(p, parseSingleValue(p, rawKeyword));
        };
    }
}
