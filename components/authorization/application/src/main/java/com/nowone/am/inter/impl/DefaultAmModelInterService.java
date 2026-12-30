package com.nowone.am.inter.impl;

import com.google.gson.reflect.TypeToken;
import com.nowone.am.cmm.constant.AmConst;
import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.inter.AmMenuPolicy;
import com.nowone.am.inter.AmModelInterService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmPermService;
import com.nowone.am.service.AmResourceService;
import com.nowone.am.service.AmRoleService;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.tree.CmPathNode;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.json.JsonUtil;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service("defaultAmModelInterService")
public class DefaultAmModelInterService implements AmModelInterService {

    private AmMenuPolicy amMenuPolicy = (client, menu) -> null;

    /** 추가 정책이 없는 조립에서는 권한이 연결된 메뉴만 사용한다. */
    @Autowired(required = false)
    public void setMenuPolicy(AmMenuPolicy amMenuPolicy) {
        this.amMenuPolicy = amMenuPolicy;
    }

    protected final AmRoleService amRoleService;

    protected final AmResourceService amResourceService;

    protected final AmPermService amPermService;

    protected final AmPermHashService amPermHashService;

    protected final CmSolidCache<String> amRoleSolidCache;
    protected final CmSolidCache<String> amPermSolidCache;
    protected final CmSolidCache<String> amMenuSolidCache;

    private final Type cmNodeListType = new TypeToken<List<CmPathNode>>() {}.getType();

    public DefaultAmModelInterService(
            AmRoleService amRoleService,
            AmResourceService amResourceService,
            AmPermService amPermService,
            AmPermHashService amPermHashService,
            @Qualifier("amRoleSolidCache") CmSolidCache<String> amRoleSolidCache,
            @Qualifier("amPermSolidCache") CmSolidCache<String> amPermSolidCache,
            @Qualifier("amMenuSolidCache") CmSolidCache<String> amMenuSolidCache) {

        this.amRoleService = amRoleService;
        this.amResourceService = amResourceService;
        this.amPermService = amPermService;
        this.amPermHashService = amPermHashService;

        this.amRoleSolidCache = amRoleSolidCache;
        this.amPermSolidCache = amPermSolidCache;
        this.amMenuSolidCache = amMenuSolidCache;
    }

    @Override
    public List<String> listRoles(String userOid) {
        return cachedOids(
                userOid, AmConst.CacheKey.ROLE_LIST_PREFIX, amRoleSolidCache, id -> amRoleService.listRoleByUser(id));
    }

    @Override
    public List<String> listPerms(String userOid) {
        return cachedOids(
                userOid, AmConst.CacheKey.PERM_LIST_PREFIX, amPermSolidCache, id -> amPermService.listPermByUser(id));
    }

    private static List<String> cachedOids(
            String userOid, String prefix, CmSolidCache<String> cache, Function<String, List<String>> load) {
        if (StringCheck.isEmpty(userOid)) {
            return null;
        }
        String key = prefix + userOid;
        Optional<String> cached = cache.get(key);
        if (cached.isPresent()) {
            return JsonUtil.toStringList(cached.get());
        }

        List<String> values = load.apply(userOid);
        // 권한이 없는 사용자의 빈 목록도 캐시하고 조회 결과가 null이면 다시 조회한다.
        if (values != null) {
            cache.put(key, JsonUtil.objectToString(values), prefix);
        }
        return values;
    }

    @Override
    public List<CmPathNode> listMenus(String userOid) {
        if (StringCheck.isEmpty(userOid)) {
            return null;
        }

        String cacheOid = AmConst.CacheKey.MENU_LIST_PREFIX + userOid;

        Optional<String> optCacheData = amMenuSolidCache.get(cacheOid);
        if (optCacheData.isPresent()) {
            return visible(userOid, null, JsonUtil.stringToType(optCacheData.get(), cmNodeListType));
        }

        List<CmPathNode> list = menuNodes(amResourceService.listMenuByPerms(listPerms(userOid)));
        if (list != null) {
            amMenuSolidCache.put(cacheOid, JsonUtil.objectToString(list), AmConst.CacheKey.MENU_LIST_PREFIX);
        }
        return visible(userOid, null, list);
    }

    @Override
    public List<CmPathNode> listMenus(String userOid, String clientOid) {
        if (StringCheck.isEmpty(clientOid, true)) return List.of();
        if (StringCheck.isEmpty(userOid, true)) {
            return visible(null, clientOid, menuNodes(amResourceService.listMenuByPerms(clientOid, List.of())));
        }
        // 사용자 키를 지우면 이전 세대의 모든 Client 결과를 즉시 참조할 수 없게 된다.
        // 늦게 끝난 조회도 자기 세대에만 저장해 권한 회수 후의 캐시를 덮지 않는다.
        String userKey = AmConst.CacheKey.CLIENT_MENU_PREFIX + userOid;
        String generation = amMenuSolidCache
                .get(userKey)
                .filter(value -> value.startsWith("v2:"))
                .orElseGet(() -> {
                    String issued = "v2:" + java.util.UUID.randomUUID();
                    amMenuSolidCache.put(userKey, issued, AmConst.CacheKey.MENU_LIST_PREFIX);
                    return issued;
                });
        String key = "AM_MENU_BY_CLIENT:" + generation + ":" + clientOid;
        Optional<String> cached = amMenuSolidCache.get(key);
        if (cached.isPresent()) {
            return visible(userOid, clientOid, JsonUtil.stringToType(cached.get(), cmNodeListType));
        }
        List<CmPathNode> menus = menuNodes(amResourceService.listMenuByPerms(clientOid, listPerms(userOid)));
        if (menus != null) {
            amMenuSolidCache.put(key, JsonUtil.objectToString(menus), AmConst.CacheKey.MENU_LIST_PREFIX);
        }
        return visible(userOid, clientOid, menus);
    }

    private List<CmPathNode> visible(String user, String client, List<CmPathNode> nodes) {
        if (nodes == null) return null;
        Map<String, CmPathNode> index = new HashMap<>();
        for (CmPathNode node : nodes) index.put(node.getId(), node);
        // 1회 조회 안에서만 공유한다. 캐시 적중 시에도 맞춤 조건과 상속을 다시 계산한다.
        Map<String, Boolean> result = new HashMap<>();
        return nodes.stream()
                .filter(node -> isVisible(user, client, node, index, result))
                .toList();
    }

    private boolean isVisible(
            String user, String client, CmPathNode node, Map<String, CmPathNode> index, Map<String, Boolean> result) {
        Set<String> visited = new HashSet<>();
        boolean allowed = false;
        while (node != null && node.getId() != null && visited.add(node.getId())) {
            String id = node.getId();
            if (result.containsKey(id)) {
                allowed = result.get(id);
                break;
            }
            AmMenuPolicy.Mode mode = amMenuPolicy.mode(client, id);
            boolean permission = "PERMISSION".equals(node.getStatus());
            if (mode == null) mode = permission ? AmMenuPolicy.Mode.PERMISSION : AmMenuPolicy.Mode.HIDDEN;
            if (mode == AmMenuPolicy.Mode.INHERIT) {
                node = index.get(node.getParentId());
                continue;
            }
            allowed = switch (mode) {
                case PUBLIC -> true;
                case AUTHENTICATED -> user != null;
                case PERMISSION -> user != null && permission;
                case CUSTOM -> amMenuPolicy.allows(user, client, id);
                case HIDDEN, INHERIT -> false;
            };
            break;
        }
        for (String id : visited) result.put(id, allowed);
        return allowed;
    }

    private List<CmPathNode> menuNodes(List<AmResource.DTO> resList) {

        if (resList == null) {
            return null;
        }

        List<CmPathNode> list = new ArrayList<>(resList.size());

        for (AmResource.DTO dto : resList) {
            CmPathNode node = new CmPathNode(dto.getOid(), dto.getResName(), dto.getParentOid());
            if (!StringCheck.isEmpty(dto.getPermHashOid(), true)) node.setStatus("PERMISSION");
            node.setIcon(dto.getResIcon());
            node.setI18n(dto.getResI18n());
            node.setPath(dto.getResUrl());

            list.add(node);
        }

        return list;
    }
}
