package com.nowone.web.mvc.http.action;

import com.nowone.web.cm.http.action.HttpParam;
import com.nowone.web.cm.http.action.RestAction;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service("testRestAction")
public class TestRestAction implements RestAction {

    @Override
    public ResponseEntity<String> perform(HttpParam param) {
        System.out.println("TestRestAction");

        return ResponseEntity.ok("TestRestAction");
    }
}
