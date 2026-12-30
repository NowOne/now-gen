package com.nowone.cm.util;

/** HTML 출력 문맥에 맞게 문자열을 이스케이프하는 유틸리티. */
public final class HtmlEscapeUtil {

    private HtmlEscapeUtil() {
        throw new AssertionError("No HtmlEscapeUtil instances");
    }

    /**
     * HTML 요소의 텍스트로 삽입할 문자열에서 마크업 특수 문자를 이스케이프한다.
     *
     * @param value 요소에 표시할 원본 문자열
     * @return 이스케이프한 텍스트. 원본이 {@code null}이면 빈 문자열
     */
    public static String escapeText(String value) {
        return escape(value, false);
    }

    /**
     * 따옴표로 감싼 HTML 속성 값에 넣을 문자열을 이스케이프한다. 백틱과 슬래시도 문자 참조로 변환한다.
     *
     * @param value 속성에 삽입할 원본 문자열
     * @return 이스케이프한 속성 값. 원본이 {@code null}이면 빈 문자열
     */
    public static String escapeAttribute(String value) {
        return escape(value, true);
    }

    private static String escape(String value, boolean attribute) {
        if (value == null || value.isEmpty()) {
            return "";
        }

        StringBuilder escaped = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '&' -> escaped.append("&amp;");
                case '<' -> escaped.append("&lt;");
                case '>' -> escaped.append("&gt;");
                case '"' -> escaped.append("&quot;");
                case '\'' -> escaped.append("&#39;");
                case '`' -> escaped.append(attribute ? "&#96;" : "`");
                case '/' -> escaped.append(attribute ? "&#47;" : "/");
                default -> escaped.append(ch);
            }
        }
        return escaped.toString();
    }
}
