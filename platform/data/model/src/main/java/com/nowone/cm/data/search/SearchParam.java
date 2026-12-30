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

import com.nowone.cm.util.json.JsonUtil;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 *
 * 검색 or 필터링 기본 정보
 *
 * @author 		나우원(NowOne)
 * @since 		2012. 3. 21.
 * @version 	2.0
 * @see
 *
 * [ Modification Information ]
 *
 */
public class SearchParam implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final int DEFAULT_PAGE_SIZE = 10;

    /** 파라미터 필요에 따라 구현 key=value&key=value */
    private final Map<String, String> params;

    /** 검색 컬럼과 키워드  목록*/
    private final List<SearchColumn> columnList;

    private final SearchGroup group;

    /** Page 정보 필요 여부 */
    private final boolean needPage;

    private final int offset;
    private final int limit;

    /** 페이지 쪽 수,  0 부터 시작  */
    private final int page;

    /**  페이지 크기 */
    private final int size;

    /** or 여부 */
    private final boolean isOr;

    /** 모두를 가지고 올지 여부  */
    private final boolean isAll;

    /** 돌려주는 목록에 암호화 데이터를 복호화한 원본 데이터  여부 */
    private final boolean isOrigin;

    /**  페이지 정렬  columnName :( ASC | DESC )  ex) userId:DESC */
    private final List<SearchSort> sortList;

    public static class Builder {

        private Map<String, String> params = new HashMap<>();

        /** 검색 컬럼과 키워드  목록*/
        private List<SearchColumn> columnList = new ArrayList<>();

        private SearchGroup group;

        /** 기존 평면 조건에 추가로 AND 결합할 중첩 조건이다. */
        public Builder group(SearchGroup group) {
            this.group = group;
            return this;
        }

        /** Page 정보 필요 여부 */
        private boolean needPage = false;

        private int offset = -1;
        private int limit = -1;

        /** 페이지 쪽 수 */
        private int page = 0;

        /**  페이지 크기 */
        private int size = DEFAULT_PAGE_SIZE;

        /** or 여부 */
        private boolean isOr = false;

        /** 모두를 가지고 올지 여부 */
        private boolean isAll = false;

        private boolean isOrigin = false;

        /**  페이지 정렬  columnName :( ASC | DESC )  ex) userId:DESC */
        private List<SearchSort> sortList = new ArrayList<>();

        public Builder() {}

        /**
         * 기본 값을 복사할 때 사용하는 생성자
         * @param sp
         */
        public Builder(SearchParam sp) {
            this.params.putAll(sp.params);
            this.columnList.addAll(sp.columnList);
            this.group = sp.group;
            this.sortList.addAll(sp.sortList);
            this.needPage = sp.needPage;
            this.offset = sp.offset;
            this.limit = sp.limit;
            this.page = sp.page;
            this.size = sp.size;
            this.isOr = sp.isOr;
            this.isAll = sp.isAll;
            this.isOrigin = sp.isOrigin;
        }

        public SearchParam build() {
            return new SearchParam(this);
        }

        public Builder params(Map<String, String> params) {
            if (params != null) {
                this.params.putAll(params);
            }

            return this;
        }

        public Builder putParam(String name, String value) {

            this.params.put(name, value);

            return this;
        }

        public Builder needPage(boolean needPage) {
            this.needPage = needPage;

            return this;
        }

        public Builder page(int page) {
            this.page = page;

            return this;
        }

        public Builder size(int size) {
            this.size = size;

            return this;
        }

        public Builder offset(int offset) {
            this.offset = offset;

            return this;
        }

        public Builder limit(int limit) {
            this.limit = limit;

            return this;
        }

        public Builder isOr(boolean isOr) {
            this.isOr = isOr;

            return this;
        }

        public Builder isAll(boolean isAll) {
            this.isAll = isAll;

            return this;
        }

        public Builder isOrigin(boolean isOrigin) {
            this.isOrigin = isOrigin;

            return this;
        }

        public Builder columnList(List<SearchColumn> columnList) {
            if (columnList != null) {
                this.columnList = new ArrayList<>(columnList);
            }

            return this;
        }

        public Builder addColumn(String column, Object keyword) {
            return addColumn(new SearchColumn(column, keyword));
        }

        public Builder addColumn(String column, Object keyword, OpType opType) {
            return addColumn(new SearchColumn(column, keyword, opType));
        }

        /**
         * 검색 컬럼을 추가한다.
         * @param searchColumn
         */
        public Builder addColumn(SearchColumn searchColumn) {
            if (searchColumn.getColumn() == null || searchColumn.getOpType() == null) {
                return this;
            }

            if (!columnList.contains(searchColumn)) {
                columnList.add(searchColumn);
            }

            return this;
        }

        public Builder sortList(List<SearchSort> sortList) {
            if (sortList != null) {
                this.sortList = new ArrayList<>(sortList);
            }

            return this;
        }

        public Builder addSort(String column, SortOrderType order) {
            return addSort(new SearchSort(column, order));
        }

        /**
         * 정렬 조건을 추가한다.
         * @param searchSort
         */
        public Builder addSort(SearchSort searchSort) {

            String column = searchSort.getColumn();
            if (column == null || searchSort.getOrder() == null) {
                return this;
            }

            for (int i = 0; i < sortList.size(); i++) {
                if (sortList.get(i).getColumn().equals(column)) {
                    sortList.set(i, searchSort);
                    return this;
                }
            }

            sortList.add(searchSort);
            return this;
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(SearchParam sp) {
        return new Builder(sp);
    }

    public Builder toBuilder() {
        return new Builder(this);
    }

    private SearchParam(Builder builder) {
        this.group = builder.group;
        if (group != null) {
            SearchGroup.checkLimits(
                    group.columnList().size(), group.groups(), 1, SearchGroup.MAX_NODES - builder.columnList.size());
        }
        this.params = Collections.unmodifiableMap(new HashMap<>(builder.params));
        this.columnList = Collections.unmodifiableList(new ArrayList<>(builder.columnList));
        this.sortList = Collections.unmodifiableList(new ArrayList<>(builder.sortList));
        this.needPage = builder.needPage;
        this.offset = builder.offset;
        this.limit = builder.limit;
        this.page = builder.page;
        this.size = builder.size;
        this.isOr = builder.isOr;
        this.isAll = builder.isAll;
        this.isOrigin = builder.isOrigin;
    }

    public SearchParam() {
        this(new Builder());
    }

    public boolean isNeedPage() {
        return needPage;
    }

    public boolean isOr() {
        return isOr;
    }

    public boolean isAll() {
        return isAll;
    }

    public boolean isOrigin() {
        return isOrigin;
    }

    /**
     * 0 부터 시작
     * @return
     */
    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public int getOffset() {

        if (offset < 0 && isNeedPage()) {
            int normalizedPage = Math.max(page, 0);
            int normalizedSize = size > 0 ? size : DEFAULT_PAGE_SIZE;
            long calculatedOffset = (long) normalizedPage * normalizedSize;
            return calculatedOffset > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) calculatedOffset;
        }

        return offset;
    }

    public int getLimit() {

        if (offset < 0 && isNeedPage()) {
            return size > 0 ? size : DEFAULT_PAGE_SIZE;
        }

        return limit;
    }

    public SearchGroup getGroup() {
        return group;
    }

    public boolean hasConditions() {
        return !columnList.isEmpty() || group != null;
    }

    /** 조인 계획과 필드 권한 검사용이며 실제 실행 순서와 논리 연산은 그룹 구조를 따른다. */
    public Stream<SearchColumn> allColumns() {
        return group == null ? columnList.stream() : Stream.concat(columnList.stream(), group.columns());
    }

    Set<String> parameterNames() {
        return params.keySet();
    }

    /** 사용자별 저장소에는 권한 판정과 내부 원문 조회 옵션을 제외한 검색 입력만 보관한다. */
    public String save() {
        String json = JsonUtil.objectToString(toRestSearchInput());
        if (json.length() > 65536) {
            throw new IllegalArgumentException("저장 검색 크기 오류");
        }
        return json;
    }

    public List<SearchColumn> getColumnList() {
        return columnList;
    }

    public List<SearchSort> getSortList() {
        return sortList;
    }

    public String getParam(String name) {
        return params.get(name);
    }

    /**
     * 원격 검색 요청에 사용할 입력 객체로 변환한다. 계산된 페이징 값이 아닌 원래 입력값을 전송한다.
     *
     * @return 기존 검색 입력 계약에 맞춘 전송 객체
     * @throws IllegalArgumentException 내부 전용 {@code origin} 옵션이 설정된 경우
     */
    public SearchInput.Param toRestSearchInput() {
        if (isOrigin) {
            throw new IllegalArgumentException("origin=true is not supported for remote searches");
        }

        SearchInput.Param input = new SearchInput.Param();
        if (group != null) {
            input.setGroup(group.toInput());
        }
        params.forEach(input::addParam);
        for (SearchColumn column : columnList) {
            if (column != null) {
                input.addColumn(
                        new SearchInput.Column(column.getColumn(), column.getKeyword(), column.getOpType()), false);
            }
        }
        for (SearchSort sort : sortList) {
            if (sort != null) {
                SearchInput.Sort inputSort = new SearchInput.Sort();
                inputSort.setColumn(sort.getColumn());
                inputSort.setOrder(sort.getOrder());
                input.getSortList().add(inputSort);
            }
        }
        input.setNeedPage(needPage);
        input.setOffset(offset);
        input.setLimit(limit);
        input.setPage(page);
        input.setSize(size);
        input.setOr(isOr);
        input.setAll(isAll);
        return input;
    }

    /**
     * 이미 컬럼값이 있는지 비교
     * @param name
     * @return
     */
    public boolean existColumn(String name) {

        if (columnList == null || columnList.isEmpty()) {
            return false;
        }

        for (SearchColumn c : columnList) {
            if (c.getColumn().equals(name)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 이미 컬럼값이 있는지 비교
     * @param name
     * @return
     */
    public boolean existSort(String name) {

        if (sortList == null || sortList.isEmpty()) {
            return false;
        }

        for (SearchSort c : sortList) {
            if (c.getColumn().equals(name)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 입력한 query에서 사용시 검색 컬럼과 키워드를 map 형태로 돌려준다.
     * column 이름이 같으면 마지막 조건만 반환
     * @return
     */
    public Map<String, Object> getColumnMap() {
        Map<String, Object> map = new HashMap<>();
        if (columnList == null || columnList.isEmpty()) {
            return map;
        }

        for (SearchColumn c : columnList) {
            map.put(c.getColumn(), c.getKeyword());
        }

        return map;
    }

    /**
     *
     * 입력한 query에서 사용시 검색 컬럼과 정렬순서를 map 형태로 돌려준다.
     *
     * @return
     */
    public Map<String, SortOrderType> getSortMap() {
        Map<String, SortOrderType> map = new HashMap<>();
        if (sortList == null || sortList.isEmpty()) {
            return map;
        }

        for (SearchSort c : sortList) {
            map.put(c.getColumn(), c.getOrder());
        }

        return map;
    }
}
