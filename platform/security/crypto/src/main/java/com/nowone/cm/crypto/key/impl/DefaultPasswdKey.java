package com.nowone.cm.crypto.key.impl;

import com.nowone.cm.crypto.key.PasswdKey;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.ClrUtil;
import java.security.MessageDigest;

/**
 * 비밀번호를 저장하는 객체
 * 사용후 반드시 지워 준다.
 */
public class DefaultPasswdKey implements PasswdKey {

    private final byte[] passwd;

    private boolean destroyed = false;

    public DefaultPasswdKey(byte[] passwd) {
        this.passwd = passwd.clone();

        ClrUtil.clear(passwd);
    }

    /**
     * 문자열 배열
     * @param charPasswd
     */
    public DefaultPasswdKey(char[] charPasswd) {
        this(charPasswd, true);
    }

    /**
     * 문자열 배열
     * @param charPasswd
     * @param isRemove 문자열 배열 삭제 여부
     */
    public DefaultPasswdKey(char[] charPasswd, boolean isRemove) {
        this.passwd = ByteUtil.charsToBytes(charPasswd, isRemove);
    }

    @Override
    public byte[] get() {
        return passwd.clone();
    }

    @Override
    public boolean isEqual(byte[] target) {
        return MessageDigest.isEqual(passwd, target);
    }

    @Override
    public void clear() {
        ClrUtil.clear(passwd);
    }

    @Override
    public void destroy() {
        clear();

        destroyed = true;
    }

    @Override
    public boolean isDestroyed() {
        return destroyed;
    }
}
