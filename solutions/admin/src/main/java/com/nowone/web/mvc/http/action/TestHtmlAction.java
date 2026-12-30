package com.nowone.web.mvc.http.action;

import com.nowone.web.cm.http.action.HtmlAction;
import com.nowone.web.cm.http.action.HttpParam;
import org.springframework.stereotype.Service;

@Service("testHtmlAction")
public class TestHtmlAction implements HtmlAction {

    @Override
    public String perform(HttpParam param) {
        System.out.println("TestHtmlAction");
        return null;
    }
}
