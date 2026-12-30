/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:03:40
 */

package com.nowone.hr.graphql.controller;

import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.controller.GqlBatchLoadHelper;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.graphql.service.HrGroupGqlService;
import graphql.GraphQLContext;
import graphql.schema.DataFetchingEnvironment;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.dataloader.DataLoader;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.graphql.execution.BatchLoaderRegistry;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Controller("hrGroupQueryGqlController")
@SchemaMapping(typeName = "HrGroupQuery")
public class HrGroupQueryGqlController extends AbstractBaseQueryGqlController<HrGroup.DTO, String> {

    private final String groupMetaStatus = "groupMetaStatus";

    protected final GqlService<HrGroupMeta.DTO, String> hrGroupMetaGqlService;
    protected final HrGroupGqlService hrGroupGqlService;

    public HrGroupQueryGqlController(
            HrGroupGqlService hrGroupGqlService,
            GqlService<HrGroupMeta.DTO, String> hrGroupMetaGqlService,
            LoggedInfoService loggedInfoInterService,
            BatchLoaderRegistry batchLoaderRegistry) {
        super(hrGroupGqlService, loggedInfoInterService);
        this.hrGroupGqlService = hrGroupGqlService;
        this.hrGroupMetaGqlService = hrGroupMetaGqlService;

        batchLoaderRegistry
                .<GroupMetaKey, List<HrGroupMeta.DTO>>forName("groupMeta")
                .registerMappedBatchLoader((keys, env) -> loadGroupMetaByStatus(keys));
    }

    @QueryMapping(name = "hrGroup")
    public HrGroupQueryGate gateQuery() {
        return HrGroupQueryGate.INSTANCE;
    }

    public static final class HrGroupQueryGate {
        private static final HrGroupQueryGate INSTANCE = new HrGroupQueryGate();

        private HrGroupQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(typeName = "HrGroup", field = "metaList")
    public CompletableFuture<List<HrGroupMeta.DTO>> groupMetaList(
            HrGroup.DTO dto, @Argument(name = "itemStatus") String itemStatus, DataFetchingEnvironment dfe) {
        DataLoader<GroupMetaKey, List<HrGroupMeta.DTO>> loader = dfe.getDataLoader("groupMeta");
        return loader.load(new GroupMetaKey(dto, itemStatus));
    }

    public Mono<Map<HrGroup.DTO, List<HrGroupMeta.DTO>>> loadGroupMetaList(
            Set<HrGroup.DTO> groups, GraphQLContext context) {
        return GqlBatchLoadHelper.loadChildList(
                groups,
                context,
                groupMetaStatus,
                "groupOid",
                hrGroupMetaGqlService,
                HrGroup.DTO::getOid,
                HrGroupMeta.DTO::getGroupOid);
    }

    @SchemaMapping(field = "groupUserCount")
    public List<KeyValueDTO<Long>> groupUserCount(@Argument(name = "groupType") String groupType) {
        return hrGroupGqlService.groupUserCount(groupType);
    }

    private Mono<Map<GroupMetaKey, List<HrGroupMeta.DTO>>> loadGroupMetaByStatus(Set<GroupMetaKey> keys) {
        // null은 상태 조건이 없는 별도 그룹이며, 요청의 GraphQLContext에서 상태를 읽거나 쓰지 않는다.
        Map<String, Set<HrGroup.DTO>> parentsByStatus = new HashMap<>();
        for (GroupMetaKey key : keys) {
            parentsByStatus
                    .computeIfAbsent(key.itemStatus(), status -> new HashSet<>())
                    .add(key.parent());
        }

        // helper는 호출 시 ScopedValue를 캡처하므로 구독 전에 배치 진입 스레드에서 모든 Mono를 만든다.
        List<Mono<Map<GroupMetaKey, List<HrGroupMeta.DTO>>>> batches = new ArrayList<>();
        for (Map.Entry<String, Set<HrGroup.DTO>> entry : parentsByStatus.entrySet()) {
            String status = entry.getKey();
            GraphQLContext.Builder context = GraphQLContext.newContext();
            if (status != null) {
                context.of(groupMetaStatus, status);
            }
            batches.add(loadGroupMetaList(entry.getValue(), context.build()).map(result -> {
                Map<GroupMetaKey, List<HrGroupMeta.DTO>> keyedResult = new HashMap<>();
                result.forEach((parent, children) -> keyedResult.put(new GroupMetaKey(parent, status), children));
                return keyedResult;
            }));
        }

        return Flux.merge(batches).<Map<GroupMetaKey, List<HrGroupMeta.DTO>>>collect(HashMap::new, Map::putAll);
    }

    /** 부모가 같아도 상태가 다르면 별도의 DataLoader 캐시 항목으로 취급한다. */
    private record GroupMetaKey(HrGroup.DTO parent, String itemStatus) {}
}
