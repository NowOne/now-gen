package com.nowone.cm.sns.service;

import com.nowone.cm.dto.CmUserInfo;

/**
 * SNS 정보를 저장하는 Service
 */
public interface SnsInterService {

    /**
     * 중요 데이터를 해시 코드 만들어 반환
     * @param msg
     * @return
     */
    String hashCode(String msg);

    /**
     * 사용자 고유번호 가져오기
     * @param snsUserInfo
     * @return
     */
    String getUserOid(SnsUserInfo snsUserInfo);

    /**
     * SnsUserInfo를 이용해서 userOid를 가져온다.
     * @param snsUserInfo
     * @return
     */
    CmUserInfo getUserInfo(SnsUserInfo snsUserInfo);

    /**
     * 이미 등록 되어 있는지 여부
     * @param snsUserInfo
     * @return
     */
    boolean isExist(SnsUserInfo snsUserInfo);

    /**
     * 새로운 sns user를 등록한다.
     * userOid가 없으면 사용자및 LoginUserInfo도 등록
     * @param userOid
     * @param snsUserInfo
     */
    CmUserInfo newSnsUser(String userOid, SnsUserInfo snsUserInfo);
}
