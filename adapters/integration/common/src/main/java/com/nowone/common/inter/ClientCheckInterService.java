package com.nowone.common.inter;

import com.nowone.common.dto.ClientCheck;

/**
 * Resource(name="${bean.client.check.service:defaultClientCheckService}")
 */
public interface ClientCheckInterService {

    /**
     * cleint validate를 검사하고 검사가 성공하면 Client의 정보를 돌려준다.
     * @param request
     * @return
     */
    ClientCheck.Response checkAndInfo(ClientCheck.Request request);

    /**
     * 사용자가 client에 속해 있는지 검사
     * @param request
     * @return
     */
    ClientCheck.Response validUser(ClientCheck.Request request);
}
