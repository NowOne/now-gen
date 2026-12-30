package com.nowone.web.cm.http.action;

import com.nowone.cm.action.CmAction;
import org.springframework.http.ResponseEntity;

/**
 * rest 호출 httpCommand
 */
public interface RestAction extends CmAction<HttpParam, ResponseEntity<?>> {}
