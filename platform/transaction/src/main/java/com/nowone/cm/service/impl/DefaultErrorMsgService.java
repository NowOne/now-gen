package com.nowone.cm.service.impl;

import com.nowone.cm.service.abst.AbstractErrorMsgService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service("defaultErrorMsgService")
public class DefaultErrorMsgService extends AbstractErrorMsgService {

    public DefaultErrorMsgService(
            @Value("${login.error.msg.type:SIMPLE}") String loginErrorMsgType,
            @Value("${login.error.simple.type.excludes:}") String simpleTypeExcludes,
            @Value("#{environment['login.throw.error.codes'] ?: ''}") String throwErrorCodes) {
        super(loginErrorMsgType, simpleTypeExcludes, throwErrorCodes);
    }
}
