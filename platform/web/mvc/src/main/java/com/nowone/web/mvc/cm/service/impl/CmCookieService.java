/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.web.mvc.cm.service.impl;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CmCookieService {
    private int defaultMaxAge = -1; // 로그인 쿠키 살아있는 기간 (초단위), -1: session, 0:즉시 삭제
    private String defaultPath = "/";
    private String defaultDomain = "localhost";
    private String defaultSameSite = "Lax"; // Strict, Lax, None: 추후 사용 여부 결정

    private boolean defaultHttpOnly = true;
    private boolean defaultSecure = true;

    public CmCookieService() {}

    public CmCookieService(String defaultDomain) {
        this(defaultDomain, -1);
    }

    public CmCookieService(String defaultDomain, int defaultMaxAge) {
        this(defaultDomain, defaultMaxAge, "/");
    }

    public CmCookieService(String defaultDomain, int defaultMaxAge, String defaultPath) {
        this(defaultDomain, defaultMaxAge, defaultPath, "Lax");
    }

    public CmCookieService(String defaultDomain, int defaultMaxAge, String defaultPath, String defaultSameSite) {

        this(defaultDomain, defaultMaxAge, defaultPath, defaultSameSite, true, true);
    }

    public CmCookieService(
            String defaultDomain,
            int defaultMaxAge,
            String defaultPath,
            String defaultSameSite,
            boolean defaultHttpOnly,
            boolean defaultSecure) {

        if (defaultDomain != null && defaultDomain.trim().length() > 0) {
            this.defaultDomain = defaultDomain;
        }

        this.defaultMaxAge = defaultMaxAge;
        if (this.defaultMaxAge < 1) {
            this.defaultMaxAge = -1;
        }

        this.defaultPath = defaultPath;

        if (defaultSameSite != null) {

            if ("strict".equalsIgnoreCase(defaultSameSite)) {
                this.defaultSameSite = "Strict";
            } else if ("lax".equalsIgnoreCase(defaultSameSite)) {
                this.defaultSameSite = "Lax";
            } else if ("none".equalsIgnoreCase(defaultSameSite)) {
                this.defaultSameSite = "None";
            }
        }

        this.defaultHttpOnly = defaultHttpOnly;
        this.defaultSecure = defaultSecure;
    }

    public int getDefaultMaxAge() {
        return defaultMaxAge;
    }

    public String getDefaultPath() {
        return defaultPath;
    }

    public String getDefaultDomain() {
        return defaultDomain;
    }

    public String getDefaultSameSite() {
        return defaultSameSite;
    }

    public boolean isDefaultHttpOnly() {
        return defaultHttpOnly;
    }

    public boolean isDefaultSecure() {
        return defaultSecure;
    }

    public boolean isSecure(HttpServletRequest request) {
        return "https".equalsIgnoreCase(request.getScheme());
    }

    /**
     * Http 호출시  사용할 cookie 정보를 request 객체에서 가져온다.
     * @param request
     * @return
     */
    public Map<String, String> getCookieMap(HttpServletRequest request) {
        return getCookieMap(null, request);
    }

    /**
     * Http 호출시  사용할 cookie 정보를 request 객체에서 가져온다.
     * @param cookieNames 가져올 쿠키 이름
     * @param request
     * @return
     */
    public Map<String, String> getCookieMap(List<String> cookieNames, HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();

        return getCookieMap(cookieNames, cookies);
    }

    /**
     * Http 호출시  사용할 cookie 정보를 request 객체에서 가져온다.
     * @param cookieNames 가져올 쿠키 이름
     * @param cookies
     * @return
     */
    public Map<String, String> getCookieMap(List<String> cookieNames, Cookie[] cookies) {

        Map<String, String> cookieMap = new HashMap<String, String>();
        if (cookies != null && cookies.length > 0) {

            for (Cookie c : cookies) {
                String name = c.getName(); // 쿠키 이름 가져오기

                if (cookieNames != null && !cookieNames.contains(name)) {
                    continue;
                }

                String value = c.getValue(); // 쿠키 값 가져오기
                if (name != null && value != null) {
                    cookieMap.put(name.trim(), value.trim());
                }
            }
        }

        return cookieMap;
    }

    /**
     * 쿠키를 돌려준다.
     * @param name
     * @param value
     * @return
     */
    public Cookie newCookie(String name, String value) {
        return newCookie(name, value, getDefaultMaxAge());
    }

    /**
     * 쿠키를 돌려준다.
     * @param name
     * @param value
     * @param domain
     * @return
     */
    public Cookie newCookie(String name, String value, String domain) {
        return newCookie(name, value, getDefaultMaxAge(), domain);
    }

    /**
     * 쿠키를 돌려준다.
     * @param name
     * @param value
     * @param maxAge
     * @return
     */
    public Cookie newCookie(String name, String value, int maxAge) {
        return newCookie(name, value, maxAge, defaultHttpOnly);
    }

    /**
     * 쿠키를 돌려준다.
     * @param name
     * @param value
     * @param maxAge
     * @param domain
     * @return
     */
    public Cookie newCookie(String name, String value, int maxAge, String domain) {
        return newCookie(name, value, maxAge, defaultHttpOnly, domain);
    }

    /**
     * 쿠키를 돌려준다.
     * @param name
     * @param value
     * @param maxAge
     * @param isHttpOnly
     * @return
     */
    public Cookie newCookie(String name, String value, int maxAge, boolean isHttpOnly) {
        return newCookie(name, value, maxAge, isHttpOnly, defaultSecure);
    }

    /**
     * 쿠키를 돌려준다.
     * @param name
     * @param value
     * @param maxAge
     * @param isHttpOnly
     * @param domain
     * @return
     */
    public Cookie newCookie(String name, String value, int maxAge, boolean isHttpOnly, String domain) {
        return newCookie(name, value, maxAge, isHttpOnly, defaultSecure, domain);
    }

    /**
     * 쿠키를 생성한다.
     * @param name
     * @param value
     * @param maxAge
     * @param isHttpOnly
     * @param isSecure
     * @return
     */
    public Cookie newCookie(String name, String value, int maxAge, boolean isHttpOnly, boolean isSecure) {
        return newCookie(name, value, maxAge, isHttpOnly, isSecure, null);
    }

    /**
     * 쿠키를 생성한다.
     * @param name
     * @param value
     * @param maxAge
     * @param isHttpOnly
     * @param isSecure
     * @param domain
     * @return
     */
    public Cookie newCookie(
            String name, String value, int maxAge, boolean isHttpOnly, boolean isSecure, String domain) {
        Cookie c = new Cookie(name, value);

        if (domain == null || domain.trim().length() == 0) {
            domain = this.getDefaultDomain();
        }

        if (domain != null) {
            c.setDomain(domain);
        }

        if (this.getDefaultPath() != null) {
            c.setPath(this.getDefaultPath());
        }

        if (maxAge >= 0) {
            c.setMaxAge(maxAge);
        }

        c.setHttpOnly(isHttpOnly);
        c.setSecure(isSecure);
        c.setAttribute("SameSite", defaultSameSite);

        return c;
    }

    /**
     * Request Cookie 객체를 가져온다.
     * @param name
     * @param request
     * @return
     */
    public Cookie getCookie(String name, HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();

        return getCookie(name, cookies);
    }

    /**
     * 쿠키 배열에서 Cookie 객체를 가져온다.
     * @param name
     * @param cookies
     * @return
     */
    public Cookie getCookie(String name, Cookie[] cookies) {

        if (cookies == null || cookies.length < 1) {
            return null;
        }

        for (Cookie c : cookies) {
            String cookieName = c.getName(); // 쿠키 이름 가져오기

            if (name.equals(cookieName)) {
                return c;
            }
        }

        return null;
    }

    /**
     * 쿠키의 값을 가져온다.
     * @param name
     * @param request
     * @return
     */
    public String getCookieValue(String name, HttpServletRequest request) {
        Cookie c = getCookie(name, request);
        if (c != null) {
            return c.getValue();
        }

        return null;
    }

    /**
     * 쿠키의 값을 모두 가져온다.
     * @param name
     * @param request
     * @return
     */
    public List<String> getCookieValues(String name, HttpServletRequest request) {

        List<String> list = new ArrayList<String>();
        if (name == null || request == null) {
            return list;
        }

        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return list;
        }

        for (Cookie c : cookies) {
            String cookieName = c.getName(); // 쿠키 이름 가져오기

            if (name.equals(cookieName) && c.getValue() != null) {
                list.add(c.getValue().trim());
            }
        }

        return list;
    }

    /**
     * 쿠키를 추가 한다.
     * @param response
     * @param cookieMap
     */
    public void addCookies(HttpServletResponse response, Map<String, String> cookieMap) {
        this.addCookies(response, cookieMap, getDefaultMaxAge());
    }

    /**
     * 쿠키를 추가 한다.
     * @param response
     * @param cookieMap
     * @param domain
     */
    public void addCookies(HttpServletResponse response, Map<String, String> cookieMap, String domain) {
        this.addCookies(response, cookieMap, getDefaultMaxAge(), domain);
    }

    /**
     * 쿠키를 추가 한다.
     * @param response
     * @param cookieMap
     * @param isHttpOnly
     * @param isSecure
     */
    public void addCookies(
            HttpServletResponse response, Map<String, String> cookieMap, boolean isHttpOnly, boolean isSecure) {
        this.addCookies(response, cookieMap, getDefaultMaxAge(), isHttpOnly, isSecure);
    }

    /**
     * 쿠키를 추가 한다.
     * @param response
     * @param cookieMap
     * @param isHttpOnly
     * @param isSecure
     * @param domain
     */
    public void addCookies(
            HttpServletResponse response,
            Map<String, String> cookieMap,
            boolean isHttpOnly,
            boolean isSecure,
            String domain) {
        this.addCookies(response, cookieMap, getDefaultMaxAge(), isHttpOnly, isSecure, domain);
    }

    /**
     * 쿠키를 추가 한다.
     * @param response
     * @param cookieMap
     * @param maxAge
     */
    public void addCookies(HttpServletResponse response, Map<String, String> cookieMap, int maxAge) {
        this.addCookies(response, cookieMap, maxAge, defaultHttpOnly);
    }

    /**
     * 쿠키를 추가 한다.
     * @param response
     * @param cookieMap
     * @param maxAge
     * @param domain
     */
    public void addCookies(HttpServletResponse response, Map<String, String> cookieMap, int maxAge, String domain) {
        this.addCookies(response, cookieMap, maxAge, defaultHttpOnly, domain);
    }

    /**
     * 쿠키를 추가 한다.
     * @param response
     * @param cookieMap
     * @param maxAge
     * @param isHttpOnly
     */
    public void addCookies(
            HttpServletResponse response, Map<String, String> cookieMap, int maxAge, boolean isHttpOnly) {
        this.addCookies(response, cookieMap, maxAge, isHttpOnly, defaultSecure);
    }

    /**
     * 쿠키를 추가 한다.
     * @param response
     * @param cookieMap
     * @param maxAge
     * @param isHttpOnly
     * @param domain
     */
    public void addCookies(
            HttpServletResponse response,
            Map<String, String> cookieMap,
            int maxAge,
            boolean isHttpOnly,
            String domain) {
        this.addCookies(response, cookieMap, maxAge, isHttpOnly, defaultSecure, domain);
    }

    /**
     * 쿠키를 추가 한다.
     * @param response
     * @param cookieMap
     * @param maxAge
     * @param isHttpOnly
     * @param isSecure
     */
    public void addCookies(
            HttpServletResponse response,
            Map<String, String> cookieMap,
            int maxAge,
            boolean isHttpOnly,
            boolean isSecure) {

        this.addCookies(response, cookieMap, maxAge, isHttpOnly, isSecure, null);
    }

    /**
     * 쿠키를 추가 한다.
     * @param response
     * @param cookieMap
     * @param maxAge
     * @param isHttpOnly
     * @param isSecure
     * @param domain
     */
    public void addCookies(
            HttpServletResponse response,
            Map<String, String> cookieMap,
            int maxAge,
            boolean isHttpOnly,
            boolean isSecure,
            String domain) {

        if (cookieMap != null) {

            for (Map.Entry<String, String> entry : cookieMap.entrySet()) {
                Cookie c = this.newCookie(entry.getKey(), entry.getValue(), maxAge, isHttpOnly, isSecure, domain);

                response.addCookie(c);
            }
        }
    }

    /**
     * 쿠키를 삭제한다.
     * @param request
     * @param response
     */
    public void removeCookies(HttpServletRequest request, HttpServletResponse response) {
        removeCookies(request, response, null, null);
    }

    /**
     * 쿠키를 삭제한다.
     * @param request
     * @param response
     * @param domain
     */
    public void removeCookies(HttpServletRequest request, HttpServletResponse response, String domain) {
        removeCookies(request, response, null, domain);
    }

    /**
     * 쿠키를 삭제한다.
     * @param request
     * @param response
     * @param cookieNames 삭제할 이름
     */
    public void removeCookies(HttpServletRequest request, HttpServletResponse response, List<String> cookieNames) {
        // 이니텍 쿠키 삭제
        Cookie[] cookies = request.getCookies();

        removeCookies(cookies, response, cookieNames, null);
    }

    /**
     * 쿠키를 삭제한다.
     * @param request
     * @param response
     * @param cookieNames 삭제할 이름
     * @param domain
     */
    public void removeCookies(
            HttpServletRequest request, HttpServletResponse response, List<String> cookieNames, String domain) {
        // 이니텍 쿠키 삭제
        Cookie[] cookies = request.getCookies();

        removeCookies(cookies, response, cookieNames, domain);
    }

    /**
     * 쿠키를 삭제한다.
     * @param cookies
     * @param response
     *
     */
    public void removeCookies(Cookie[] cookies, HttpServletResponse response) {
        removeCookies(cookies, response, null, null);
    }

    /**
     * 쿠키를 삭제한다.
     * @param cookies
     * @param response
     * @param domain
     *
     */
    public void removeCookies(Cookie[] cookies, HttpServletResponse response, String domain) {
        removeCookies(cookies, response, null, domain);
    }

    /**
     * 쿠키를 삭제한다.
     * @param cookies
     * @param response
     * @param cookieNames 삭제할 이름
     */
    public void removeCookies(Cookie[] cookies, HttpServletResponse response, List<String> cookieNames) {

        removeCookies(cookies, response, cookieNames, null);
    }

    /**
     * 쿠키를 삭제한다.
     * @param cookies
     * @param response
     * @param cookieNames 삭제할 이름
     * @param domain
     */
    public void removeCookies(Cookie[] cookies, HttpServletResponse response, List<String> cookieNames, String domain) {

        if (cookies != null) {

            if (domain == null || domain.trim().length() == 0) {
                domain = this.getDefaultDomain();
            }

            for (Cookie c : cookies) {
                String name = c.getName(); // 쿠키 이름 가져오기

                if (cookieNames != null && !cookieNames.contains(name)) {
                    // 아니면
                    continue;
                }

                c.setDomain(domain);
                c.setPath(getDefaultPath());
                c.setMaxAge(0); // 유효시간을 0으로 설정
                response.addCookie(c); // 응답 헤더에 추가
            }
        }
    }

    /**
     * 쿠키를 삭제한다.
     * @param name
     * @param request
     * @param response
     */
    public void removeCookie(String name, HttpServletRequest request, HttpServletResponse response) {
        removeCookie(name, request, response, null);
    }

    /**
     * 쿠키를 삭제한다.
     * @param name
     * @param request
     * @param response
     * @param domain
     */
    public void removeCookie(String name, HttpServletRequest request, HttpServletResponse response, String domain) {

        Cookie cookie = this.getCookie(name, request);
        removeCookie(cookie, response, domain);
    }

    /**
     * 쿠키를 삭제한다.
     * @param cookie
     * @param response
     */
    public void removeCookie(Cookie cookie, HttpServletResponse response) {

        removeCookie(cookie, response, null);
    }

    /**
     * 쿠키를 삭제한다.
     * @param cookie
     * @param response
     * @param domain
     */
    public void removeCookie(Cookie cookie, HttpServletResponse response, String domain) {

        if (cookie != null) {

            if (domain == null || domain.trim().length() == 0) {
                domain = this.getDefaultDomain();
            }

            cookie.setDomain(domain);
            cookie.setPath(getDefaultPath());
            cookie.setMaxAge(0); // 유효시간을 0으로 설정
            response.addCookie(cookie); // 응답 헤더에 추가
        }
    }

    /**
     * cookie 있는지 여부 조사
     *
     * @param cookieNames
     * @param request
     * @return
     */
    public boolean isExist(List<String> cookieNames, HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();

        return this.isExist(cookieNames, cookies);
    }

    /**
     * cookie 있는지 여부 조사
     * @param cookieNames
     * @param cookies
     * @return
     */
    public boolean isExist(List<String> cookieNames, Cookie[] cookies) {
        if (cookies == null || cookies.length < 1) {
            return false;
        }

        if (cookieNames.size() == 1) {
            return this.isExist(cookieNames.get(0), cookies);
        }

        Set<String> missing = new HashSet<>(cookieNames);
        for (Cookie cookie : cookies) {
            missing.remove(cookie.getName());
            if (missing.isEmpty()) return true;
        }

        return false;
    }

    /**
     * cookie 있는지 여부 조사
     *
     * @param cookieName
     * @param request
     * @return
     */
    public boolean isExist(String cookieName, HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();

        return this.isExist(cookieName, cookies);
    }

    /**
     * cookie 있는지 여부 조사
     * @param cookieName
     * @param cookies
     * @return
     */
    public boolean isExist(String cookieName, Cookie[] cookies) {
        if (cookies == null || cookies.length < 1) {
            return false;
        }

        for (Cookie c : cookies) {
            String name = c.getName(); // 쿠키 이름 가져오기

            if (name.equals(cookieName)) {
                return true;
            }
        }

        return false;
    }

    /**
     * cookie 값을 가져온다.
     * @param name
     * @param request
     * @return
     */
    public String getValue(String name, HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();

        return this.getValue(name, cookies);
    }

    /**
     * cookie 값을 가져온다.
     *
     * @param name
     * @param cookies
     * @return
     */
    public String getValue(String name, Cookie[] cookies) {

        Cookie c = this.getCookie(name, cookies);

        if (c != null) {
            return c.getValue();
        }

        return null;
    }
}
