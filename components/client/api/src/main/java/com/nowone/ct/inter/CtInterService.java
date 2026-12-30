package com.nowone.ct.inter;

/**
 * Client Interface Service
 */
public interface CtInterService {

    /**
     * 사용자 있는지 여부
     * @param clientOid
     * @param userOid
     * @return
     */
    boolean isExistUser(String clientOid, String userOid);
}
