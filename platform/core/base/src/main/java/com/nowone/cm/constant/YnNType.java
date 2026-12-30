/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.constant;

public enum YnNType {
    Y("true"),
    N("false");

    private String boolString;

    private YnNType(String boolString) {
        this.boolString = boolString;
    }

    public boolean isEqual(String value) {

        if (value == null) {
            return false;
        }

        if (boolString.equalsIgnoreCase(value)) {
            return true;
        }

        return this.name().equalsIgnoreCase(value);
    }

    public boolean isTrue() {
        return this == Y;
    }

    public String getValue() {
        return this.name();
    }

    public String getBoolString() {
        return boolString;
    }
}
