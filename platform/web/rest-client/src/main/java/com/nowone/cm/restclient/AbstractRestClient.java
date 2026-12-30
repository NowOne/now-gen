package com.nowone.cm.restclient;

import com.nowone.cm.data.search.DataParam;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.dto.GeneralDTO;
import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.List;
import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

public abstract class AbstractRestClient {

    private static final ParameterizedTypeReference<CmmDTO.Response<CallByTypeResponseData>> CALL_BY_TYPE_RESPONSE_PTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<String>> stringResponseInputPTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<Integer>> integerResponseInputPTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<Long>> longResponseInputPTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<Boolean>> booleanResponseInputPTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<byte[]>> byteArrayResponseInputPTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<List<KeyValueDTO<Long>>>> keyValueListLongResponsePTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<List<KeyValueDTO<String>>>> keyValueListStringResponsePTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<Map<String, String>>> stringMapResponsePTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<Map<String, Object>>> objectMapResponsePTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<List<String>>> responseStringListPTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<Map<String, List<String>>>> stringListMapResponsePTR =
            new ParameterizedTypeReference<>() {};

    protected ParameterizedTypeReference<CmmDTO.Response<GeneralDTO>> generalDTOResponsePTR =
            new ParameterizedTypeReference<>() {};

    protected abstract String getServiceName(String value);

    protected abstract RestClient getRestClient();

    /**
     * 에러 처리
     * @param t
     * @return
     */
    protected CmException processError(Throwable t) {
        if (t instanceof CmException) {
            return (CmException) t;
        }

        return CmException.builder()
                .errorCode(CmErrorCode.RSOCKET_ERROR)
                .cause(t)
                .build();
    }

    /**
     * 공통 요청 객체 생성을 위한 헬퍼 메서드
     */
    protected <T> CmmDTO.Request<T> createRequest(T data) {
        return CmmDTO.Request.<T>builder().data(data).build();
    }

    private RestClient.RequestBodySpec post(String url) {
        return getRestClient().post().uri(url).contentType(MediaType.APPLICATION_JSON);
    }

    private <T> T readResponse(RestClient.RequestBodySpec request, ParameterizedTypeReference<CmmDTO.Response<T>> ptr) {
        CmmDTO.Response<T> response = request.retrieve().body(ptr);
        if (response == null) {
            throw new RuntimeException("API Response is null");
        }
        if (!response.isSuccess()) {
            throw response.toException();
        }
        return response.getData();
    }

    protected <T> T executeRequest(String url, Object data, ParameterizedTypeReference<CmmDTO.Response<T>> ptr) {
        return readResponse(post(url).body(data), ptr);
    }

    protected <T> T requesterSingle(String url, ParameterizedTypeReference<CmmDTO.Response<T>> ptr) {
        return readResponse(post(url), ptr);
    }

    protected <T> T requesterSingle(String url, Object data, ParameterizedTypeReference<CmmDTO.Response<T>> ptr) {
        return executeRequest(url, data, ptr);
    }

    protected Map<String, String> requesterStringMap(String url, Object data) {
        return requesterSingle(url, data, stringMapResponsePTR);
    }

    protected Map<String, List<String>> requesterStringListMap(String url, Object data) {
        return requesterSingle(url, data, stringListMapResponsePTR);
    }

    protected Boolean requesterBoolean(String url, Object data) {
        return requesterSingle(url, data, booleanResponseInputPTR);
    }

    protected String requesterString(String url, Object data) {
        return requesterSingle(url, data, stringResponseInputPTR);
    }

    protected Integer requesterInteger(String url, Object data) {
        return requesterSingle(url, data, integerResponseInputPTR);
    }

    protected Long requesterLong(String url, Object data) {
        return requesterSingle(url, data, longResponseInputPTR);
    }

    protected byte[] requesterByteArray(String url, Object data) {
        return requesterSingle(url, data, byteArrayResponseInputPTR);
    }

    protected Boolean requesterBoolean(String url) {
        return requesterSingle(url, booleanResponseInputPTR);
    }

    protected String requesterString(String url) {
        return requesterSingle(url, stringResponseInputPTR);
    }

    protected Integer requesterInteger(String url) {
        return requesterSingle(url, integerResponseInputPTR);
    }

    protected Long requesterLong(String url) {
        return requesterSingle(url, longResponseInputPTR);
    }

    protected byte[] requesterByteArray(String url) {
        return requesterSingle(url, byteArrayResponseInputPTR);
    }

    protected List<String> requesterStringList(String url, Object data) {
        return requesterSingle(url, data, responseStringListPTR);
    }

    protected List<KeyValueDTO<Long>> requesterKeyValueLong(String url, Object data) {
        return executeRequest(url, data, keyValueListLongResponsePTR);
    }

    protected List<KeyValueDTO<String>> requesterKeyValueString(String url, Object data) {
        return executeRequest(url, data, keyValueListStringResponsePTR);
    }

    protected GeneralDTO requesterCallbyType(String url, DataParam param) {
        CallByTypeResponseData responseData = executeRequest(url, createRequest(param), CALL_BY_TYPE_RESPONSE_PTR);
        return responseData == null ? null : new GeneralDTO(responseData.dataMap());
    }

    // public ===============================================

    public long count(SearchParam sp) {
        return requesterLong(getServiceName("count"), createRequest(sp.toRestSearchInput()));
    }

    public long countAll() {
        return requesterLong(getServiceName("countAll"));
    }

    /** 기존 응답의 dataMap 구조를 역직렬화하기 위한 전송 타입. */
    private record CallByTypeResponseData(Map<String, Object> dataMap) {}
}
