/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.key;

import com.nowone.cm.util.ClrUtil;
import java.io.Serializable;

/**
 * 서버와 공유하는 대칭키 정보
 * sso 서버화 공유하는  대칭키  주기적을 재생성
 *
 * @author nowone
 *
 */
public class ShareKeyInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    private long duration = 30; // 지속시간(분)

    private long genTime = 0; // 대칭키 생성 시간

    private byte[] symKey = null; // 대칭키

    public ShareKeyInfo() {}

    public ShareKeyInfo(long duration) {
        if (duration > 0) {
            this.duration = duration;
        }
    }

    public long getDuration() {
        return duration;
    }

    public void setDuration(long duration) {
        this.duration = duration;
    }

    public long getGenTime() {
        return genTime;
    }

    public void setGenTime(long genTime) {
        this.genTime = genTime;
    }

    public byte[] getSymKey() {
        return symKey.clone();
    }

    public boolean hasSymKey() {
        if (this.symKey != null && this.symKey.length > 0) {
            return true;
        }

        return false;
    }

    public void setSymKey(byte[] key) {
        if (key == null || key.length < 1) {
            return;
        }

        // 기존키 zeorize
        ClrUtil.clear(this.symKey);

        this.symKey = key.clone();

        this.genTime = System.currentTimeMillis();
    }

    /**
     * 공유 대칭키 사용시간 가능여부
     * @return
     */
    public boolean isAvailable() {

        if (this.duration < 1) {
            // 1분 이하면   항상 생성
            return false;
        } else if (this.genTime + (this.duration * 60000) > System.currentTimeMillis()) {
            return true;
        }

        return false;
    }

    public void destroy() {
        ClrUtil.clear(symKey);
    }
}
