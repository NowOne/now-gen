package com.nowone.cm.util;

import java.io.ByteArrayOutputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public final class UrlUtil {

    private UrlUtil() {
        // util class
    }

    /**
     * JavaScript {@code encodeURIComponent} 스타일로 UTF-8 컴포넌트를 인코딩한다.
     * 공백은 {@code %20}으로 바꾸고 {@code !'()*~}는 인코딩하지 않는다. 전체 URL 경로 인코더가 아니다.
     *
     * @param s 인코딩할 컴포넌트
     * @return 인코딩 결과. 입력이 {@code null}이면 {@code null}을 반환한다.
     */
    public static String encodeURIComponent(String s) {
        if (s == null) {
            return null;
        }

        return URLEncoder.encode(s, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("%21", "!")
                .replace("%27", "'")
                .replace("%28", "(")
                .replace("%29", ")")
                .replace("%7E", "~");
    }

    public static Map<String, String> queryStringToMap(String query) {
        Map<String, String> map = new LinkedHashMap<>();
        mergeQueryString(map, query);
        return map;
    }

    private static void mergeQueryString(Map<String, String> map, String query) {
        if (StringCheck.isEmpty(query)) {
            return;
        }

        String value = query.trim();
        if (value.startsWith("?")) {
            value = value.substring(1);
        }

        if (value.isEmpty()) {
            return;
        }

        for (String pair : value.split("&")) {
            if (pair == null || pair.length() == 0) {
                continue;
            }

            int index = pair.indexOf('=');
            if (index < 0) {
                String name = decode(pair);
                if (name != null) {
                    map.put(name, "");
                }
            } else {
                String name = decode(pair.substring(0, index));
                String paramValue = decode(pair.substring(index + 1));

                if (name != null && paramValue != null) {
                    map.put(name, paramValue);
                }
            }
        }
    }

    public static Map<String, String> queryStringToMap(String query, Map<String, String> queryMap) {
        Map<String, String> map = queryStringToMap(query);

        if (queryMap != null && !queryMap.isEmpty()) {
            map.putAll(queryMap);
        }

        return map;
    }

    /**
     * 키와 값을 폼 인코딩하여 쿼리 문자열로 조립한다. {@code null} 키는 생략하고
     * {@code null} 값은 등호 없이 키만 출력한다.
     *
     * @param queryMap 쿼리 매개변수
     * @return 물음표를 제외한 쿼리 문자열. 맵이 {@code null}이거나 비어 있으면 빈 문자열을 반환한다.
     */
    public static String toQueryString(Map<String, String> queryMap) {
        if (queryMap == null || queryMap.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        for (Map.Entry<String, String> entry : queryMap.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }

            String name = encode(entry.getKey());
            if (name == null) {
                continue;
            }

            if (sb.length() > 0) {
                sb.append('&');
            }

            sb.append(name);

            String value = entry.getValue();
            if (value != null) {
                String encodedValue = encode(value);
                if (encodedValue != null) {
                    sb.append('=').append(encodedValue);
                }
            }
        }

        return sb.toString();
    }

    public static String getUrl(String url, String name, String value) {
        if (StringCheck.isEmpty(url) || StringCheck.isEmpty(name) || value == null) {
            return url;
        }

        Map<String, String> map = queryStringToMap(extractQueryString(url));
        if (map.containsKey(name)) {
            return url;
        }

        map.put(name, value);
        return rebuildUrl(url, map);
    }

    public static String getUrl(String url, Map<String, String> paramMap) {
        if (StringCheck.isEmpty(url) || paramMap == null || paramMap.isEmpty()) {
            return url;
        }

        Map<String, String> map = queryStringToMap(extractQueryString(url));
        map.putAll(paramMap);

        return rebuildUrl(url, map);
    }

    public static String getUrl(String url, String... values) {
        if (StringCheck.isEmpty(url) || values == null || values.length < 2) {
            return url;
        }

        Map<String, String> map = queryStringToMap(extractQueryString(url));

        int length = (values.length % 2 == 0) ? values.length : values.length - 1;
        for (int i = 0; i < length; i += 2) {
            String name = values[i];
            String value = values[i + 1];

            if (StringCheck.isEmpty(name) || value == null) {
                continue;
            }

            map.put(name, value);
        }

        return rebuildUrl(url, map);
    }

    public static String addQueryString(String url, String queryString) {
        if (StringCheck.isEmpty(url) || StringCheck.isEmpty(queryString)) {
            return url;
        }

        Map<String, String> map = queryStringToMap(extractQueryString(url));
        mergeQueryString(map, queryString);

        return rebuildUrl(url, map);
    }

    /**
     * URL에서 프로토콜과 호스트, 명시 포트만 반환한다. 포트가 명시되지 않으면 기본 포트를 덧붙이지 않는다.
     *
     * @param urlString 서버 주소를 추출할 URL
     * @return 서버 주소. 입력이 {@code null}, 빈 문자열, 상대 URI이거나 URL로 해석할 수 없으면 원문을 반환한다.
     */
    public static String getServerUrl(String urlString) {
        if (StringCheck.isEmpty(urlString)) {
            return urlString;
        }

        try {
            URL url = URI.create(urlString).toURL();
            String protocol = url.getProtocol();
            String host = url.getHost();
            int port = url.getPort();

            if (port < 0) {
                return protocol + "://" + host;
            }

            return protocol + "://" + host + ":" + port;
        } catch (MalformedURLException | IllegalArgumentException e) {
            return urlString;
        }
    }

    /**
     * 프로토콜, 호스트, 유효 포트가 같은지 확인한다. 유효 포트는 명시 포트이며,
     * 생략된 경우 해당 프로토콜의 기본 포트다.
     *
     * @param urlString 비교할 URL
     * @param serverUrl 기준 URL
     * @return 같은 서버면 {@code true}. 어느 한쪽이 {@code null}, 빈 문자열, 상대 URI이거나
     *     URL로 해석할 수 없으면 {@code false}를 반환한다.
     */
    public static boolean isSameServer(String urlString, String serverUrl) {
        if (StringCheck.isEmpty(urlString) || StringCheck.isEmpty(serverUrl)) {
            return false;
        }

        try {
            URL a = URI.create(urlString).toURL();
            URL b = URI.create(serverUrl).toURL();

            return safeEquals(a.getProtocol(), b.getProtocol())
                    && safeEquals(a.getHost(), b.getHost())
                    && getEffectivePort(a) == getEffectivePort(b);
        } catch (MalformedURLException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * UTF-8 폼 인코딩(form-urlencoded)을 적용한다. 공백은 {@code +}로 바뀐다.
     *
     * @param value 인코딩할 값
     * @return 인코딩 결과. 입력이 {@code null}이면 {@code null}을 반환한다.
     */
    public static String encode(String value) {
        return encode(value, null);
    }

    /**
     * UTF-8 폼 인코딩(form-urlencoded)을 적용한다. 공백은 {@code +}로 바뀐다.
     *
     * @param value 인코딩할 값
     * @param defaultValue 입력이 {@code null}인 경우 반환할 값
     * @return 인코딩 결과 또는 입력이 {@code null}인 경우 기본값
     */
    public static String encode(String value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }

        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    /**
     * UTF-8 폼 인코딩(form-urlencoded)을 해제한다. {@code +}는 공백으로 바뀐다.
     *
     * @param value 디코딩할 값
     * @return 디코딩 결과. 입력이 {@code null}이면 {@code null}을 반환한다.
     */
    public static String decode(String value) {
        return decode(value, null);
    }

    /**
     * UTF-8 폼 인코딩(form-urlencoded)을 해제한다. {@code +}는 공백으로 바뀐다.
     *
     * @param value 디코딩할 값
     * @param defaultValue 입력이 {@code null}인 경우 반환할 값
     * @return 디코딩 결과 또는 입력이 {@code null}인 경우 기본값
     */
    public static String decode(String value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }

        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    /**
     * url encoded 문자 배열을 이용하여 char 배열로 변경
     * @param encodedChars
     * @return
     */
    public static char[] urlDecodeWithChars(char[] encodedChars) {
        if (encodedChars == null) {
            return null;
        }

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        int i = 0;
        while (i < encodedChars.length) {
            if (encodedChars[i] == '+') {
                output.write(' ');
                i++;
            } else if (encodedChars[i] == '%') {
                if (i > encodedChars.length - 3) {
                    return null;
                }
                int x = Character.digit(encodedChars[i + 1], 16);
                int y = Character.digit(encodedChars[i + 2], 16);
                if ((x == -1) || (y == -1)) {
                    return null;
                }
                output.write((x << 4) + y);
                i += 3;
            } else {
                output.write(encodedChars[i]);
                i++;
            }
        }

        return ByteUtil.bytesToChars(output.toByteArray(), true);
    }

    /**
     * 재조립에 사용할 기존 쿼리를 프래그먼트 앞까지만 추출한다.
     */
    private static String extractQueryString(String url) {
        if (StringCheck.isEmpty(url)) {
            return "";
        }

        int questionIndex = url.indexOf('?');
        if (questionIndex < 0) {
            return "";
        }

        int fragmentIndex = url.indexOf('#', questionIndex);
        if (fragmentIndex < 0) {
            return url.substring(questionIndex + 1);
        }

        return url.substring(questionIndex + 1, fragmentIndex);
    }

    /**
     * 기존 쿼리 문자열을 제거하고 주어진 맵에서 새 쿼리를 조립한다. 프래그먼트는 보존한다.
     */
    private static String rebuildUrl(String url, Map<String, String> map) {
        String base = url;
        String fragment = "";

        int fragmentIndex = base.indexOf('#');
        if (fragmentIndex >= 0) {
            fragment = base.substring(fragmentIndex);
            base = base.substring(0, fragmentIndex);
        }

        int questionIndex = base.indexOf('?');
        if (questionIndex >= 0) {
            base = base.substring(0, questionIndex);
        }

        String queryString = toQueryString(map);
        if (queryString.length() == 0) {
            return base + fragment;
        }

        return base + "?" + queryString + fragment;
    }

    private static int getEffectivePort(URL url) {
        int port = url.getPort();
        if (port >= 0) {
            return port;
        }
        return url.getDefaultPort();
    }

    private static boolean safeEquals(String a, String b) {
        if (a == null) {
            return b == null;
        }
        return a.equalsIgnoreCase(b);
    }
}
