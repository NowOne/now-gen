package com.nowone.web.mvc.cm.http;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

public class CmHttpServletRequestWrapper extends HttpServletRequestWrapper {

    private static final String HEADER_CONTENT_LENGTH = "content-length";

    /** 기본 Body 최대 크기: MB */
    private static final int DEFAULT_MAX_BODY_SIZE = 5 * 1024 * 1024;

    /** 파라미터 맵 (수정 가능) */
    private Map<String, String[]> params;

    /** HTTP 메서드 오버라이드용 */
    private String httpMethod;

    /** Body 캐시 */
    private byte[] cachedBody;

    /** 문자 인코딩 */
    private Charset charset;

    /** Multipart 여부 */
    private final boolean isMultipartRequest;

    /** Body 최대 크기 */
    private final int maxBodySize;

    // ---------------------------
    // 생성자
    // ---------------------------

    public CmHttpServletRequestWrapper(HttpServletRequest request) throws IOException {
        this(request, null, null);
    }

    public CmHttpServletRequestWrapper(HttpServletRequest request, Map<String, String[]> extraParams)
            throws IOException {
        this(request, extraParams, null);
    }

    public CmHttpServletRequestWrapper(
            HttpServletRequest request, Map<String, String[]> extraParams, String overrideMethod) throws IOException {
        this(request, extraParams, overrideMethod, DEFAULT_MAX_BODY_SIZE);
    }

    public CmHttpServletRequestWrapper(
            HttpServletRequest request, Map<String, String[]> extraParams, String overrideMethod, int maxBodySize)
            throws IOException {

        super(request);

        this.charset = resolveCharset(request);

        this.httpMethod = overrideMethod != null ? overrideMethod : request.getMethod();

        this.isMultipartRequest = isMultipartRequest(request);

        this.maxBodySize = maxBodySize > 0 ? maxBodySize : DEFAULT_MAX_BODY_SIZE;

        // 원본 파라미터 복사 (Null-safe 처리)
        this.params = copyParameterMap(request.getParameterMap());
        if (extraParams != null && !extraParams.isEmpty()) {
            this.params.putAll(extraParams);
        }

        // Multipart 요청인 경우 OOM 및 파싱 에러 방지를 위해 Body 캐싱 생략
        if (this.isMultipartRequest) {
            this.cachedBody = null;
        } else {
            this.cachedBody = readBodyBytes(request, this.maxBodySize);
        }
    }

    // ---------------------------
    // 내부 유틸
    // ---------------------------

    private Charset resolveCharset(HttpServletRequest request) {
        String encoding = request.getCharacterEncoding();

        if (encoding == null || encoding.trim().isEmpty()) {
            return StandardCharsets.UTF_8;
        }

        return Charset.forName(encoding);
    }

    private boolean isMultipartRequest(HttpServletRequest request) {
        String contentType = request.getContentType();
        return contentType != null && contentType.toLowerCase().startsWith("multipart/");
    }

    private Map<String, String[]> copyParameterMap(Map<String, String[]> source) {
        Map<String, String[]> copy = new HashMap<>();

        if (source == null || source.isEmpty()) {
            return copy;
        }

        for (Map.Entry<String, String[]> entry : source.entrySet()) {
            String key = entry.getKey();
            String[] value = entry.getValue();
            copy.put(key, value != null ? value.clone() : null);
        }

        return copy;
    }

    private byte[] readBodyBytes(HttpServletRequest request, int maxBodySize) throws IOException {

        try (ServletInputStream is = request.getInputStream();
                ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            byte[] buffer = new byte[4096];
            int len;
            int total = 0;
            while ((len = is.read(buffer)) != -1) {
                total += len;
                if (total > maxBodySize) {
                    throw new IOException("Request body size exceeds limit: " + maxBodySize + " bytes");
                }

                baos.write(buffer, 0, len);
            }
            return baos.toByteArray();
        }
    }

    private byte[] currentBody() {
        return cachedBody != null ? cachedBody : new byte[0];
    }

    // ---------------------------
    // Method 오버라이드 관련
    // ---------------------------

    @Override
    public String getMethod() {
        return this.httpMethod;
    }

    // ---------------------------
    // Parameter 관련 오버라이드
    // ---------------------------

    @Override
    public String getParameter(String name) {
        String[] values = getParameterValues(name);
        return (values != null && values.length > 0 ? values[0] : null);
    }

    @Override
    public Map<String, String[]> getParameterMap() {
        // 외부에서 수정 못 하도록 unmodifiable로 감싸서 반환
        return Collections.unmodifiableMap(copyParameterMap(params));
    }

    @Override
    public Enumeration<String> getParameterNames() {
        return Collections.enumeration(params.keySet());
    }

    @Override
    public String[] getParameterValues(String name) {
        String[] values = params.get(name);
        // 서블릿 기본 스펙 준수: 값이 없으면 빈 배열이 아닌 null 반환
        if (values == null || values.length == 0) {
            return null;
        }

        return values.clone();
    }

    // ---------------------------
    // Parameter 변경 메소드 (CommonHttpServletRequest 기능)
    // ---------------------------

    /** Map<String,String> 으로 한 번에 세팅 */
    public void setParameters(Map<String, String> paramMap) {
        if (paramMap == null || paramMap.isEmpty()) {
            return;
        }
        paramMap.forEach(this::setParameter);
    }

    /** 단일 값 파라미터 */
    public void setParameter(String name, String value) {
        if (name == null) return;
        this.params.put(name, new String[] {value});
    }

    /** 배열 값 파라미터 */
    public void setParameter(String name, String[] values) {
        if (name == null || values == null || values.length == 0) return;
        this.params.put(name, values);
    }

    public void removeParameter(String name) {
        if (name != null) {
            this.params.remove(name);
        }
    }

    // ---------------------------
    // Body 읽기 헬퍼
    // ---------------------------

    /** 현재 cachedBody를 String으로 반환 */
    public String getBodyAsString() {
        return getBodyAsString(this.charset);
    }

    /** 인코딩을 바꿔서 보고 싶을 때 */
    public String getBodyAsString(Charset charset) {
        if (this.isMultipartRequest) {
            return "";
        }

        if (cachedBody == null || cachedBody.length == 0) {
            return "";
        }
        return new String(cachedBody, charset);
    }

    public byte[] getBodyAsBytes() {
        return currentBody().clone();
    }

    // ---------------------------
    // Body 변경(Rewrite)
    // ---------------------------

    /** Body를 문자열로 교체 */
    public void setBody(String newBody) {
        if (this.isMultipartRequest) {
            throw new IllegalStateException("Cannot rewrite body for multipart request.");
        }

        if (newBody == null) {
            this.cachedBody = new byte[0];
        } else {
            this.cachedBody = newBody.getBytes(this.charset);
        }
    }

    /** Body를 byte[]로 교체 */
    public void setBody(byte[] newBody) {
        if (this.isMultipartRequest) {
            throw new IllegalStateException("Cannot rewrite body for multipart request.");
        }

        this.cachedBody = (newBody != null ? newBody : new byte[0]);
    }

    // ---------------------------------------------------------------------
    // Content-Length 보정
    // ---------------------------------------------------------------------

    @Override
    public int getContentLength() {
        if (this.isMultipartRequest) {
            return super.getContentLength();
        }

        return currentBody().length;
    }

    @Override
    public long getContentLengthLong() {
        if (this.isMultipartRequest) {
            return super.getContentLengthLong();
        }

        return currentBody().length;
    }

    @Override
    public String getHeader(String name) {
        if (HEADER_CONTENT_LENGTH.equalsIgnoreCase(name) && !this.isMultipartRequest) {
            return String.valueOf(currentBody().length);
        }
        return super.getHeader(name);
    }

    @Override
    public int getIntHeader(String name) {
        if (HEADER_CONTENT_LENGTH.equalsIgnoreCase(name) && !this.isMultipartRequest) {
            return currentBody().length;
        }
        return super.getIntHeader(name);
    }

    // ---------------------------
    // InputStream / Reader 오버라이드
    // ---------------------------

    @Override
    public ServletInputStream getInputStream() throws IOException {

        if (this.isMultipartRequest) {
            return super.getInputStream();
        }

        final ByteArrayInputStream bais = new ByteArrayInputStream(currentBody());

        return new ServletInputStream() {

            @Override
            public boolean isFinished() {
                return bais.available() == 0;
            }

            @Override
            public boolean isReady() {
                return true; // async I/O 사용 안 하면 true 고정
            }

            @Override
            public void setReadListener(ReadListener readListener) {
                // async I/O 사용 안 하면 구현 불필요
                throw new UnsupportedOperationException("Async read is not supported.");
            }

            @Override
            public int read() {
                return bais.read();
            }

            @Override
            public int read(byte[] bytes, int offset, int length) {
                return bais.read(bytes, offset, length);
            }

            @Override
            public long skip(long count) {
                return bais.skip(count);
            }
        };
    }

    @Override
    public BufferedReader getReader() throws IOException {
        return new BufferedReader(new InputStreamReader(getInputStream(), this.charset));
    }

    // ---------------------------------------------------------------------

    // 상태 확인

    // ---------------------------------------------------------------------

    public boolean isMultipartRequest() {
        return this.isMultipartRequest;
    }

    public Charset getResolvedCharset() {
        return this.charset;
    }

    public int getMaxBodySize() {
        return this.maxBodySize;
    }
}
