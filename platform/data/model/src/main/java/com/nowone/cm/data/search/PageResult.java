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

import java.util.List;

public class PageResult<T> {

    private int page = 0;
    private int size = 10;
    private long totalCount = 0;

    private List<T> list;

    public PageResult() {}

    public PageResult(List<T> list) {
        this.list = list;
        if (list != null) {
            this.totalCount = list.size();
        }
    }

    public PageResult(List<T> list, int page, int size, long totalCount) {
        this.list = list;
        this.page = page;
        this.size = size;
        this.totalCount = totalCount;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public int getTotalPages() {

        if (size < 1) {
            return 0;
        }

        if (totalCount < 1) {
            return 0;
        }

        int pageCount = (int) (totalCount / size);

        if (totalCount % size != 0) {
            pageCount++;
        }

        return pageCount;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public List<T> getList() {
        return list;
    }

    public boolean hasList() {
        return list != null && !list.isEmpty();
    }
}
