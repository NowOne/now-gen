package com.nowone.cm.restclient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.search.DataParam;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchInput;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.dto.GeneralDTO;
import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.persistence.CmRepository;
import com.nowone.cm.restclient.controller.AbstractRepositoryRestController;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** DB나 실제 HTTP 서버 없이 REST 저장소의 송신·수신 계약을 검증한다. */
class AbstractRestClientContractTest {

    /** REST로 직접 전송한 하위 필드도 첫 행·목록·페이지·집계 모두 현재 권한으로 다시 검사한다. */
    @Test
    void rejectsForbiddenNestedFieldsOnAllSearchPaths() {
        testRepositoryRestController.allowNameOnly();
        CmmDTO.Request<SearchInput.Param> request = jsonMapper.readValue("""
                {"data":{"group":{"or":true,"columnList":[{"column":"secret","keyword":"blocked"}]}}}
                """, SEARCH_REQUEST);
        for (CmmDTO.Response<?> response : List.of(
                testRepositoryRestController.getFirst(request),
                testRepositoryRestController.list(request),
                testRepositoryRestController.listWithPage(request),
                testRepositoryRestController.count(request))) {
            assertFalse(response.isSuccess());
            assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), response.getErrorId());
        }
        verifyNoInteractions(cmRepository);
    }

    private static final String BASE_URL = "http://contract.test";
    private static final TypeReference<CmmDTO.Request<DataParam>> CALL_BY_TYPE_REQUEST = new TypeReference<>() {};
    private static final TypeReference<CmmDTO.Request<String>> ID_REQUEST = new TypeReference<>() {};
    private static final TypeReference<CmmDTO.Request<SearchInput.Param>> SEARCH_REQUEST = new TypeReference<>() {};

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final CmRepository<String, String> cmRepository = mock();
    private final TestRepositoryRestController testRepositoryRestController =
            new TestRepositoryRestController(cmRepository);
    private final RestClient.Builder restClientBuilder = RestClient.builder()
            .baseUrl(BASE_URL)
            .configureMessageConverters(
                    converters -> converters.withJsonConverter(new JacksonJsonHttpMessageConverter(jsonMapper)));
    private final MockRestServiceServer mockRestServiceServer =
            MockRestServiceServer.bindTo(restClientBuilder).build();
    private final TestRestClient testRestClient = new TestRestClient(restClientBuilder.build());

    @Test
    void sendsWrappedDataParamAndReturnsRepositoryResult() {
        Map<String, Object> requestValues = Map.of("name", "sample", "limit", 3, "tags", List.of("alpha", "beta"));
        when(cmRepository.callByType(any(DataParam.class))).thenReturn(new GeneralDTO(Map.of("status", "accepted")));

        mockRestServiceServer
                .expect(request -> {
                    assertEquals(URI.create(BASE_URL + "/test-repository/callByType"), request.getURI());
                    assertEquals(HttpMethod.POST, request.getMethod());
                    assertEquals(
                            MediaType.APPLICATION_JSON, request.getHeaders().getContentType());
                })
                .andRespond(request -> {
                    // 실제 송신 JSON을 먼저 검사하여 전송 값 누락과 바인딩 실패를 구분한다.
                    byte[] body = ((MockClientHttpRequest) request).getBodyAsBytes();
                    JsonNode requestBody = jsonMapper.readTree(body);
                    assertTrue(requestBody.has("data"), "callByType 본문에 요청 봉투의 data가 있어야 한다.");
                    JsonNode data = requestBody.path("data");
                    assertEquals("sample-operation", data.path("type").asText());
                    assertEquals(jsonMapper.readTree("""
                                    {"name":"sample","limit":3,"tags":["alpha","beta"]}
                                    """), data.path("dataMap"));

                    // 컨트롤러에 전달하기 전에 같은 매퍼가 생성한 DataParam의 실제 값을 확인한다.
                    CmmDTO.Request<DataParam> decoded = jsonMapper.readValue(body, CALL_BY_TYPE_REQUEST);
                    DataParam decodedData = decoded.getData();
                    assertEquals("sample-operation", decodedData.getType());
                    assertEquals(requestValues, decodedData.getDataMap());
                    CmmDTO.Response<GeneralDTO> response = testRepositoryRestController.callByType(decoded);
                    return jsonResponse(response);
                });

        GeneralDTO result = testRestClient.callByType(new DataParam("sample-operation", requestValues));

        mockRestServiceServer.verify();
        // JSON 구조뿐 아니라 저장소가 받은 타입과 문자열·정수·목록 값이 온전한지 확인한다.
        ArgumentCaptor<DataParam> argumentCaptor = ArgumentCaptor.forClass(DataParam.class);
        verify(cmRepository).callByType(argumentCaptor.capture());
        DataParam received = argumentCaptor.getValue();
        assertEquals("sample-operation", received.getType());
        assertEquals(requestValues, received.getDataMap());
        assertEquals("accepted", result.getString("status"));
    }

    @Test
    void rejectsMissingRequestBeforeCallingRepository() {
        // 요청 객체 자체가 없더라도 일반 REST 오류가 아닌 기존 파라미터 오류를 반환한다.
        CmmDTO.Response<GeneralDTO> response = testRepositoryRestController.callByType(null);

        verifyNoInteractions(cmRepository);
        assertMissingParameter(response);
    }

    @Test
    void rejectsMissingDataBeforeCallingRepository() {
        // 빈 봉투는 정상적으로 역직렬화되지만, null 데이터를 저장소에 넘겨서는 안 된다.
        CmmDTO.Request<DataParam> request = jsonMapper.readValue("{}", CALL_BY_TYPE_REQUEST);
        CmmDTO.Response<GeneralDTO> response = testRepositoryRestController.callByType(request);

        verifyNoInteractions(cmRepository);
        assertMissingParameter(response);
    }

    @ParameterizedTest
    @ValueSource(strings = {"getFirst", "list", "listWithPage", "count"})
    void sendsSearchInputAndPreservesRepositoryCriteria(String action) {
        SearchParam searchParam = SearchParam.builder()
                .putParam("scope", "active")
                .putParam("mode", "summary")
                .addColumn("name", "sample", OpType.LIKE_FIRST)
                .addColumn("score", 8, OpType.GE)
                .addColumn("state", List.of("new", "open"), OpType.IN)
                .addSort("score", SortOrderType.DESC)
                .addSort("name", SortOrderType.ASC)
                .needPage(true)
                .isOr(true)
                .isAll(true)
                .offset(6)
                .limit(4)
                .page(1)
                .size(9)
                .build();
        when(cmRepository.getFirst(any(SearchParam.class))).thenReturn("row");
        when(cmRepository.list(any(SearchParam.class))).thenReturn(List.of("row"));
        when(cmRepository.listWithPage(any(SearchParam.class))).thenReturn(new PageResult<>(List.of("row"), 1, 9, 20));
        when(cmRepository.count(any(SearchParam.class))).thenReturn(20L);

        expectPost(action).andRespond(request -> {
            // 실제 전송 본문에서 이름 옵션이 기존 key/value 목록으로 전달되어야 한다.
            byte[] body = ((MockClientHttpRequest) request).getBodyAsBytes();
            JsonNode data = jsonMapper.readTree(body).path("data");
            assertTrue(data.path("params").isArray(), "검색 요청의 data.params는 key/value 목록이어야 한다.");
            CmmDTO.Request<SearchInput.Param> decoded = jsonMapper.readValue(body, SEARCH_REQUEST);
            CmmDTO.Response<?> response = switch (action) {
                case "getFirst" -> testRepositoryRestController.getFirst(decoded);
                case "list" -> testRepositoryRestController.list(decoded);
                case "listWithPage" -> testRepositoryRestController.listWithPage(decoded);
                case "count" -> testRepositoryRestController.count(decoded);
                default -> throw new AssertionError(action);
            };
            return jsonResponse(response);
        });

        ArgumentCaptor<SearchParam> argumentCaptor = ArgumentCaptor.forClass(SearchParam.class);
        switch (action) {
            case "getFirst" -> {
                assertEquals("row", testRestClient.getFirst(searchParam));
                verify(cmRepository).getFirst(argumentCaptor.capture());
            }
            case "list" -> {
                assertEquals(List.of("row"), testRestClient.list(searchParam));
                verify(cmRepository).list(argumentCaptor.capture());
            }
            case "listWithPage" -> {
                // 실제 JSON 왕복이 항목뿐 아니라 페이지 번호, 크기, 전체 건수도 유지해야 한다.
                PageResult<String> pageResult = testRestClient.listWithPage(searchParam);
                assertEquals(List.of("row"), pageResult.getList());
                assertEquals(1, pageResult.getPage());
                assertEquals(9, pageResult.getSize());
                assertEquals(20L, pageResult.getTotalCount());
                verify(cmRepository).listWithPage(argumentCaptor.capture());
            }
            case "count" -> {
                assertEquals(20L, testRestClient.count(searchParam));
                verify(cmRepository).count(argumentCaptor.capture());
            }
            default -> throw new AssertionError(action);
        }
        mockRestServiceServer.verify();

        // 모든 경로에서 저장소가 받은 조건의 값·순서와 검색 옵션이 송신 의도와 같아야 한다.
        SearchParam received = argumentCaptor.getValue();
        assertEquals("active", received.getParam("scope"));
        assertEquals("summary", received.getParam("mode"));
        assertEquals(
                List.of(
                        new SearchColumn("name", "sample", OpType.LIKE_FIRST),
                        new SearchColumn("score", 8, OpType.GE),
                        new SearchColumn("state", List.of("new", "open"), OpType.IN)),
                received.getColumnList());
        assertEquals(
                List.of("score", "name"),
                received.getSortList().stream().map(sort -> sort.getColumn()).toList());
        assertEquals(
                List.of(SortOrderType.DESC, SortOrderType.ASC),
                received.getSortList().stream().map(sort -> sort.getOrder()).toList());
        assertTrue(received.isNeedPage());
        assertTrue(received.isOr());
        assertTrue(received.isAll());
        assertFalse(received.isOrigin());
        assertEquals(6, received.getOffset());
        assertEquals(4, received.getLimit());
        assertEquals(1, received.getPage());
        assertEquals(9, received.getSize());
    }

    /**
     * 일반 목록과 페이징 목록이 같은 DTO 변환을 적용하는지 확인한다.
     * 정렬되지 않은 중복 항목과 원문과 다른 변환값을 사용해 순서, 중복, 페이지 정보가 유지되는지 검증한다.
     */
    @Test
    void convertsPlainAndPagedListsInResponseOrder() {
        TestRestClient client = spy(testRestClient);
        when(client.inputToDTO("b")).thenReturn("dto-b");
        when(client.inputToDTO("a")).thenReturn("dto-a");
        List<String> rows = List.of("b", "a", "b");
        PageResult<String> page = new PageResult<>(rows, 2, 5, 13);
        expectPost("list").andRespond(request -> jsonResponse(new CmmDTO.Response<>(rows)));
        expectPost("listWithPage").andRespond(request -> jsonResponse(new CmmDTO.Response<>(page)));

        SearchParam search = SearchParam.builder().build();
        List<String> result = client.list(search);
        PageResult<String> paged = client.listWithPage(search);

        List<String> expected = List.of("dto-b", "dto-a", "dto-b");
        assertEquals(expected, result);
        assertEquals(expected, paged.getList());
        assertEquals(2, paged.getPage());
        assertEquals(5, paged.getSize());
        assertEquals(13L, paged.getTotalCount());
        mockRestServiceServer.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"get", "getFirst"})
    void returnsNullForMissingResultWithoutConvertingIt(String action) {
        expectPost(action).andRespond(request -> {
            // 실제 저장소의 미존재 결과를 컨트롤러가 성공 봉투의 data=null로 반환한다.
            byte[] body = ((MockClientHttpRequest) request).getBodyAsBytes();
            CmmDTO.Response<String> response = "get".equals(action)
                    ? testRepositoryRestController.get(jsonMapper.readValue(body, ID_REQUEST))
                    : testRepositoryRestController.getFirst(jsonMapper.readValue(body, SEARCH_REQUEST));
            assertTrue(response.isSuccess());
            assertNull(response.getData());
            return jsonResponse(response);
        });

        String result;
        if ("get".equals(action)) {
            result = testRestClient.get("missing");
            verify(cmRepository).get("missing");
        } else {
            result = testRestClient.getFirst(SearchParam.builder().build());
            verify(cmRepository).getFirst(any(SearchParam.class));
        }
        assertNull(result);
        mockRestServiceServer.verify();
    }

    @Test
    void preservesDtoConversionForNullWriteResult() {
        // 조회와 달리 쓰기의 성공 응답은 data가 null이어도 기존 DTO 변환기에 위임한다.
        expectPost("add").andRespond(request -> jsonResponse(new CmmDTO.Response<String>((String) null)));

        NullPointerException failure = assertThrowsExactly(NullPointerException.class, () -> testRestClient.add("row"));

        assertEquals("DTO 변환기에 null이 전달됐다.", failure.getMessage());
        mockRestServiceServer.verify();
    }

    /** 전체 건수에는 조회 조건을 넣지 않으므로 본문을 보내지 않고 long 범위의 결과를 유지한다. */
    @Test
    void countsWithoutSendingRequestBody() {
        expectPost("countAll").andRespond(request -> {
            assertEquals(0, ((MockClientHttpRequest) request).getBodyAsBytes().length);
            return jsonResponse(new CmmDTO.Response<>(3_000_000_000L));
        });

        assertEquals(3_000_000_000L, testRestClient.countAll());
        mockRestServiceServer.verify();
    }

    /** 같은 숫자 모양의 값을 각각 정수와 문자열로 응답해 키별 결과의 선언 타입과 앞자리 0 보존을 확인한다. */
    @Test
    void preservesKeyValueResponseTypes() {
        expectPost("numbers")
                .andRespond(request -> jsonResponse(new CmmDTO.Response<>(List.of(new KeyValueDTO<>("a", 7L)))));
        expectPost("codes")
                .andRespond(request -> jsonResponse(new CmmDTO.Response<>(List.of(new KeyValueDTO<>("a", "007")))));

        List<KeyValueDTO<Long>> numbers =
                testRestClient.requesterKeyValueLong("/test-repository/numbers", List.of("a"));
        List<KeyValueDTO<String>> codes =
                testRestClient.requesterKeyValueString("/test-repository/codes", List.of("a"));

        assertEquals(7L, numbers.getFirst().getValue());
        assertEquals("007", codes.getFirst().getValue());
        mockRestServiceServer.verify();
    }

    /** 키별 조회에서 빈 HTTP 200은 누락된 응답 봉투이므로 일반 조회와 동일한 오류를 낸다. */
    @ParameterizedTest
    @ValueSource(strings = {"numbers", "codes"})
    void rejectsMissingKeyValueEnvelope(String action) {
        expectPost(action).andRespond(request -> new MockClientHttpResponse(new byte[0], HttpStatus.OK));
        String url = testRestClient.getServiceName(action);

        RuntimeException failure = assertThrowsExactly(RuntimeException.class, () -> {
            if (action.equals("numbers")) {
                testRestClient.requesterKeyValueLong(url, List.of("a"));
            } else {
                testRestClient.requesterKeyValueString(url, List.of("a"));
            }
        });

        assertEquals("API Response is null", failure.getMessage());
        mockRestServiceServer.verify();
    }

    @Test
    void rejectsEmptyHttpBodyInsteadOfReturningMissingResult() {
        expectPost("get").andRespond(request -> new MockClientHttpResponse(new byte[0], HttpStatus.OK));

        // 응답 봉투가 없으면 성공 봉투의 data=null과 달리 오류다.
        RuntimeException failure = assertThrowsExactly(RuntimeException.class, () -> testRestClient.get("missing"));

        assertEquals("API Response is null", failure.getMessage());
        mockRestServiceServer.verify();
    }

    @Test
    void preservesErrorIdFromFailureEnvelopeWithHttpOk() {
        String errorId = CmErrorCode.DATA_NOT_FOUND.getErrorId();
        expectPost("get").andRespond(request -> jsonResponse(new CmmDTO.Response<String>(errorId, "missing row")));

        // HTTP 200이어도 success=false이면 조회 미존재가 아니라 기존 도메인 오류다.
        CmException failure = assertThrowsExactly(CmException.class, () -> testRestClient.get("missing"));

        assertEquals(errorId, failure.getErrorId());
        mockRestServiceServer.verify();
    }

    @Test
    void propagatesHttpNotFoundAsSpringStatusException() {
        expectPost("get").andRespond(request -> new MockClientHttpResponse(new byte[0], HttpStatus.NOT_FOUND));

        // HTTP 404는 빈 HTTP 200 본문이나 성공 봉투의 data=null로 바뀌어서는 안 된다.
        HttpClientErrorException.NotFound failure =
                assertThrowsExactly(HttpClientErrorException.NotFound.class, () -> testRestClient.get("missing"));

        assertEquals(HttpStatus.NOT_FOUND, failure.getStatusCode());
        mockRestServiceServer.verify();
    }

    private ResponseActions expectPost(String action) {
        return mockRestServiceServer.expect(request -> {
            assertEquals(URI.create(BASE_URL + "/test-repository/" + action), request.getURI());
            assertEquals(HttpMethod.POST, request.getMethod());
        });
    }

    private MockClientHttpResponse jsonResponse(CmmDTO.Response<?> response) {
        MockClientHttpResponse httpResponse =
                new MockClientHttpResponse(jsonMapper.writeValueAsBytes(response), HttpStatus.OK);
        httpResponse.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return httpResponse;
    }

    private static void assertMissingParameter(CmmDTO.Response<GeneralDTO> response) {
        assertFalse(response.isSuccess());
        assertEquals(CmErrorCode.PARAM_NOT_FOUND.getErrorId(), response.getErrorId());
        assertNull(response.getData());
    }

    /** 공개 REST 메서드를 노출하고, 나머지 추상 메서드는 테스트용 문자열 DTO를 사용한다. */
    private static final class TestRestClient extends AbstractCmRestClient<String, String, String> {

        private final RestClient restClient;

        private TestRestClient(RestClient restClient) {
            this.restClient = restClient;
        }

        @Override
        protected String getServiceName(String value) {
            return "/test-repository/" + value;
        }

        @Override
        protected RestClient getRestClient() {
            return restClient;
        }

        @Override
        protected String inputToDTO(String input) {
            return Objects.requireNonNull(input, "DTO 변환기에 null이 전달됐다.");
        }

        @Override
        protected String idToDTO(String id) {
            return id;
        }

        @Override
        protected ParameterizedTypeReference<CmmDTO.Response<String>> getResponseInputPTR() {
            return new ParameterizedTypeReference<>() {};
        }

        @Override
        protected ParameterizedTypeReference<CmmDTO.Response<List<String>>> getResponseInputListPTR() {
            return new ParameterizedTypeReference<>() {};
        }

        @Override
        protected ParameterizedTypeReference<CmmDTO.Response<PageResult<String>>> getResponseInputPageResultPTR() {
            return new ParameterizedTypeReference<>() {};
        }
    }

    /** 공통 컨트롤러의 공개 진입점을 그대로 사용하고 영속성만 Mockito 대역으로 교체한다. */
    private static final class TestRepositoryRestController
            extends AbstractRepositoryRestController<String, String, String> {

        private final CmRepository<String, String> cmRepository;

        private void allowNameOnly() {
            setSearchPolicies(List.of(controller -> Set.of("name")));
        }

        private TestRepositoryRestController(CmRepository<String, String> cmRepository) {
            this.cmRepository = cmRepository;
        }

        @Override
        protected String inputToDTO(String input) {
            return input;
        }

        @Override
        protected String inputToID(String input) {
            return input;
        }

        @Override
        protected CmRepository<String, String> getCmRepository() {
            return cmRepository;
        }
    }
}
