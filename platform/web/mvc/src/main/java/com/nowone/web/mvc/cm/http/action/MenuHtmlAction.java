package com.nowone.web.mvc.cm.http.action;

import com.nowone.web.cm.http.action.HtmlAction;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ui.Model;

/** 최초 문서와 이후 메뉴 이동이 같은 접근 정책을 거치는 화면 액션. */
public interface MenuHtmlAction extends HtmlAction {
    /** 요청 사용자의 접근 권한을 확인하고 최초 문서에 필요한 모델과 뷰를 결정한다. */
    String getHtml(Model model, HttpServletRequest request, HttpServletResponse response);

    /** 메뉴 접근 권한을 검사한 뒤 등록된 뷰와 초기값만 준비한다. 미등록 경로는 거부한다. */
    String prepareMenu(Model model, HttpServletRequest request);
}
