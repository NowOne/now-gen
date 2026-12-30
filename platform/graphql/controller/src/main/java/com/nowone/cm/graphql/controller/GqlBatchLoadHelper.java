package com.nowone.cm.graphql.controller;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.service.GqlService;
import graphql.GraphQLContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * GraphQL batch loading 중복 로직을 공통화한 유틸리티 클래스입니다.
 *
 * <p>호출 시 부모 목록과 {@link GraphQLContext}의 상태 필터, 요청 컨텍스트를 캡처하며
 * GraphQL 컨텍스트는 변경하지 않습니다.</p>
 *
 * <p>부모 5,000개, 자식 50,000개, 동시 조회 2개 한도는 이 helper의 한 호출·구독에만
 * 적용되며 GraphQL 요청 전체에 적용되지 않습니다.</p>
 */
public final class GqlBatchLoadHelper {

    /** 부모 OID 청크 크기 (M-8). */
    private static final int CHUNK_SIZE = 500;

    private static final int MAX_PARENTS = 5_000;
    private static final int MAX_CHILDREN = 50_000;
    private static final int CHILD_QUERY_LIMIT = MAX_CHILDREN + 1;
    private static final int CHUNK_CONCURRENCY = 2;
    private static final int CHUNK_PREFETCH = 1;

    private GqlBatchLoadHelper() {}

    /**
     * 자식 목록을 부모 키 기준으로 로드합니다.
     *
     * @param parents 부모 집합
     * @param context GraphQL 컨텍스트
     * @param statusContextKey itemStatus 값이 저장된 컨텍스트 키
     * @param fkColumnName 자식 검색에 사용할 외래키 컬럼명
     * @param childService 자식 조회 서비스
     * @param parentOidGetter 부모 OID 추출 함수
     * @param childFkGetter 자식 외래키 추출 함수
     * @param <P> 부모 타입
     * @param <C> 자식 타입
     * @return 부모-자식 목록 맵을 포함한 Mono. 부모가 없으면 비어 있고, 한도를 초과하면 부분 결과 없이 실패합니다.
     */
    public static <P, C> Mono<Map<P, List<C>>> loadChildList(
            Set<P> parents,
            GraphQLContext context,
            String statusContextKey,
            String fkColumnName,
            GqlService<C, ?> childService,
            Function<P, String> parentOidGetter,
            Function<C, String> childFkGetter) {

        if (parents == null || parents.isEmpty()) {
            return Mono.empty();
        }
        if (parents.size() > MAX_PARENTS) {
            return Mono.error(new CmException(
                    CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"parent", Integer.toString(MAX_PARENTS)}));
        }

        List<P> dtoList = List.copyOf(parents);
        String itemStatus = context != null ? context.get(statusContextKey) : null;
        // 구독이 요청 스코프 밖에서 시작될 수 있으므로 호출 시점의 컨텍스트를 캡처한다.
        CmRequestContext requestContext = CmScopedHelper.ctx();

        // M-8: 청크 분할.
        List<List<P>> chunks = chunked(dtoList, CHUNK_SIZE);

        return Mono.defer(() -> {
            // 동일한 Mono를 다시 구독해도 호출 시 캡처한 값은 유지하고 자식 합계는 새로 계산한다.
            AtomicInteger childCount = new AtomicInteger();
            return Flux.fromIterable(chunks)
                    .flatMap(
                            chunk -> loadChunk(
                                    chunk,
                                    fkColumnName,
                                    childService,
                                    parentOidGetter,
                                    childFkGetter,
                                    itemStatus,
                                    requestContext,
                                    childCount),
                            CHUNK_CONCURRENCY,
                            CHUNK_PREFETCH)
                    .<Map<P, List<C>>>collect(() -> HashMap.newHashMap(dtoList.size()), Map::putAll);
        });
    }

    private static <P, C> Mono<Map<P, List<C>>> loadChunk(
            List<P> chunk,
            String fkColumnName,
            GqlService<C, ?> childService,
            Function<P, String> parentOidGetter,
            Function<C, String> childFkGetter,
            String itemStatus,
            CmRequestContext requestContext,
            AtomicInteger childCount) {

        // JPA는 두 플래그가 함께 설정되어야 페이지 한도를 적용한다. 한도보다 한 건 더 요청해 초과를 감지한다.
        SearchParam.Builder spBuilder =
                new SearchParam.Builder().isAll(false).needPage(true).offset(0).limit(CHILD_QUERY_LIMIT);

        // 조회 조건과 결과 연결은 구독 시점에 추출한 동일한 키를 사용한다.
        List<String> parentOids = chunk.stream().map(parentOidGetter).toList();
        if (chunk.size() == 1) {
            spBuilder.addColumn(fkColumnName, parentOids.getFirst(), OpType.EQUAL);
        } else {
            spBuilder.addColumn(fkColumnName, parentOids, OpType.IN);
        }

        if (itemStatus != null) {
            spBuilder.addColumn("itemStatus", itemStatus, OpType.EQUAL);
        }

        return Mono.fromCallable(() -> {
                    SearchParam searchParam = spBuilder.build();
                    // 워커의 자식 조회에만 원래 컨텍스트를 재바인딩하고, 없으면 그대로 조회한다.
                    List<C> childList = requestContext == null
                            ? childService.list(searchParam)
                            : ScopedValue.where(CmScopedHelper.CTX, requestContext)
                                    .call(() -> childService.list(searchParam));
                    // 병렬 청크의 반환 건수를 그룹화 전에 합산한다. 이미 실행 중인 블로킹 조회는 완료될 수 있다.
                    if (childCount.addAndGet(childList.size()) > MAX_CHILDREN) {
                        throw new CmException(
                                CmErrorCode.DATA_VALIDATE_ERROR,
                                new String[] {"child", Integer.toString(MAX_CHILDREN)});
                    }
                    Map<String, List<C>> grouped = childList.stream().collect(Collectors.groupingBy(childFkGetter));
                    Map<P, List<C>> result = HashMap.newHashMap(chunk.size());
                    for (int i = 0; i < chunk.size(); i++) {
                        result.put(chunk.get(i), grouped.computeIfAbsent(parentOids.get(i), key -> new ArrayList<>()));
                    }
                    return result;
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * M-8: 주어진 리스트를 주어진 크기의 청크들로 분할.
     */
    private static <T> List<List<T>> chunked(List<T> list, int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("chunk size must be positive: " + size);
        }
        List<List<T>> result = new ArrayList<>((list.size() + size - 1) / size);
        for (int i = 0; i < list.size(); i += size) {
            result.add(list.subList(i, Math.min(i + size, list.size())));
        }
        return result;
    }
}
