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
import java.beans.ConstructorProperties;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 *
 * 검색 or 필터링 기본 정보를 입력받기 위한 클래스
 * SearchParam을 불변객체로 만들기위해서 사용
 *
 * @author 		나우원(NowOne)
 * @since 		2012. 3. 21.
 * @version 	2.0
 * @see
 *
 * [ Modification Information ]
 *
 */
public class SearchInput {

    /** 중첩 입력에서 연산자를 생략하면 AND로 처리한다. */
    public record Group(Boolean or, List<Column> columnList, List<Group> groups) {}

    /**
     * 변경 가능한 DTO
     */
    public static class Param {
        private List<Entry> params = new ArrayList<>();

        /** 검색 컬럼과 키워드  목록*/
        private List<Column> columnList = new ArrayList<>();

        protected boolean isOr = false;

        private Group group;

        public Group getGroup() {
            return group;
        }

        public void setGroup(Group group) {
            this.group = group;
        }

        /** 저장된 조건을 일반 입력으로만 복원한다. 권한은 요청 처리 시 재평가한다. */
        public static Param restore(String json) {
            if (json == null || json.length() > 65536) {
                throw new IllegalArgumentException("저장 검색 크기 오류");
            }
            return Objects.requireNonNull(JsonUtil.stringToObject(json, Param.class));
        }

        /** Page 정보 필요 여부 */
        private boolean needPage = false;

        private int offset = -1;
        private int limit = -1;

        /** 페이지 쪽 수 */
        private int page = 0;

        /**  페이지 크기 */
        private int size = 10;

        /** 모두를 가지고 올지 여부 */
        private boolean isAll = false;

        /**  페이지 정렬  columnName :( ASC | DESC )  ex) userId:DESC */
        private List<Sort> sortList = new ArrayList<>();

        public List<Entry> getParams() {
            return params;
        }

        public void setParams(List<Entry> params) {
            this.params = params == null ? new ArrayList<>() : new ArrayList<>(params);
        }

        /**
         * key/value 목록을 Map 형태로 변환한다.
         *
         * <p>GraphQL SDL 의 {@code input SearchParam} 은 동적 키를 표현할 수 없어
         * {@code [SearchParamEntry]} (key·value 목록) 로 받는다. 서버 내부에서는
         * Map 으로 사용해 {@link SearchParam#getParam(String)} 로 조회한다.</p>
         *
         * @return key/value Map (null 키는 제외)
         */
        public Map<String, String> getParamMap() {
            Map<String, String> map = new HashMap<>();
            forEachParam(map::put);
            return map;
        }

        private void forEachParam(BiConsumer<String, String> consumer) {
            if (params == null) {
                return;
            }

            for (Entry entry : params) {
                if (entry == null || entry.getKey() == null) {
                    continue;
                }
                consumer.accept(entry.getKey(), Objects.requireNonNullElse(entry.getValue(), ""));
            }
        }

        /**
         * 같은 이름이 여러 번 등록되면 마지막 값을 반환한다. 등록된 값이 null이면 빈 문자열을 반환한다.
         * @param name 파라미터 이름
         * @return 값 (없으면 null)
         */
        public String getParam(String name) {
            if (name == null || params == null) {
                return null;
            }
            for (int i = params.size() - 1; i >= 0; i--) {
                Entry entry = params.get(i);
                if (entry != null && name.equals(entry.getKey())) {
                    return Objects.requireNonNullElse(entry.getValue(), "");
                }
            }
            return null;
        }

        /**
         * 파라미터를 추가한다.
         * @param key 파라미터 이름
         * @param value 파라미터 값
         */
        public void addParam(String key, String value) {

            if (key == null) {
                return;
            }

            Entry entry = new Entry();
            entry.setKey(key);
            entry.setValue(value);

            this.params.add(entry);
        }

        public List<Column> getColumnList() {
            return columnList;
        }

        public void setColumnList(List<Column> columnList) {
            this.columnList = columnList;
        }

        public void addColumn(Column column, boolean isOverwrite) {
            if (isOverwrite) {
                for (int i = 0; i < columnList.size(); i++) {
                    // 기존 컬럼과 이름(또는 식별값)이 같은지 비교
                    if (columnList.get(i).getColumn().equals(column.getColumn())) {
                        columnList.set(i, column); // 💡 해당 인덱스의 객체를 새 컬럼으로 교체
                        return; // 교체했으므로 메서드 종료
                    }
                }
            }
            this.columnList.add(column);
        }

        public boolean isOr() {
            return isOr;
        }

        public void setOr(boolean isOr) {
            this.isOr = isOr;
        }

        public boolean isNeedPage() {
            return needPage;
        }

        public void setNeedPage(boolean needPage) {
            this.needPage = needPage;
        }

        public int getOffset() {
            return offset;
        }

        public void setOffset(int offset) {
            this.offset = offset;
        }

        public int getLimit() {
            return limit;
        }

        public void setLimit(int limit) {
            this.limit = limit;
        }

        public int getPage() {
            return page;
        }

        public void setPage(int page) {
            this.page = page;
        }

        public int getSize() {
            return size;
        }

        public void setSize(int size) {
            this.size = size;
        }

        public boolean isAll() {
            return isAll;
        }

        public void setAll(boolean isAll) {
            this.isAll = isAll;
        }

        public List<Sort> getSortList() {
            return sortList;
        }

        public void setSortList(List<Sort> sortList) {
            this.sortList = sortList;
        }

        /**
         * SearchParam을 생성한다.
         *
         * @return
         */
        public SearchParam toSearchParam() {
            SearchParam.Builder builder = SearchParam.builder();
            forEachParam(builder::putParam);

            List<SearchColumn> newColumnList = new ArrayList<>();

            if (columnList != null) {
                for (Column c : columnList) {
                    if (c != null) {
                        newColumnList.add(new SearchColumn(c.getColumn(), c.getKeyword(), c.getOpType()));
                    }
                }
            }

            List<SearchSort> newSortList = new ArrayList<>();
            if (sortList != null) {
                for (Sort s : sortList) {
                    if (s != null) {
                        newSortList.add(new SearchSort(s.getColumn(), s.getOrder()));
                    }
                }
            }

            return builder.columnList(newColumnList)
                    .group(SearchGroup.from(group))
                    .sortList(newSortList)
                    .needPage(needPage)
                    .offset(offset)
                    .limit(limit)
                    .page(page)
                    .size(size)
                    .isAll(isAll)
                    .isOr(isOr)
                    .build();
        }
    }

    /**
     * 검색 파라미터 항목 (key·value).
     *
     * <p>GraphQL 입력 타입 {@code SearchParamEntry} 에 대응한다.</p>
     */
    public static class Entry {
        private String key;
        private String value;

        public String getKey() {
            return key;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }
    }

    public static class Column {
        private String column;
        private Object keyword;
        private OpType opType;

        public Column() {}

        @ConstructorProperties({"column", "keyword", "opType"})
        public Column(String column, Object keyword, OpType opType) {
            this.column = column;
            this.keyword = keyword;
            this.opType = opType;
        }

        public String getColumn() {
            return column;
        }

        public void setColumn(String column) {
            this.column = column;
        }

        public Object getKeyword() {
            return keyword;
        }

        public void setKeyword(String keyword) {
            this.keyword = keyword;
        }

        public OpType getOpType() {
            return opType;
        }

        public void setOpType(OpType opType) {
            this.opType = opType;
        }
    }

    public static class Sort {
        private String column;
        private SortOrderType order;

        public String getColumn() {
            return column;
        }

        public void setColumn(String column) {
            this.column = column;
        }

        public SortOrderType getOrder() {
            return order;
        }

        public void setOrder(SortOrderType order) {
            this.order = order;
        }
    }
}
