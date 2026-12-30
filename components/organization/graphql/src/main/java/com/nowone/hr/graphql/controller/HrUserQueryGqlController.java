/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 19:17:10
 */

package com.nowone.hr.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.controller.GqlBatchLoadHelper;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.graphql.service.HrGroupUserGqlService;
import com.nowone.hr.graphql.service.HrUserGqlService;
import graphql.GraphQLContext;
import graphql.schema.DataFetchingEnvironment;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import org.dataloader.DataLoader;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.graphql.execution.BatchLoaderRegistry;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Controller("hrUserQueryGqlController")
@SchemaMapping(typeName = "HrUserQuery")
public class HrUserQueryGqlController extends AbstractBaseQueryGqlController<HrUser.DTO, String> {

    private final String userMetaStatus = "userMetaStatus";
    private final String userDeptStatus = "userDeptStatus";

    protected final GqlService<HrUserMeta.DTO, String> hrUserMetaGqlService;
    protected final HrGroupUserGqlService hrGroupUserGqlService;

    public HrUserQueryGqlController(
            HrUserGqlService hrUserGqlService,
            GqlService<HrUserMeta.DTO, String> hrUserMetaGqlService,
            HrGroupUserGqlService hrGroupUserGqlService,
            LoggedInfoService loggedInfoInterService,
            BatchLoaderRegistry batchLoaderRegistry) {
        super(hrUserGqlService, loggedInfoInterService);
        this.hrUserMetaGqlService = hrUserMetaGqlService;
        this.hrGroupUserGqlService = hrGroupUserGqlService;

        batchLoaderRegistry
                .<UserListKey, List<HrUserMeta.DTO>>forName("userMeta")
                .registerMappedBatchLoader((keys, env) -> loadByStatus(keys, userMetaStatus, this::loadUserMetaList));

        batchLoaderRegistry
                .<UserListKey, List<HrGroupUser.DTO>>forName("userDept")
                .registerMappedBatchLoader((keys, env) -> loadByStatus(keys, userDeptStatus, this::loadUserDeptList));
    }

    @QueryMapping(name = "hrUser")
    public HrUserQueryGate gateQuery() {
        return HrUserQueryGate.INSTANCE;
    }

    public static final class HrUserQueryGate {
        private static final HrUserQueryGate INSTANCE = new HrUserQueryGate();

        private HrUserQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(field = "getWithOrigin")
    public HrUser.DTO getWithOrigin(
            @Argument(name = "oid") String oid, @Argument(name = "isOrigin") Boolean isOrigin, GraphQLContext context) {
        boolean isOriginValue = (isOrigin != null) ? isOrigin : false;

        return ((HrUserGqlService) service).get(oid, isOriginValue);
    }

    @SchemaMapping(field = "getByUserId")
    public HrUser.DTO getByUserId(
            @Argument(name = "userId") String userId,
            @Argument(name = "isOrigin") Boolean isOrigin,
            GraphQLContext context) {

        boolean isOriginValue = (isOrigin != null) ? isOrigin : false;

        return ((HrUserGqlService) service).getByUserId(userId, isOriginValue);
    }

    @SchemaMapping(typeName = "HrUser", field = "metaList")
    public CompletableFuture<List<HrUserMeta.DTO>> userMetaList(
            HrUser.DTO dto, @Argument(name = "itemStatus") String itemStatus, DataFetchingEnvironment dfe) {
        DataLoader<UserListKey, List<HrUserMeta.DTO>> loader = dfe.getDataLoader("userMeta");
        return loader.load(new UserListKey(dto, itemStatus));
    }

    @SchemaMapping(typeName = "HrUser", field = "deptList")
    public CompletableFuture<List<HrGroupUser.DTO>> userDeptList(
            HrUser.DTO dto, @Argument(name = "itemStatus") String itemStatus, DataFetchingEnvironment dfe) {
        DataLoader<UserListKey, List<HrGroupUser.DTO>> loader = dfe.getDataLoader("userDept");
        return loader.load(new UserListKey(dto, itemStatus));
    }

    /** 부모가 같아도 상태가 다른 별칭은 각각 독립된 결과를 캐시한다. */
    private record UserListKey(HrUser.DTO parent, String itemStatus) {}

    private <T> Mono<Map<UserListKey, List<T>>> loadByStatus(
            Set<UserListKey> keys,
            String statusKey,
            BiFunction<Set<HrUser.DTO>, GraphQLContext, Mono<Map<HrUser.DTO, List<T>>>> load) {
        // null은 상태를 지정하지 않은 부모들의 별도 배치다.
        Map<String, Set<HrUser.DTO>> byStatus = new HashMap<>();
        for (UserListKey key : keys) {
            byStatus.computeIfAbsent(key.itemStatus(), ignored -> new HashSet<>())
                    .add(key.parent());
        }

        // 요청 컨텍스트에 필터를 쓰지 않는다. 기존 helper가 구독 전에 요청 스코프를 캡처하도록 여기서 호출한다.
        List<Mono<Map<UserListKey, List<T>>>> batches = new ArrayList<>();
        byStatus.forEach((status, parents) -> {
            GraphQLContext.Builder context = GraphQLContext.newContext();
            if (status != null) {
                context.of(statusKey, status);
            }
            batches.add(load.apply(parents, context.build()).map(result -> {
                Map<UserListKey, List<T>> mapped = new HashMap<>();
                result.forEach((parent, children) -> mapped.put(new UserListKey(parent, status), children));
                return mapped;
            }));
        });
        return Flux.merge(batches).<Map<UserListKey, List<T>>>collect(HashMap::new, Map::putAll);
    }

    protected Mono<Map<HrUser.DTO, List<HrUserMeta.DTO>>> loadUserMetaList(
            Set<HrUser.DTO> users, GraphQLContext context) {
        return GqlBatchLoadHelper.loadChildList(
                users,
                context,
                userMetaStatus,
                "userOid",
                hrUserMetaGqlService,
                HrUser.DTO::getOid,
                HrUserMeta.DTO::getUserOid);
    }

    protected Mono<Map<HrUser.DTO, List<HrGroupUser.DTO>>> loadUserDeptList(
            Set<HrUser.DTO> users, GraphQLContext context) {
        return GqlBatchLoadHelper.loadChildList(
                users,
                context,
                userDeptStatus,
                "userOid",
                hrGroupUserGqlService,
                HrUser.DTO::getOid,
                HrGroupUser.DTO::getUserOid);
    }
}
