/*
 * Copyright 2024 ⓒNowOne Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-09-04 17:19:08
 */

package com.nowone.cm.restclient.controller;

import com.nowone.cm.data.search.DataParam;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchFieldPolicy;
import com.nowone.cm.data.search.SearchInput;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.dto.GeneralDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.persistence.CmRepository;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class AbstractRepositoryRestController<D, I, ID> extends AbstractCmRestController<D> {

    private List<SearchFieldPolicy> searchPolicies = List.of();

    @Autowired(required = false)
    protected void setSearchPolicies(List<SearchFieldPolicy> policies) {
        this.searchPolicies = List.copyOf(policies);
    }

    private SearchParam checkedSearch(SearchInput.Param input) {
        SearchParam search = input.toSearchParam();
        for (SearchFieldPolicy policy : searchPolicies) {
            policy.validate(getClass(), search);
        }
        return search;
    }

    protected abstract D inputToDTO(I input);

    protected abstract ID inputToID(I input);

    protected abstract CmRepository<D, ID> getCmRepository();

    /**
     * 공통 실행 템플릿: 모든 메서드에서 반복되는 try-catch와 에러 처리를 통합
     * @param <T>
     * @param supplier
     * @return
     */
    protected <T> CmmDTO.Response<T> executeResponse(Supplier<T> supplier) {
        try {
            return new CmmDTO.Response<>(supplier.get());
        } catch (Exception e) {
            return processError(e);
        }
    }

    protected CmmDTO.Response<Boolean> addAll(CmmDTO.Request<List<I>> request) {
        return executeResponse(() -> {
            List<D> dtoList = request.getData().stream().map(this::inputToDTO).collect(Collectors.toList());

            getCmRepository().addAll(dtoList);

            return Boolean.TRUE;
        });
    }

    public CmmDTO.Response<D> add(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            return getCmRepository().add(inputToDTO(request.getData()));
        });
    }

    public CmmDTO.Response<D> edit(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            return getCmRepository().edit(inputToDTO(request.getData()));
        });
    }

    public CmmDTO.Response<D> remove(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            return getCmRepository().remove(inputToDTO(request.getData()));
        });
    }

    public CmmDTO.Response<D> get(CmmDTO.Request<I> request) {
        return executeResponse(() -> {
            return getCmRepository().get(inputToID(request.getData()));
        });
    }

    public CmmDTO.Response<D> getFirst(CmmDTO.Request<SearchInput.Param> request) {
        return executeResponse(() -> {
            return getCmRepository().getFirst(checkedSearch(request.getData()));
        });
    }

    public CmmDTO.Response<List<D>> list(CmmDTO.Request<SearchInput.Param> request) {
        return executeResponse(() -> {
            return getCmRepository().list(checkedSearch(request.getData()));
        });
    }

    public CmmDTO.Response<PageResult<D>> listWithPage(CmmDTO.Request<SearchInput.Param> request) {
        return executeResponse(() -> {
            return getCmRepository().listWithPage(checkedSearch(request.getData()));
        });
    }

    public CmmDTO.Response<Long> count(CmmDTO.Request<SearchInput.Param> request) {
        return executeResponse(() -> {
            return getCmRepository().count(checkedSearch(request.getData()));
        });
    }

    public CmmDTO.Response<Long> countAll() {
        return executeResponse(() -> {
            return getCmRepository().countAll();
        });
    }

    public CmmDTO.Response<GeneralDTO> callByType(CmmDTO.Request<DataParam> request) {
        return executeResponse(() -> {
            if (request == null || request.getData() == null) {
                throw new CmException(CmErrorCode.PARAM_NOT_FOUND);
            }
            return getCmRepository().callByType(request.getData());
        });
    }
}
