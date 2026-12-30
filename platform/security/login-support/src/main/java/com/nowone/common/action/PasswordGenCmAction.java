package com.nowone.common.action;

import com.nowone.cm.action.CmAction;
import com.nowone.cm.action.CmDataMap;

/**
 * random 및 fixed 비밀번호 생성
 * fixed일 경우 사용자 oid를 CmDataMap에 넣어 준다.
 */
public interface PasswordGenCmAction extends CmAction<CmDataMap, char[]> {}
