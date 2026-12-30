package com.nowone.cm.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class HttpHeaderUtil {

    private static final String BASIC_TYPE = "BASIC";
    private static final String BEARER_TYPE = "BEARER";

    private static final String BASIC_PREFIX = "Basic ";
    private static final String BEARER_PREFIX = "Bearer ";

    private HttpHeaderUtil() {
        throw new AssertionError("No HttpHeaderUtil instances");
    }

    public static List<String> parseAuthorization(String authorization) {
        if (StringCheck.isEmpty(authorization)) {
            return Collections.emptyList();
        }

        String value = authorization.trim();

        String[] basic = parseBasic(value);
        if (basic != null) {
            List<String> result = new ArrayList<>(3);
            result.add(BASIC_TYPE);
            result.add(basic[0]);
            result.add(basic[1]);
            return result;
        }

        String bearer = parseBearer(value);
        if (!StringCheck.isEmpty(bearer)) {
            List<String> result = new ArrayList<>(2);
            result.add(BEARER_TYPE);
            result.add(bearer);
            return result;
        }

        return Collections.singletonList(value);
    }

    /**
     * id:pw 값을 Base64로 인코딩한다.
     *
     * 예: user / pass -> dXNlcjpwYXNz
     */
    public static String toAuthBasic(String id, String pw) {
        String safeId = nullToEmpty(id);
        String safePw = nullToEmpty(pw);

        return Base64Util.toBase64(safeId + ":" + safePw);
    }

    /**
     * Authorization Basic 헤더 값을 만든다.
     *
     * 예: Basic dXNlcjpwYXNz
     */
    public static String toAuthorizationBasic(String id, String pw) {
        return BASIC_PREFIX + toAuthBasic(id, pw);
    }

    /**
     * Authorization Basic 값을 파싱한다.
     *
     * 성공: [id, password]
     * password가 없으면 [id, ""]
     * 실패: null
     */
    public static String[] parseBasic(String authorization) {
        if (StringCheck.isEmpty(authorization)) {
            return null;
        }

        String value = authorization.trim();

        if (!startsWithIgnoreCase(value, BASIC_PREFIX)) {
            return null;
        }

        String encoded = value.substring(BASIC_PREFIX.length()).trim();
        if (StringCheck.isEmpty(encoded)) {
            return null;
        }

        String decoded = Base64Util.base64ToString(encoded);
        if (decoded == null) {
            return null;
        }

        int idx = decoded.indexOf(':');
        if (idx < 0) {
            return new String[] {decoded, ""};
        }

        return new String[] {decoded.substring(0, idx), decoded.substring(idx + 1)};
    }

    /**
     * Authorization Bearer 값을 파싱한다.
     */
    public static String parseBearer(String authorization) {
        if (StringCheck.isEmpty(authorization)) {
            return null;
        }

        String value = authorization.trim();

        if (!startsWithIgnoreCase(value, BEARER_PREFIX)) {
            return null;
        }

        String token = value.substring(BEARER_PREFIX.length()).trim();
        return StringCheck.isEmpty(token) ? null : token;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static boolean startsWithIgnoreCase(String value, String prefix) {
        return value != null
                && prefix != null
                && value.length() >= prefix.length()
                && value.regionMatches(true, 0, prefix, 0, prefix.length());
    }
}
