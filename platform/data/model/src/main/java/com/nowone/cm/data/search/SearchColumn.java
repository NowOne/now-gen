/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:11:11
 */
package com.nowone.cm.data.search;

import java.io.Serializable;
import java.util.Objects;

/**
 * where 조건.
 *
 * <p>H-5: {@code keyword}는 {@code String} 또는 {@code List<?>} (주로 IN/NOT_IN용) 모두 허용.
 * 기존 {@code String} 사용처는 그대로 동작하며, IN 절에서는 {@code List<String>}을 직접 전달할 수 있다.</p>
 */
public class SearchColumn implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String column;
    private final Object keyword;
    private final OpType opType;

    public SearchColumn(String column) {
        this(column, OpType.NULL);
    }

    public SearchColumn(String column, OpType opType) {
        this(column, null, opType);
    }

    public SearchColumn(String column, Object keyword) {
        this(column, keyword, OpType.EQUAL);
    }

    /**
     * H-5: Object keyword 오버로드. IN/NOT_IN에서 {@code List<String>} 등을 직접 전달.
     */
    public SearchColumn(String column, Object keyword, OpType opType) {
        this.column = column;
        this.keyword = keyword;
        this.opType = opType;
    }

    public String getColumn() {
        return column;
    }

    /**
     * @return keyword (String 또는 List<?>). 호출처에서 타입 확인 후 사용.
     */
    public Object getKeyword() {
        return keyword;
    }

    public OpType getOpType() {
        if (opType == null) {
            return OpType.EQUAL;
        }

        return opType;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof SearchColumn other)) {
            return false;
        }
        return Objects.equals(column, other.column)
                && Objects.equals(keyword, other.keyword)
                && getOpType() == other.getOpType();
    }

    @Override
    public int hashCode() {
        return Objects.hash(column, keyword, getOpType());
    }

    @Override
    public String toString() {
        return column + "," + (keyword != null ? keyword : "") + "," + (opType != null ? opType.name() : "");
    }
}
