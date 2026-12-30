/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.web.mvc.cm.filter;

import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 참고: https://lts0606.tistory.com/316
 * @author nowon
 *
 */
public abstract class AbstractWebmvcFilter extends OncePerRequestFilter {

    private AntPathMatcher antPathMatcher = new AntPathMatcher();

    /** 제외 시킬 URL image, js, css 등 */
    public static final String EXCLUDE_URLS = "excludeUrls";

    private List<String> excludeUrlList;

    /** 클라이언트에서 서버 호출시 데이타 유효시간 */
    private int dataValidTime = 0; // 초

    public AbstractWebmvcFilter() {}

    public AbstractWebmvcFilter(String excludeUrls) {
        this(excludeUrls, 0);
    }

    public AbstractWebmvcFilter(int dataValidTime) {
        this(null, dataValidTime);
    }

    public AbstractWebmvcFilter(String excludeUrls, int dataValidTime) {
        setExcludeUrls(excludeUrls);

        if (dataValidTime > 0) {
            this.dataValidTime = dataValidTime;
        }
    }

    protected void setExcludeUrls(String excludeUrls) {
        if (StringCheck.isEmpty(excludeUrls)) {
            return;
        }

        this.excludeUrlList = Arrays.asList(excludeUrls.replace(" ", "").split(","));
    }

    /**
     * 제외할 url suffix검사
     * @param url
     * @return
     */
    protected boolean isExcludeUrl(String url) {

        if (excludeUrlList == null || excludeUrlList.isEmpty()) {
            return false;
        }

        for (String pattern : excludeUrlList) {
            if (antPathMatcher.match(pattern, url)) {
                return true;
            }
        }

        return false;
    }

    protected int getDataValidTime() {
        return dataValidTime;
    }

    /**
     * client가 보낸 생성 시간이 validTime 보다 크면
     * @param genTime
     * @return
     */
    protected boolean isValidData(long genTime) {

        if (dataValidTime < 1) {
            // 1보다 작으면 검사 하지 않는다.
            return true;
        }

        if (DateUtil.currentTime() <= genTime + dataValidTime * 1000L) {
            // client 보낸 시간이 5분을 초과 했으면
            return true;
        }

        return false;
    }

    /**
     * multipart 여부
     * @param request
     * @return
     */
    public boolean isMultipart(HttpServletRequest request) {
        if (request == null) {
            return false;
        }

        // 보통 multipart 는 POST/PUT/PATCH 에서만 온다고 가정
        String method = request.getMethod();
        if (method == null
                || !(method.equalsIgnoreCase("POST")
                        || method.equalsIgnoreCase("PUT")
                        || method.equalsIgnoreCase("PATCH"))) {
            return false;
        }

        String contentType = request.getContentType();
        if (contentType == null) {
            return false;
        }

        return contentType.toLowerCase(Locale.ENGLISH).startsWith("multipart/");
    }
}
