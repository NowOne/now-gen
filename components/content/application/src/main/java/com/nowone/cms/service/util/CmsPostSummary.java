/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-16 10:00:00
 */

package com.nowone.cms.service.util;

/**
 * 게시글 요약 도출.
 *
 * <p>사용자가 요약 문구를 입력하지 않았을 때 본문 앞부분에서 요약을 만든다.
 * 외부 호출(AI 등) 없이 서버 안에서만 계산한다.</p>
 *
 * <p>규칙은 {@code aiworks/plans/2026_11/task_m100_113_v3.md} D5b 이다.</p>
 */
public final class CmsPostSummary {

    /** 요약으로 사용할 최대 길이. */
    public static final int MAX_LENGTH = 200;

    /** 본문이 잘렸을 때 끝에 붙이는 표기. */
    public static final String ELLIPSIS = "…";

    private CmsPostSummary() {}

    /**
     * 본문에서 요약을 만든다.
     *
     * <p>① HTML 태그를 제거하고 ② 연속 공백을 한 칸으로 정규화한 뒤 ③ 앞 {@value #MAX_LENGTH} 자까지만
     * 사용한다. 200 자에서 잘렸으면 끝에 {@value #ELLIPSIS} 를 붙인다.</p>
     *
     * @param cntBody 본문 HTML
     * @return 도출한 요약. 본문이 비었으면 빈 문자열
     */
    public static String fromBody(String cntBody) {

        if (cntBody == null) return "";

        // 기존 <[^>]*> 및 \s+ 치환과 trim 순서를 유지하고, 잘릴 때는 본문 전체를 복사하지 않는다.
        StringBuilder text = new StringBuilder(Math.min(cntBody.length(), MAX_LENGTH + 1));
        boolean hasClosingTag = true;
        int end = 0;
        for (int i = 0; i < cntBody.length(); i++) {
            char c = cntBody.charAt(i);
            if (c == '<' && hasClosingTag) {
                int close = cntBody.indexOf('>', i + 1);
                hasClosingTag = close >= 0;
                if (hasClosingTag) {
                    i = close;
                    c = ' ';
                }
            }
            if (c == ' ' || (c >= '\t' && c <= '\r')) {
                if (text.isEmpty() || text.charAt(text.length() - 1) == ' ') continue;
                c = ' ';
            }
            if (text.isEmpty() && c <= ' ') continue;
            if (text.length() <= MAX_LENGTH) text.append(c);
            if (c <= ' ') continue;
            end = text.length();
            if (end > MAX_LENGTH) {
                int limit = MAX_LENGTH;
                if (Character.isSurrogatePair(text.charAt(limit - 1), text.charAt(limit))) limit--;
                return text.substring(0, limit) + ELLIPSIS;
            }
        }
        return text.substring(0, end);
    }
}
