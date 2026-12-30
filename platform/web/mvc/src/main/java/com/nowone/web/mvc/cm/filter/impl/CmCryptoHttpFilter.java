package com.nowone.web.mvc.cm.filter.impl;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.web.mvc.cm.filter.AbstractWebmvcFilter;
import com.nowone.web.mvc.cm.http.CmHttpServletRequestWrapper;
import com.nowone.web.mvc.cm.http.service.HttpDataCryptoService;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * 암호화 복호화 필터
 */
public class CmCryptoHttpFilter extends AbstractWebmvcFilter {

    protected final CryptoService cryptoService;

    protected final boolean checkGraphQLEnc;

    protected final HttpDataCryptoService httpDataCryptoService;

    protected final KeyPairService keyPairService;

    public CmCryptoHttpFilter(
            CryptoService cryptoService,
            HttpDataCryptoService httpDataCryptoService,
            KeyPairService keyPairService,
            boolean checkGraphQLEnc) {
        this.cryptoService = cryptoService;
        this.httpDataCryptoService = httpDataCryptoService;
        this.keyPairService = keyPairService;

        this.checkGraphQLEnc = checkGraphQLEnc;
    }

    protected boolean isMultiPart(HttpServletRequest request) {
        return request.getContentType() != null
                && request.getContentType().toLowerCase().startsWith("multipart/");
    }

    protected boolean isGraphQLEncrypt(HttpServletRequest request) {
        return checkGraphQLEnc && HttpUtil.isGraphQl(request);
    }

    /**
     * REST 암호화 대상 여부.
     *
     * <p>암호화된 파라미터가 존재할 때만 복호화한다.
     */
    protected boolean isRestEncrypt(HttpServletRequest request) {
        return !HttpUtil.isGraphQl(request) && request.getParameter(CmParam.ENCRYPT_DATA) != null;
    }

    /**
     * GraphQL Request 복호화.
     *
     * <p>Response 암호화는 CmGraphQlCryptoInterceptor에서 처리한다.
     */
    protected void doGraphQLEncrypt(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if (request instanceof CmHttpServletRequestWrapper) {
            filterChain.doFilter(request, response);
            return;
        }

        CmHttpServletRequestWrapper cmRequest = new CmHttpServletRequestWrapper(request);

        /*
         * 암호화된 GraphQL Request 복호화.
         * decryptGraphQL() 내부에서:
         * request.setAttribute(CmParam.SYM_KEY, keyBundle);
         * 가 실행된다.
         */
        String decryptedBody = httpDataCryptoService.decryptGraphQL(cmRequest, keyPairService.getPrivateKey());

        /*
         * 복호화된 GraphQL 요청을 Spring GraphQL에 전달.
         */
        cmRequest.setBody(decryptedBody);

        /*
         * Response Wrapper 없이 그대로 전달.
         * GraphQL Response 암호화는 CmGraphQlCryptoInterceptor에서 처리한다.
         */
        filterChain.doFilter(cmRequest, response);
    }

    /**
     * REST Request Parameter 복호화.
     *
     * <p>Response 암호화는 CmRestCryptoResponseAdvice에서 처리한다.
     */
    protected void doRestEncrypt(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        CmHttpServletRequestWrapper cmRequest;

        if (request instanceof CmHttpServletRequestWrapper wrapper) {
            cmRequest = wrapper;
        } else {
            // REST는 파라미터만 변경하므로 Body 캐싱 불필요
            cmRequest = new CmHttpServletRequestWrapper(request);
        }

        // REST 암호화 파라미터 복호화

        Map<String, String> decrypted =
                httpDataCryptoService.decryptParameter(cmRequest, keyPairService.getPrivateKey());

        // 복호화된 파라미터 적용

        cmRequest.setParameters(decrypted);

        // 암호화 전송용 파라미터 제거

        cmRequest.removeParameter(CmParam.ENCRYPT_DATA);
        cmRequest.removeParameter(CmParam.ENCRYPT_DATA_MAC);
        cmRequest.removeParameter(CmParam.ENC_SYM_KEY);
        cmRequest.removeParameter(CmParam.SYM_KEY_ALGO);

        filterChain.doFilter(cmRequest, response);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if (isMultiPart(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (isGraphQLEncrypt(request)) {
            // Gragphql 암복호화 처리
            doGraphQLEncrypt(request, response, filterChain);

            return;
        }

        // REST Request 복호화
        if (isRestEncrypt(request)) {
            doRestEncrypt(request, response, filterChain);
            return;
        }

        filterChain.doFilter(request, response);
    }
}
