package com.nowone.cm.service;

import com.nowone.cm.dto.CmmDTO;

/**
 * 로그성 데이터를 기록하는 서비스
 *
 */
public interface LogDataService {

    String LOGIN_HISTORY = "LoginHistory";

    void addLog(String type, CmmDTO.Holder holder);
}
