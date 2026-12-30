package com.nowone.web.cm.http.action;

import com.nowone.cm.action.CmAction;

/**
 * HTML 응답을 반환하는 액션 인터페이스.
 * Thymeleaf 템플릿 이름 또는 정적 HTML 경로를 반환한다.
 *
 * @see CmAction
 * @see RestAction
 */
public interface HtmlAction extends CmAction<HttpParam, String> {}
