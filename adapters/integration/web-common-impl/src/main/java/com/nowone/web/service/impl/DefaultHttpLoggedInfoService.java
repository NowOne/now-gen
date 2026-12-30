package com.nowone.web.service.impl;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoggedInfoService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

@Service("defaultHttpLoggedInfoService")
public class DefaultHttpLoggedInfoService implements HttpLoggedInfoService {

    @Override
    public CmUserInfo loginUser(HttpServletRequest request) {
        // TODO Auto-generated method stub
        return null;
    }

    @Override
    public boolean isLogin(HttpServletRequest request) {
        return false;
    }
}
