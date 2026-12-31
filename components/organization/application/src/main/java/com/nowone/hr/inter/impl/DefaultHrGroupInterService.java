package com.nowone.hr.inter.impl;

import com.google.gson.reflect.TypeToken;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.hr.cmm.constant.GroupType;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.inter.HrGroupInterService;
import com.nowone.hr.service.HrGroupMetaService;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.HrGroupUserService;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service("defaultHrGroupInterService")
public class DefaultHrGroupInterService implements HrGroupInterService {

    protected final HrGroupService hrGroupService;

    protected final HrGroupMetaService hrGroupMetaService;

    protected final HrGroupUserService hrGroupUserService;

    private Type hrDeptDTOListType = new TypeToken<List<HrGroup.DTO>>() {}.getType();

    protected final CmSolidCache<String> stringSolidCache;

    protected final Long deptListCacheTime; // 초단위

    public DefaultHrGroupInterService(
            HrGroupService hrGroupService,
            HrGroupMetaService hrGroupMetaService,
            HrGroupUserService hrGroupUserService,
            @Qualifier("stringSolidCache") CmSolidCache<String> stringSolidCache,
            @Value("${soild.cache.hr.dept.list.seconds:300}") long deptListCacheTime) {
        this.hrGroupService = hrGroupService;
        this.hrGroupMetaService = hrGroupMetaService;
        this.hrGroupUserService = hrGroupUserService;

        this.stringSolidCache = stringSolidCache;
        this.deptListCacheTime = deptListCacheTime;
    }

    protected List<HrGroup.DTO> withMetaList(List<HrGroup.DTO> groupList) {
        List<String> groupOidList = groupList.stream()
                .filter(group -> group != null && group.getOid() != null)
                .map(HrGroup.DTO::getOid)
                .distinct()
                .toList();

        if (groupOidList.isEmpty()) {
            return groupList;
        }

        SearchParam searchParam = SearchParam.builder()
                .isAll(true)
                .needPage(false)
                .addColumn("groupOid", groupOidList, OpType.IN)
                .build();

        List<HrGroupMeta.DTO> metaList = hrGroupMetaService.list(searchParam);
        if (metaList == null) {
            metaList = List.of();
        }

        // 회사별 현재 목록에 삭제된 메타가 다시 캐시되지 않도록 결합 전에 제외한다.
        Map<String, List<HrGroupMeta.DTO>> metaMap = metaList.stream()
                .filter(meta -> !CmConst.ItemStatus.DISABLED.equals(meta.getItemStatus()))
                .collect(Collectors.groupingBy(meta -> meta.getGroupOid()));

        return groupList.stream()
                .map(group -> {
                    if (group == null || group.getOid() == null) {
                        return group;
                    }

                    return applyMetaList(group, metaMap.getOrDefault(group.getOid(), List.of()));
                })
                .toList();
    }

    protected HrGroup.DTO applyMetaList(HrGroup.DTO group, List<HrGroupMeta.DTO> listMetaList) {
        if (group == null) {
            return group;
        }

        return group.toBuilder().metaList(listMetaList).build();
    }

    protected List<HrGroup.DTO> listGroupType(GroupType groupType, String cacheId) {

        // 회사가 없는 내부 호출은 다른 요청의 목록을 읽거나 캐시에 남기지 않는다.
        if (cacheId != null) {
            Optional<String> optCacheData = stringSolidCache.get(cacheId);
            if (optCacheData.isPresent()) {
                return JsonUtil.stringToType(optCacheData.get(), hrDeptDTOListType);
            }
        }

        SearchParam searchParam = SearchParam.builder()
                .isAll(true)
                .needPage(false)
                .addColumn("groupType", groupType.name())
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        List<HrGroup.DTO> deptList = hrGroupService.list(searchParam);

        if (deptList == null) {
            return null;
        }

        deptList = withMetaList(deptList);
        if (cacheId != null) {
            stringSolidCache.put(cacheId, JsonUtil.objectToString(deptList), deptListCacheTime);
        }

        return deptList;
    }

    protected String currentCompOid() {
        CmRequestContext context = CmScopedHelper.ctx();
        return context == null ? null : context.getCompOid();
    }

    @Override
    public List<HrGroup.DTO> listDept() {
        return listGroupType(GroupType.DEPT, HrConst.CacheKey.groupList(GroupType.DEPT.name(), currentCompOid()));
    }

    @Override
    public List<HrGroup.DTO> listVuGroup() {
        return listGroupType(GroupType.VG, HrConst.CacheKey.groupList(GroupType.VG.name(), currentCompOid()));
    }

    @Override
    public List<HrGroup.DTO> activeDepartments(String oid) {
        CmRequestContext context = CmScopedHelper.ctx();
        if (context == null
                || context.getCompOid() == null
                || context.getCompOid().isBlank()
                || context.getSchemaId() == null
                || context.getSchemaId().isBlank()
                || (oid != null && oid.isBlank())) return List.of();
        // 목록 캐시의 만료를 기다리지 않고 현재 회사 스키마에서 대상 상태를 확인한다.
        SearchParam.Builder query = SearchParam.builder()
                .isAll(true)
                .needPage(false)
                .addColumn("groupType", GroupType.DEPT.name())
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED);
        if (oid != null) query.addColumn("oid", oid);
        return hrGroupService.list(query.build()).stream()
                .filter(group ->
                        group != null && group.isUse() && GroupType.DEPT.name().equals(group.getGroupType()))
                .filter(group -> group.getCompOid() == null
                        || group.getCompOid().isBlank()
                        || context.getCompOid().equals(group.getCompOid()))
                .filter(group -> group.getOid() != null
                        && !group.getOid().isBlank()
                        && (oid == null || oid.equals(group.getOid())))
                .filter(group ->
                        group.getGroupName() != null && !group.getGroupName().isBlank())
                .toList();
    }

    @Override
    public boolean hasActiveMembership(String userOid, List<String> groupOids, long at) {
        if (userOid == null || userOid.isBlank() || groupOids == null || groupOids.isEmpty()) return false;
        SearchParam memberships = SearchParam.builder()
                .isAll(true)
                .addColumn("userOid", userOid)
                .addColumn("groupOid", groupOids, OpType.IN)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();
        List<String> candidates = hrGroupUserService.list(memberships).stream()
                .filter(row -> userOid.equals(row.getUserOid()) && groupOids.contains(row.getGroupOid()))
                .filter(row -> row.isUse() && validAt(row, at))
                .map(HrGroupUser.DTO::getGroupOid)
                .distinct()
                .toList();
        if (candidates.isEmpty()) return false;
        SearchParam groups = SearchParam.builder()
                .isAll(true)
                .addColumn("oid", candidates, OpType.IN)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();
        return hrGroupService.list(groups).stream()
                .anyMatch(group -> candidates.contains(group.getOid())
                        && CmConst.ItemStatus.ENABLED.equals(group.getItemStatus()));
    }

    // 현재 인원 집계와 같은 기준으로 대표 소속은 기간을 두지 않고 겸직은 시작 포함, 종료 제외로 본다.
    private static boolean validAt(HrGroupUser.DTO row, long at) {
        if (CmConst.YES.equals(row.getOrgYn())) return true;
        Long start = row.getStartTime();
        Long end = row.getEndTime();
        return CmConst.NO.equals(row.getOrgYn())
                && start != null
                && start <= at
                && (end == null || end == 0L || at < end);
    }

    @Override
    public List<String> listGroupUser(String groupOid) {

        SearchParam groupUserSp = SearchParam.builder()
                .isAll(true)
                .addColumn("groupOid", groupOid)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        List<HrGroupUser.DTO> groupUsers = hrGroupUserService.list(groupUserSp);

        List<String> userOidList = new ArrayList<>(groupUsers.size());
        for (HrGroupUser.DTO gu : groupUsers) {
            userOidList.add(gu.getUserOid());
        }

        return userOidList;
    }

    @Override
    public List<String> listGroupUser(List<String> groupOidList) {

        if (groupOidList == null || groupOidList.isEmpty()) {
            return List.of();
        }

        SearchParam groupUserSp = SearchParam.builder()
                .isAll(true)
                .addColumn("groupOid", groupOidList, OpType.IN)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        List<HrGroupUser.DTO> groupUsers = hrGroupUserService.list(groupUserSp);

        List<String> userOidList = new ArrayList<>(groupUsers.size());
        for (HrGroupUser.DTO gu : groupUsers) {
            userOidList.add(gu.getUserOid());
        }

        return userOidList;
    }

    @Override
    public Map<String, String> listNames(List<String> oidList) {

        SearchParam sp =
                SearchParam.builder().addColumn("oid", oidList, OpType.IN).build();

        List<HrGroup.DTO> list = hrGroupService.list(sp);

        if (list == null || list.isEmpty()) {
            return Map.of();
        }

        Map<String, String> map = new HashMap<>();
        for (HrGroup.DTO dto : list) {
            map.put(dto.getOid(), dto.getGroupName());
        }

        return map;
    }
}
