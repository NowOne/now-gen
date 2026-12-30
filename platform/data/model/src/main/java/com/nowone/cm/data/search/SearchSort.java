/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.data.search;

import java.io.Serializable;

/**
 * 정렬 조건
 * @author nowone
 *
 */
public class SearchSort implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String column;
    private final SortOrderType order;

    public SearchSort(String column) {
        this(column, SortOrderType.ASC);
    }

    public SearchSort(String column, SortOrderType order) {
        this.column = column;
        this.order = order;
    }

    public String getColumn() {
        return column;
    }

    public SortOrderType getOrder() {
        return order;
    }

    @Override
    public String toString() {
        return column + "," + (order != null ? order.name() : "");
    }
}
