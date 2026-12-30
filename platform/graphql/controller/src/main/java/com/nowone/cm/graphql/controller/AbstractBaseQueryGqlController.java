package com.nowone.cm.graphql.controller;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchFieldPolicy;
import com.nowone.cm.data.search.SearchGroup;
import com.nowone.cm.data.search.SearchInput;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import graphql.schema.DataFetchingEnvironment;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/**
 * query 공통 클래스
 * @param <D>
 * @param <ID>
 */
public abstract class AbstractBaseQueryGqlController<D extends CmmDTO.DTO, ID> {

    protected final GqlService<D, ID> service;

    protected final LoggedInfoService loggedInfoService;

    private List<SearchFieldPolicy> searchPolicies = List.of();

    /** 정책이 여러 개면 모든 정책이 허용해야 한다. */
    @Autowired(required = false)
    protected void setSearchPolicies(List<SearchFieldPolicy> policies) {
        this.searchPolicies = List.copyOf(policies);
    }

    protected AbstractBaseQueryGqlController(GqlService<D, ID> service, LoggedInfoService loggedInfoService) {
        this.service = service;
        this.loggedInfoService = loggedInfoService;
    }

    /**
     * 현재 선택한 회사(tenant) OID를 반환한다.
     *
     */
    protected String currentCompOid() {
        return GqlRequestContext.requireCompOid();
    }

    /**
     * 검색시 compOid 필요 여부
     * @return
     */
    protected boolean isCompOid() {
        return false;
    }

    /**
     * SearchParam으로 변경한다.
     * 그 중간에 필요한 로직 추가
     * @param searchInput
     * @return
     */
    protected SearchParam toSearchParam(SearchInput.Param searchInput) {

        if (searchInput == null || isDefaultEmpty(searchInput)) {
            // 호출자의 페이징 상태를 바꾸지 않고 기본 첫 페이지로 검색한다.
            searchInput = new SearchInput.Param();
            searchInput.setNeedPage(true);
        }

        SearchParam search = searchInput.toSearchParam();
        for (SearchFieldPolicy policy : searchPolicies) {
            policy.validate(getClass(), search);
        }
        if (!isCompOid()) {
            return search;
        }
        // 서버의 필수 회사 조건은 사용자가 지정한 OR 바깥에 둔다.
        SearchParam.Builder builder = search.toBuilder();
        if (search.isOr() && !search.getColumnList().isEmpty()) {
            SearchGroup original = new SearchGroup(true, search.getColumnList(), List.of());
            SearchGroup combined = search.getGroup() == null
                    ? original
                    : new SearchGroup(false, List.of(), List.of(original, search.getGroup()));
            builder.columnList(List.of()).group(combined);
        }
        return builder.isOr(false).addColumn("compOid", currentCompOid()).build();
    }

    private boolean isDefaultEmpty(SearchInput.Param searchInput) {
        return searchInput.getGroup() == null
                && (searchInput.getColumnList() == null
                        || searchInput.getColumnList().isEmpty())
                && !hasParamKey(searchInput.getParams())
                && (searchInput.getSortList() == null
                        || searchInput.getSortList().isEmpty())
                && !searchInput.isOr()
                && !searchInput.isNeedPage()
                && !searchInput.isAll()
                && searchInput.getPage() == 0
                && searchInput.getSize() == 10
                && searchInput.getOffset() == -1
                && searchInput.getLimit() == -1;
    }

    private static boolean hasParamKey(List<SearchInput.Entry> params) {
        if (params == null) {
            return false;
        }
        for (SearchInput.Entry entry : params) {
            if (entry != null && entry.getKey() != null) {
                return true;
            }
        }
        return false;
    }

    // --- Query 계층 공통 매핑 ---

    // Object parent 인자를 추가하여 Spring이 계층 구조를 인식하게 합니다.
    @SchemaMapping(field = "get")
    public D get(@Argument(name = "oid") ID oid, DataFetchingEnvironment env) {
        return service.get(oid);
    }

    @SchemaMapping(field = "list")
    public List<D> list(@Argument(name = "searchParam") SearchInput.Param searchInput, DataFetchingEnvironment env) {
        return service.list(toSearchParam(searchInput));
    }

    @SchemaMapping(field = "listWithPage")
    public PageResult<D> listWithPage(
            @Argument(name = "searchParam") SearchInput.Param searchInput, DataFetchingEnvironment env) {
        return service.listWithPage(toSearchParam(searchInput));
    }

    @SchemaMapping(field = "count")
    public Long count(@Argument(name = "searchParam") SearchInput.Param searchInput, DataFetchingEnvironment env) {
        return service.count(toSearchParam(searchInput));
    }

    @SchemaMapping(field = "countAll")
    public Long countAll(DataFetchingEnvironment env) {
        return service.countAll();
    }
}
