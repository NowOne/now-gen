/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-30 11:49:21
 */

package com.nowone.login.service;

import com.nowone.cm.service.CmService;
import com.nowone.login.cmm.dto.LoginHistory;

/**
 * Interface
 * @Resource(name="${bean.login.history.service:defaultLoginHistoryService}")
 */
public interface LoginHistoryService extends CmService<LoginHistory.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

}
