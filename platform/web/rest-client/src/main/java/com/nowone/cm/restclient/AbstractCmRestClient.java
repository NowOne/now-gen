package com.nowone.cm.restclient;

import com.nowone.cm.data.search.DataParam;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.dto.GeneralDTO;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.core.ParameterizedTypeReference;

// https://tychejin.tistory.com/467

public abstract class AbstractCmRestClient<D, I, ID> extends AbstractRestClient {

    protected abstract D inputToDTO(I input);

    protected abstract D idToDTO(ID id);

    protected abstract ParameterizedTypeReference<CmmDTO.Response<I>> getResponseInputPTR();

    protected abstract ParameterizedTypeReference<CmmDTO.Response<List<I>>> getResponseInputListPTR();

    protected abstract ParameterizedTypeReference<CmmDTO.Response<PageResult<I>>> getResponseInputPageResultPTR();

    protected D requesterDTO(String url, Object data) {
        I input = executeRequest(url, data, getResponseInputPTR());
        return inputToDTO(input);
    }

    private D requesterReadDTO(String url, Object data) {
        I input = executeRequest(url, data, getResponseInputPTR());
        return input == null ? null : inputToDTO(input);
    }

    protected List<D> requesterList(String url, Object data) {
        List<I> list = executeRequest(url, data, getResponseInputListPTR());
        return toDTOList(list);
    }

    protected PageResult<D> requesterListWithPage(String url, Object data) {
        PageResult<I> result = executeRequest(url, data, getResponseInputPageResultPTR());
        return new PageResult<>(
                toDTOList(result.getList()), result.getPage(), result.getSize(), result.getTotalCount());
    }

    private List<D> toDTOList(List<I> inputs) {
        return inputs.stream().map(this::inputToDTO).collect(Collectors.toList());
    }

    // --- Public 서비스 API ---

    public D get(ID id) {
        return requesterReadDTO(getServiceName("get"), createRequest(idToDTO(id)));
    }

    public D getFirst(SearchParam sp) {
        return requesterReadDTO(getServiceName("getFirst"), createRequest(sp.toRestSearchInput()));
    }

    public D add(D dto) {
        return requesterDTO(getServiceName("add"), createRequest(dto));
    }

    public void addAll(List<D> dtoList) {
        // requesterBoolean이 부모에 정의되어 있다고 가정하거나, executeRequest를 활용하세요.
        requesterBoolean(getServiceName("addAll"), createRequest(dtoList));
    }

    public D edit(D dto) {
        return requesterDTO(getServiceName("edit"), createRequest(dto));
    }

    public D remove(D dto) {
        return requesterDTO(getServiceName("remove"), createRequest(dto));
    }

    public List<D> list(SearchParam sp) {
        return requesterList(getServiceName("list"), createRequest(sp.toRestSearchInput()));
    }

    public PageResult<D> listWithPage(SearchParam sp) {
        return requesterListWithPage(getServiceName("listWithPage"), createRequest(sp.toRestSearchInput()));
    }

    public GeneralDTO callByType(DataParam param) {
        return requesterCallbyType(getServiceName("callByType"), param);
    }
}
