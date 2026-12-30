package com.nowone.cm.data.persistence.abst;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchGroup;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SearchSort;
import com.nowone.cm.data.search.SearchUtil;
import com.nowone.cm.data.search.SortOrderType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Map 데이터 서비스
 */
public abstract class AbstractLocalDataAdapter<D, ID> {
    private static final int DEFAULT_PAGE_OFFSET = 0;
    private static final int DEFAULT_PAGE_SIZE = 10;

    private record PageWindow(int page, int size, int offset) {}

    /**
     * 아이디를 이용해서 정보를 가져온다.
     * @param oid
     * @return
     */
    public abstract D get(ID oid);

    /**
     *  정보가 있는지 검사
     * @param oid
     * @return
     */
    public abstract boolean isExist(ID oid);

    /**
     *  정보를 추가한다.
     * @param dto
     * @return
     */
    public abstract D add(D dto);

    /**
     * 정보를 수정한다.
     * @param dto
     * @return
     */
    public abstract D edit(D dto);

    /**
     *  정보를 삭제한다.
     * @param oid
     */
    public abstract void remove(ID oid);

    /**
     *  모든 정보를 삭제한다.
     */
    public abstract void clear();

    /**
     * 모든 목록을 가져온다.
     * @return
     */
    public abstract List<D> listAll();

    /**
     * 키를 가져온다.
     * @param dto
     * @return
     */
    public abstract ID getKey(D dto);

    /**
     * 이름으로 값을 가져온다.
     * @param dto
     * @param name
     * @return
     */
    public abstract Object getValue(D dto, String name);

    /**
     * 새로운 데이터로 변경하는 기능
     * 기본은 아무일도 하지 않느다. 필요하면 자식에서 구현한다.
     * @param dataList
     */
    public abstract void replace(List<Map<String, Object>> dataList);

    /**
     *  정보를 저장한다.
     * @param dto
     * @return
     */
    public D save(D dto) {
        Objects.requireNonNull(dto, "dto");
        ID key = Objects.requireNonNull(getKey(dto), "data key");
        return isExist(key) ? edit(dto) : add(dto);
    }

    /**
     *  목록을 가져온다.
     * @param sp
     * @return
     */
    public List<D> list(SearchParam sp) {
        return list(listAll(), sp);
    }

    /**
     *  페이징 정보를 이용하여 목록을 페이지 정보와 함께 가져온다.
     * @param sp
     * @return
     */
    public PageResult<D> listWithPage(SearchParam sp) {
        return listWithPage(listAll(), sp);
    }

    /**
     *  모든 개수를 가져온다.
     * @return
     */
    public long countAll() {
        List<D> list = listAll();

        return list.size();
    }

    /**
     *  검색 조건으로 개수를 가져온다.
     * @param sp
     * @return
     */
    public long count(SearchParam sp) {
        return count(listAll(), sp);
    }

    // 구현체 ==============================================

    /**
     * 두값(DTO)을 비교한다.
     * @param a
     * @param b
     * @return
     */
    protected int compare(Object a, Object b) {
        return SearchUtil.compare(a, b);
    }

    protected int compare(String a, String b) {
        return SearchUtil.compare(a, b);
    }

    /**
     * SearchSort를 이용해서 두값을 비교하여 정렬한다.
     * @param a
     * @param b
     * @param sortList
     * @return
     */
    protected int compareSort(D a, D b, List<SearchSort> sortList) {
        for (SearchSort ssort : sortList) {
            Object aValue = getValue(a, ssort.getColumn());
            Object bValue = getValue(b, ssort.getColumn());

            if (aValue == null && bValue == null) {
                continue;
            }

            // null은 정렬 방향과 무관하게 마지막에 배치한다.
            if (aValue == null) {
                return 1;
            }
            if (bValue == null) {
                return -1;
            }

            int subResult = compare(aValue, bValue);
            if (subResult == 0) {
                continue;
            }

            return SortOrderType.ASC == ssort.getOrder() ? subResult : -subResult;
        }

        return 0;
    }

    /**
     * where 검색
     * @param elem
     * @param sColumn
     * @return
     */
    protected boolean searchWhere(D elem, SearchColumn sColumn) {
        Object value = getValue(elem, sColumn.getColumn());
        return SearchUtil.isWhere(value, sColumn);
    }

    /**
     * where 검색
     * @param elem
     * @param scList
     * @return
     */
    protected boolean searchWhere(D elem, List<SearchColumn> scList, boolean isOr) {

        for (SearchColumn sc : scList) {
            boolean matches = searchWhere(elem, sc);
            // OR는 첫 일치에서, AND는 첫 불일치에서 결과가 결정된다.
            if (matches == isOr) {
                return matches;
            }
        }
        return !isOr;
    }

    private Stream<D> matchingRows(List<D> list, SearchParam sp) {
        List<SearchColumn> columns = SearchUtil.prepareLocalColumns(sp.getColumnList());
        boolean isOr = sp.isOr();
        Stream<D> rows = list.stream();
        if (!columns.isEmpty()) {
            rows = rows.filter(elem -> searchWhere(elem, columns, isOr));
        }
        return sp.getGroup() == null ? rows : rows.filter(groupFilter(sp.getGroup()));
    }

    /** 각 그룹의 IN 목록과 하위 조건은 행마다 다시 생성하지 않는다. */
    private Predicate<D> groupFilter(SearchGroup group) {
        List<SearchColumn> columns = SearchUtil.prepareLocalColumns(group.columnList());
        List<Predicate<D>> children =
                group.groups().stream().map(this::groupFilter).toList();
        return row -> {
            if (searchWhere(row, columns, group.or()) == group.or()) {
                return group.or();
            }
            for (Predicate<D> child : children) {
                if (child.test(row) == group.or()) {
                    return group.or();
                }
            }
            return !group.or();
        };
    }

    /**
     * 검색및 정렬
     * @param list
     * @param sp
     * @return
     */
    protected List<D> listBySearchSort(List<D> list, SearchParam sp) {
        if (list.isEmpty()) {
            return new ArrayList<>();
        }

        List<D> searchList = !sp.hasConditions()
                ? new ArrayList<>(list)
                : matchingRows(list, sp).collect(Collectors.toCollection(ArrayList::new));

        if (!sp.getSortList().isEmpty()) {
            searchList.sort((a, b) -> compareSort(a, b, sp.getSortList()));
        }

        return searchList;
    }

    /**
     * 페이지 분할
     * @param list
     * @param sp
     * @return
     */
    private PageWindow normalizePage(SearchParam sp) {
        int pageSize = sp.getLimit() > 0 ? sp.getLimit() : (sp.getSize() > 0 ? sp.getSize() : DEFAULT_PAGE_SIZE);
        int requestedOffset = sp.getOffset();

        if (requestedOffset >= 0) {
            return new PageWindow(requestedOffset / pageSize, pageSize, requestedOffset);
        }

        int page = Math.max(sp.getPage(), 0);
        long calculatedOffset = (long) page * pageSize;
        int offset = calculatedOffset > Integer.MAX_VALUE
                ? Integer.MAX_VALUE
                : Math.max((int) calculatedOffset, DEFAULT_PAGE_OFFSET);
        return new PageWindow(page, pageSize, offset);
    }

    protected List<D> listPage(List<D> list, SearchParam sp) {
        return listPage(list, normalizePage(sp));
    }

    private List<D> listPage(List<D> list, PageWindow pageWindow) {
        int start = pageWindow.offset();
        if (start >= list.size()) {
            return new ArrayList<>();
        }

        long calculatedEnd = (long) start + pageWindow.size();
        int end = (int) Math.min(calculatedEnd, list.size());
        return new ArrayList<>(list.subList(start, end));
    }

    /**
     *  모든 데이터를 가져와서 검색할때 사용
     * @param list
     * @param sp
     * @return
     */
    protected List<D> list(List<D> list, SearchParam sp) {
        List<D> searchList = listBySearchSort(list, sp);

        if (searchList.isEmpty()) {
            return searchList;
        }

        if (sp.isAll()) {
            return searchList;
        }

        return listPage(searchList, sp);
    }

    /**
     * 모든 데이터를 가져와서 검색할때 사용
     * @param list
     * @param sp
     * @return
     */
    protected PageResult<D> listWithPage(List<D> list, SearchParam sp) {

        List<D> searchList = listBySearchSort(list, sp);
        long totalCount = searchList.size();

        if (sp.isAll()) {
            return new PageResult<>(searchList, 0, searchList.size(), totalCount);
        }

        PageWindow pageWindow = normalizePage(sp);
        List<D> pageList = listPage(searchList, pageWindow);

        return new PageResult<>(pageList, pageWindow.page(), pageWindow.size(), totalCount);
    }

    /**
     * 모든 데이터를 가져와서 검색후 개수를 돌려준다.
     * @param list
     * @param sp
     * @return
     */
    protected long count(List<D> list, SearchParam sp) {
        if (list.isEmpty()) {
            return 0;
        }

        if (!sp.hasConditions()) {
            return list.size();
        }

        return matchingRows(list, sp).count();
    }
}
