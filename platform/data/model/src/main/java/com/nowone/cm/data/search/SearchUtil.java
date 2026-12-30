package com.nowone.cm.data.search;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.util.json.JsonUtil;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SearchUtil {

    /**
     * 두 값(DTO 등)을 비교한다.
     *
     * @param a 비교 대상 좌변 값
     * @param b 비교 대상 우변 값
     * @return 비교 결과 음수·0·양수
     */
    public static int compare(Object a, Object b) {
        if (a instanceof Number && b instanceof Number) {
            return compareNumbers((Number) a, (Number) b);
        } else if (a instanceof String) {
            return ((String) a).compareTo(String.valueOf(b));
        } else {
            return String.valueOf(a).compareTo(String.valueOf(b));
        }
    }

    public static int compare(String a, String b) {
        return a.compareTo(b);
    }

    /**
     * 한 번의 로컬 검색에서만 사용할 IN·NOT_IN 후보를 준비한다.
     * 원본 조건은 변경하지 않으며 포함 조건이 없으면 원래 목록을 그대로 반환한다.
     */
    public static List<SearchColumn> prepareLocalColumns(List<SearchColumn> columns) {
        List<SearchColumn> prepared = null;
        for (int i = 0; i < columns.size(); i++) {
            SearchColumn column = columns.get(i);
            if (column == null || !isMembership(column.getOpType())) {
                continue;
            }
            if (prepared == null) {
                prepared = new ArrayList<>(columns);
            }
            prepared.set(i, new LocalInColumn(column));
        }
        return prepared == null ? columns : Collections.unmodifiableList(prepared);
    }

    private static boolean isMembership(OpType opType) {
        return opType == OpType.IN || opType == OpType.NOT_IN;
    }

    private static final class LocalInColumn extends SearchColumn {
        private static final long serialVersionUID = 1L;
        private transient Set<String> candidates;

        private LocalInColumn(SearchColumn column) {
            super(column.getColumn(), column.getKeyword(), column.getOpType());
        }

        private Set<String> candidates() {
            // 단축 평가로 건너뛴 조건은 파싱하지 않고 다음 조회에서는 원본 키워드를 다시 읽는다.
            if (candidates == null) {
                candidates = new HashSet<>(toStringList(getKeyword()));
            }
            return candidates;
        }
    }

    /** 로컬 조회에서 준비한 포함 조건은 첫 비교 이후 같은 후보 집합을 재사용한다. */
    public static boolean isWhere(Object value, SearchColumn column) {
        if (column instanceof LocalInColumn local) {
            return value != null && matchesMembership(value, local.candidates(), local.getOpType());
        }
        return isWhere(value, column.getKeyword(), column.getOpType());
    }

    private static boolean matchesMembership(Object value, Collection<String> candidates, OpType opType) {
        boolean contains = !candidates.isEmpty() && candidates.contains(String.valueOf(value));
        return opType == OpType.IN ? contains : !contains;
    }

    /**
     * H-5 / DATA-06: keyword를 String list로 변환한다.
     *
     * <p>입력 계약:
     * <ul>
     *   <li>{@code keyword == null} 또는 빈/공백 문자열: 빈 리스트 반환(NPE 방지)</li>
     *   <li>{@code List<?>}: 각 요소를 문자열로 변환한 리스트 반환</li>
     *   <li>{@code String}: JSON 배열 문자열로 파싱하되, 파싱 결과가 {@code null}이거나 잘못된 JSON이면 빈 리스트 반환</li>
     * </ul>
     */
    private static List<String> toStringList(Object keyword) {
        if (keyword == null) {
            return Collections.emptyList();
        }
        if (keyword instanceof List<?> list) {
            return stringifyElements(list);
        }
        if (keyword instanceof String raw) {
            String trimmed = raw.trim();
            if (trimmed.isEmpty()) {
                return Collections.emptyList();
            }
            try {
                return stringifyElements(JsonUtil.toObjectList(trimmed));
            } catch (RuntimeException ex) {
                return Collections.emptyList();
            }
        }
        return List.of(String.valueOf(keyword));
    }

    private static List<String> stringifyElements(List<?> values) {
        if (values == null || values.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> strings = new ArrayList<>(values.size());
        for (Object value : values) {
            strings.add(String.valueOf(value));
        }
        return strings;
    }

    /**
     * 문자열 패턴을 {@code LIKE} 규칙으로 평가한다.
     * DB collation이나 이스케이프 규칙의 동일성은 가정하지 않고 Java 문자열 기준으로 평가한다.
     */
    private static boolean matchesLike(String val, String kwStr) {
        if (val == null || kwStr == null) {
            return false;
        }

        // 단독 '%'는 모든 문자열과 일치 (substring 인덱스 예외 방지)
        if ("%".equals(kwStr)) {
            return true;
        }

        boolean startsWithPercent = kwStr.startsWith("%");
        boolean endsWithPercent = kwStr.endsWith("%");

        // 양끝 '%' (%abc%): 중간 부분 문자열 포함 여부 확인
        if (startsWithPercent && endsWithPercent) {
            String inner = kwStr.substring(1, kwStr.length() - 1);
            return matchesPartsInOrder(val, inner, 0);
        }

        // 선두 '%' (%abc): 접미 일치 확인
        if (startsWithPercent) {
            String suffix = kwStr.substring(1);
            return matchesSuffixWithWildcard(val, suffix);
        }

        // 후미 '%' (abc%): 접두 일치 확인
        if (endsWithPercent) {
            String prefix = kwStr.substring(0, kwStr.length() - 1);
            return matchesPrefixWithWildcard(val, prefix);
        }

        // 중간 '%' 포함 패턴 (예: a%b)
        if (kwStr.indexOf('%') >= 0) {
            return matchesPartsInOrder(val, kwStr, 0);
        }

        // 와일드카드가 없는 문자열은 동일 문자열일 때 일치
        return val.equals(kwStr);
    }

    private static boolean matchesPrefixWithWildcard(String val, String prefix) {
        int wildcard = prefix.indexOf('%');
        if (wildcard < 0) {
            return val.startsWith(prefix);
        }
        String firstPart = prefix.substring(0, wildcard);
        return val.startsWith(firstPart)
                && matchesPartsInOrder(val, prefix.substring(wildcard + 1), firstPart.length());
    }

    private static boolean matchesSuffixWithWildcard(String val, String suffix) {
        if (suffix.indexOf('%') < 0) {
            return val.endsWith(suffix);
        }
        String[] parts = suffix.split("%", -1);
        int searchLimit = val.length();
        for (int i = parts.length - 1; i >= 0; i--) {
            String part = parts[i];
            if (part.isEmpty()) {
                continue;
            }
            int idx = val.lastIndexOf(part, searchLimit - part.length());
            if (idx < 0) {
                return false;
            }
            if (i == parts.length - 1 && idx + part.length() != val.length()) {
                return false;
            }
            searchLimit = idx;
        }
        return true;
    }

    private static boolean matchesPartsInOrder(String val, String pattern, int cursor) {
        if (pattern.indexOf('%') < 0) {
            return val.indexOf(pattern, cursor) >= 0;
        }
        String[] parts = pattern.split("%", -1);
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            int idx = val.indexOf(part, cursor);
            if (idx < 0) {
                return false;
            }
            cursor = idx + part.length();
        }
        return true;
    }

    /**
     * keyword를 명시적 불리언 값으로 해석한다.
     * {@code null}이거나 {@code true}/{@code false}가 아닌 미정의 값은 {@code null}을 반환한다.
     */
    private static Boolean parseExplicitBoolean(Object keyword) {
        if (keyword instanceof Boolean b) {
            return b;
        }
        if (keyword == null) {
            return null;
        }
        String normalized = String.valueOf(keyword).trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case CmConst.TRUE -> Boolean.TRUE;
            case CmConst.FALSE -> Boolean.FALSE;
            default -> null;
        };
    }

    /**
     * where 조건 일치 여부를 판별한다.
     *
     * @param value 대상 값
     * @param keyword 비교 기준 키워드
     * @param opType 연산자 타입
     * @return 조건 일치 여부
     */
    public static boolean isWhere(Object value, Object keyword, OpType opType) {
        if (opType == null) {
            return false;
        }

        if (value == null) {
            return OpType.NULL == opType;
        } else {
            if (OpType.NOT_NULL == opType) {
                return true;
            }
        }

        if (isMembership(opType)) {
            return matchesMembership(value, toStringList(keyword), opType);
        }

        if (value instanceof Number) {
            int comparison = compareNumbers((Number) value, parseNumber(keyword));
            return switch (opType) {
                case EQUAL -> comparison == 0;
                case NOT_EQUAL -> comparison != 0;
                case LT -> comparison < 0;
                case LE -> comparison <= 0;
                case GT -> comparison > 0;
                case GE -> comparison >= 0;
                default -> false;
            };
        } else if (value instanceof Boolean) {
            boolean boolVal = (Boolean) value;
            Boolean expectedBool = parseExplicitBoolean(keyword);
            if (expectedBool == null) {
                return false;
            }
            return switch (opType) {
                case EQUAL -> boolVal == expectedBool;
                case NOT_EQUAL -> boolVal != expectedBool;
                default -> false;
            };
        } else {
            String val = value instanceof String ? (String) value : String.valueOf(value);
            String kwStr = keyword == null ? null : String.valueOf(keyword);

            switch (opType) {
                case EQUAL:
                    return kwStr != null && val.equals(kwStr);
                case NOT_EQUAL:
                    return kwStr == null || !val.equals(kwStr);
                case LIKE:
                    return matchesLike(val, kwStr);
                case LIKE_BOTH:
                    return kwStr != null && val.contains(kwStr);
                case LIKE_FIRST:
                    return kwStr != null && val.endsWith(kwStr);
                case LIKE_LAST:
                    return kwStr != null && val.startsWith(kwStr);
                case LT:
                    return kwStr != null && compare(val, kwStr) < 0;
                case LE:
                    return kwStr != null && compare(val, kwStr) <= 0;
                case GT:
                    return kwStr != null && compare(val, kwStr) > 0;
                case GE:
                    return kwStr != null && compare(val, kwStr) >= 0;
                default:
                    break;
            }
        }

        return false;
    }

    /**
     * 두 숫자를 비교한다.
     *
     * <p>비유한값은 기존 double 비교 정책을 유지한다. 정수형끼리는 직접 비교하고
     * 소수와 혼합 타입은 long 변환을 시도하지 않고 BigDecimal로 비교한다.
     */
    private static int compareNumbers(Number left, Number right) {
        // non-finite (NaN/Infinity) Double/Float은 BigDecimal 변환이 불가능하므로 double 비교
        if (left instanceof Double dl && !Double.isFinite(dl)
                || left instanceof Float fl && !Float.isFinite(fl)
                || right instanceof Double dr && !Double.isFinite(dr)
                || right instanceof Float fr && !Float.isFinite(fr)) {
            return Double.compare(left.doubleValue(), right.doubleValue());
        }

        if (isLongType(left) && isLongType(right)) {
            return Long.compare(left.longValue(), right.longValue());
        }
        if (left instanceof BigInteger l && right instanceof BigInteger r) {
            return l.compareTo(r);
        }
        return toBigDecimal(left).compareTo(toBigDecimal(right));
    }

    private static boolean isLongType(Number n) {
        return n instanceof Long || n instanceof Integer || n instanceof Short || n instanceof Byte;
    }

    /**
     * 유한 {@link Number}를 정밀도 보존을 위해 {@link BigDecimal}로 변환한다.
     */
    private static BigDecimal toBigDecimal(Number n) {
        if (n instanceof BigDecimal bd) {
            return bd;
        }
        if (n instanceof BigInteger bi) {
            return new BigDecimal(bi);
        }
        if (isLongType(n)) {
            return BigDecimal.valueOf(n.longValue());
        }
        return new BigDecimal(n.toString());
    }

    /**
     * 숫자 키워드는 타입별로 변환하고, null은 0으로, 그 외의 값은 문자열로 해석한다.
     */
    private static Number parseNumber(Object value) {
        if (value instanceof Number n) {
            return isLongType(n) || n instanceof BigInteger ? n : toBigDecimal(n);
        }
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value.toString());
    }
}
