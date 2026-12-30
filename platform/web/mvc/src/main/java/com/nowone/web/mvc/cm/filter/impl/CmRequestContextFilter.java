package com.nowone.web.mvc.cm.filter.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.util.UuidUtil;
import com.nowone.web.mvc.cm.filter.AbstractWebmvcFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.MDC;

public class CmRequestContextFilter extends AbstractWebmvcFilter {
    // private static final String HEADER = CmConst.HEADER;
    private static final String NO_SCHEMA = CmConst.Tenant.NO_SCHEMA;
    private static final String SESSION_COMPOID = CmConst.SESSION_COMPOID;
    private static final String SESSION_SCHEMA = CmConst.SESSION_SCHEMA;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if (isExcludeUrl(request.getRequestURI())) {
            filterChain.doFilter(request, response);

            return;
        }

        String sessionId = request.getSession().getId();
        String requestId = "bv7" + UuidUtil.v7ToBase64Url();
        // 로그인 시에 tanant id 설정
        String compOid = (String) request.getSession().getAttribute(SESSION_COMPOID);

        String schemaId = (String) request.getSession().getAttribute(SESSION_SCHEMA);
        if (schemaId == null || schemaId.isBlank()) {
            schemaId = NO_SCHEMA;
        }

        CmRequestContext cmCtx = new CmRequestContext(requestId, sessionId, compOid, schemaId);

        MDC.put("requestId", requestId);
        MDC.put("sessionId", sessionId);

        try {
            ScopedValue.where(CmScopedHelper.CTX, cmCtx).call(() -> {
                filterChain.doFilter(request, response);
                return null;
            });

        } catch (IOException | ServletException e) {
            throw e;
        } catch (Exception e) {
            throw new ServletException("Filter processing failed", e);
        } finally {
            MDC.clear();
        }
    }
}
