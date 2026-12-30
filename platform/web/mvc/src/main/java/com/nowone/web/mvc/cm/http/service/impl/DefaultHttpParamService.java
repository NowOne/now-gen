package com.nowone.web.mvc.cm.http.service.impl;

import com.nowone.web.mvc.cm.http.service.abst.AbstractHttpParamService;
import org.springframework.stereotype.Service;

@Service("defaultHttpParamService")
public class DefaultHttpParamService extends AbstractHttpParamService {

    @Override
    protected boolean isUseCache() {
        return false;
    }
}
