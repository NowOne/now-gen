package com.nowone.web.mvc.cm.util;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.YnNType;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.net.InetAddress;
import java.util.Locale;
import java.util.Set;

/**
 * HTTP 요청 관련 공통 Utility.
 *  spring booet 설정 : server.forward-headers-strategy: native
 *
 * <p>보안 정책:
 * <ul>
 *   <li>클라이언트가 전달한 Forwarded Header는 기본적으로 신뢰하지 않는다.</li>
 *   <li>Remote IP는 기본적으로 Servlet Container가 제공하는 주소를 사용한다.</li>
 *   <li>URL 생성 시 Host Header를 신뢰할 수 없으므로 외부 공개 URL에는 별도 설정을 권장한다.</li>
 * </ul>
 */
public final class HttpUtil {

    private static final String DEFAULT_GRAPHQL_PATH = "/graphql";

    private static final String HEADER_X_REQUESTED_WITH = "X-Requested-With";
    private static final String HEADER_ACCEPT = "Accept";

    private static final String APPLICATION_JSON = "application/json";

    private static final Set<String> MULTIPART_METHODS = Set.of("POST", "PUT", "PATCH");

    private HttpUtil() {}

    /**
     * 서버 URI 반환.
     */
    public static String getServerUri(HttpServletRequest request) {
        return getServerUri(request, true);
    }

    /**
     * 서버 URI 반환.
     *
     * <p>주의: request.getServerName()은 배포 환경에 따라
     * 클라이언트 Host Header의 영향을 받을 수 있다.
     *
     * <p>비밀번호 재설정 링크 등 보안상 중요한 외부 URL은
     * 설정된 Public Base URL을 사용해야 한다.
     */
    public static String getServerUri(HttpServletRequest request, boolean isContextPath) {

        if (request == null) return "";

        String scheme = request.getScheme();
        String serverName = request.getServerName();
        int port = request.getServerPort();

        if (scheme == null || serverName == null) return "";

        boolean https = "https".equalsIgnoreCase(scheme);
        boolean http = "http".equalsIgnoreCase(scheme);

        if (!http && !https) return "";

        StringBuilder url = new StringBuilder(128);

        url.append(https ? "https" : "http").append("://");

        // IPv6 주소는 URI에서 대괄호로 감싸야 한다.
        if (serverName.indexOf(':') >= 0 && !serverName.startsWith("[")) {
            url.append('[').append(serverName).append(']');
        } else {
            url.append(serverName);
        }

        if (port > 0 && !((http && port == 80) || (https && port == 443))) {
            url.append(':').append(port);
        }

        if (isContextPath) {
            String contextPath = request.getContextPath();
            if (contextPath != null) url.append(contextPath);
        }

        return url.toString();
    }

    /**
     * GraphQL 요청 여부.
     */
    public static boolean isGraphQl(HttpServletRequest request) {
        return isGraphQl(request, DEFAULT_GRAPHQL_PATH);
    }

    public static boolean isGraphQl(HttpServletRequest request, String graphqlUrl) {

        if (request == null) return false;

        String path = getRequestPath(request);

        if (graphqlUrl == null || graphqlUrl.isBlank()) {
            graphqlUrl = DEFAULT_GRAPHQL_PATH;
        }

        if (!graphqlUrl.startsWith("/")) {
            graphqlUrl = "/" + graphqlUrl;
        }

        return path.equals(graphqlUrl);
    }

    /**
     * ContextPath를 제거한 요청 URI.
     */
    public static String getRequestPath(HttpServletRequest request) {

        if (request == null) return "";

        String requestUri = request.getRequestURI();

        if (requestUri == null) return "";

        String contextPath = request.getContextPath();

        if (contextPath == null || contextPath.isEmpty()) {
            return requestUri;
        }

        if (requestUri.equals(contextPath)) {
            return "/";
        }

        if (requestUri.startsWith(contextPath + "/")) {
            return requestUri.substring(contextPath.length());
        }

        return requestUri;
    }

    /**
     * ContextPath가 포함된 애플리케이션 내부 URL 생성.
     *
     * <p>외부 URL 및 protocol-relative URL은 허용하지 않는다.
     */
    public static String getContextPathUrl(HttpServletRequest request, String url) {

        String contextPath = request != null ? request.getContextPath() : "";

        if (contextPath == null) contextPath = "";

        if (url == null || url.isBlank()) {
            return contextPath.isEmpty() ? "/" : contextPath;
        }

        // 외부 URL 또는 protocol-relative URL 차단
        if (url.startsWith("//") || url.indexOf("://") >= 0 || url.indexOf('\\') >= 0) {
            throw new IllegalArgumentException("Invalid application URL");
        }

        if (!url.startsWith("/")) {
            url = "/" + url;
        }

        if (!contextPath.isEmpty()) {

            if (url.equals(contextPath) || url.startsWith(contextPath + "/")) {
                return url;
            }
        }

        return contextPath + url;
    }

    /**
     * AJAX/API 호출 여부.
     *
     * <p>주의: 이 메서드는 요청 분류용이며 인증/인가 판단에 사용하면 안 된다.
     */
    public static boolean isAjax(HttpServletRequest request) {

        if (request == null) return false;

        String clientApiCall = request.getParameter(CmParam.IS_CLIENT_API);

        if (clientApiCall != null && YnNType.Y.isEqual(clientApiCall)) {
            return true;
        }

        String requestedWith = request.getHeader(HEADER_X_REQUESTED_WITH);

        if ("XMLHttpRequest".equalsIgnoreCase(requestedWith)) {
            return true;
        }

        String accept = request.getHeader(HEADER_ACCEPT);

        return accept != null && accept.toLowerCase(Locale.ROOT).contains(APPLICATION_JSON);
    }

    /**
     * Multipart 요청 여부.
     */
    protected static boolean isMultipartContent(HttpServletRequest request) {

        if (request == null) return false;

        String method = request.getMethod();

        if (method == null || !MULTIPART_METHODS.contains(method.toUpperCase(Locale.ROOT))) {
            return false;
        }

        String contentType = request.getContentType();

        return contentType != null && contentType.regionMatches(true, 0, "multipart/", 0, 10);
    }

    /**
     * Multipart 업로드 파일 개수.
     *
     * <p>파일명이 존재하는 Part를 업로드 파일로 판단한다.
     *
     * <p>업로드 용량 제한은 Servlet Multipart 설정에서 적용해야 한다.
     */
    public static int getUploadCount(HttpServletRequest request) throws ServletException, IOException {

        if (!isMultipartContent(request)) return 0;

        int count = 0;

        for (Part part : request.getParts()) {

            if (part == null) continue;

            String fileName = part.getSubmittedFileName();

            if (fileName != null && !fileName.isBlank()) {
                count++;
            }
        }

        return count;
    }

    /**
     * 클라이언트 IP 반환.
     *
     * <p>보안 기본값:
     * X-Forwarded-For 등 사용자 제어 가능 헤더를 신뢰하지 않는다.
     *
     * <p>Reverse Proxy 환경에서는 Spring ForwardedHeaderFilter 또는
     * Container RemoteIpValve 등의 신뢰 프록시 설정을 사용한다.
     */
    public static String getRemoteIp(HttpServletRequest request) {

        if (request == null) return null;

        return getIp(request.getRemoteAddr());
    }

    /**
     * IP 문자열 추출 및 검증.
     *
     * <p>쉼표로 구분된 경우 첫 번째 IP를 추출한다.
     *
     * <p>주의: 첫 번째 IP 추출은 신뢰성 검증이 아니다.
     */
    public static String getIp(String remoteIp) {

        if (remoteIp == null || remoteIp.isBlank()) return null;

        int commaIndex = remoteIp.indexOf(',');

        String ip = commaIndex >= 0 ? remoteIp.substring(0, commaIndex).trim() : remoteIp.trim();

        if (ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            return null;
        }

        return isValidIp(ip) ? ip : null;
    }

    /**
     * IP 주소 형식 검증.
     *
     * <p>DNS 조회 없이 숫자형 IP만 허용한다.
     */
    private static boolean isValidIp(String ip) {

        if (ip == null || ip.isEmpty() || ip.length() > 45) {
            return false;
        }

        // IPv4
        if (ip.indexOf(':') < 0) {

            String[] parts = ip.split("\\.", -1);

            if (parts.length != 4) return false;

            for (String part : parts) {

                if (part.isEmpty() || part.length() > 3) return false;

                int value = 0;

                for (int i = 0; i < part.length(); i++) {

                    char c = part.charAt(i);

                    if (c < '0' || c > '9') return false;

                    value = value * 10 + (c - '0');
                }

                if (value > 255) return false;
            }

            return true;
        }

        // IPv6: 숫자형 주소만 허용하고 호스트명은 거부
        if (ip.indexOf('%') >= 0 || ip.indexOf('[') >= 0 || ip.indexOf(']') >= 0) {
            return false;
        }

        for (int i = 0; i < ip.length(); i++) {

            char c = ip.charAt(i);

            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F') || c == ':' || c == '.')) {
                return false;
            }
        }

        try {
            return InetAddress.getByName(ip).getHostAddress() != null;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 요청 경로 반환.
     *
     * @param isContextPath true: ContextPath 포함
     */
    public static String getPath(HttpServletRequest request, boolean isContextPath) {

        if (request == null) return "";

        if (isContextPath) {
            String uri = request.getRequestURI();
            return uri != null ? uri : "";
        }

        return getRequestPath(request);
    }
}
