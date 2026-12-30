package com.nowone.cm.crypto.key;

import javax.security.auth.Destroyable;

/**
 * 비밀번호를 저장하는 객체
 * 사용후 반드시 지워 준다.
 */
public interface PasswdKey extends Destroyable {
    /**
     * 디폴트 값을 가져온다.
     *
     * @return
     */
    byte[] get();

    /**
     * 값이 같은지 비교
     * @param target
     * @return
     */
    boolean isEqual(byte[] target);

    /**
     * 모두 지운다.
     */
    void clear();
}
