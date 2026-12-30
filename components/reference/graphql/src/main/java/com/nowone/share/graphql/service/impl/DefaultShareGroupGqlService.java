/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-30 22:54:00
 */

package com.nowone.share.graphql.service.impl;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.graphql.service.ShareGroupGqlService;
import com.nowone.share.graphql.service.ShareGroupVisibility;
import com.nowone.share.graphql.service.ShareGroupVisibility.Mode;
import com.nowone.share.service.ShareGroupService;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service("defaultShareGroupGqlService")
public class DefaultShareGroupGqlService extends AbstractGqlService<ShareGroup.DTO, String>
        implements ShareGroupGqlService {

    // @Resource(name="${bean.share.group.service:defaultShareGroupService}")
    protected final ShareGroupService shareGroupService;

    public DefaultShareGroupGqlService(ShareGroupService shareGroupService) {
        super(shareGroupService);

        this.shareGroupService = shareGroupService;
    }

    private ShareGroupVisibility visibility;

    /** 설정하지 않은 솔루션은 기존 GraphQL 작업 단위 권한을 사용한다. */
    @Autowired(required = false)
    public void setVisibility(ShareGroupVisibility visibility) {
        this.visibility = visibility;
    }

    @Override
    public ShareGroup.DTO changeParentOrder(String oid, String parentOid, String preOid) {
        requireWritable(oid);
        requireWritable(parentOid);
        requireWritable(preOid);
        return shareGroupService.changeParentOrder(oid, parentOid, preOid);
    }

    @Override
    public ShareGroup.DTO changeUseYn(String oid, String useYn) {
        requireWritable(oid);
        return shareGroupService.changeUseYn(oid, useYn);
    }

    @Override
    public ShareGroup.DTO get(String oid) {
        return project(shareGroupService.get(oid));
    }

    @Override
    public List<ShareGroup.DTO> list(SearchParam search) {
        if (visibility == null) return super.list(search);
        return visiblePage(search).getList();
    }

    @Override
    public PageResult<ShareGroup.DTO> listWithPage(SearchParam search) {
        return visibility == null ? super.listWithPage(search) : visiblePage(search);
    }

    @Override
    public Long count(SearchParam search) {
        return visibility == null ? super.count(search) : visiblePage(search).getTotalCount();
    }

    @Override
    public Long countAll() {
        return visibility == null
                ? super.countAll()
                : count(SearchParam.builder().isAll(true).build());
    }

    private PageResult<ShareGroup.DTO> visiblePage(SearchParam search) {
        SearchParam request = search == null ? SearchParam.builder().build() : search;
        SearchParam all =
                request.toBuilder().needPage(false).offset(-1).limit(-1).build();
        List<ShareGroup.DTO> visible = shareGroupService.list(all).stream()
                .map(this::project)
                .filter(Objects::nonNull)
                .toList();
        int start = Math.min(Math.max(0, request.getOffset()), visible.size());
        int limit = request.getLimit();
        int end = limit < 0 ? visible.size() : start + Math.min(limit, visible.size() - start);
        return new PageResult<>(visible.subList(start, end), request.getPage(), request.getSize(), visible.size());
    }

    /** 전체 경로에는 검색 결과 밖의 조상도 포함된다. 원본 DTO와 공유 캐시는 변경하지 않는다. */
    private ShareGroup.DTO project(ShareGroup.DTO node) {
        if (visibility == null || node == null) return node;
        String path = node.getFullPath();
        if (path == null || !path.startsWith("/") || node.getOid() == null || !path.endsWith("/" + node.getOid()))
            return null;
        List<String> visible = new ArrayList<>();
        for (String oid : path.substring(1).split("/", -1)) {
            if (oid.isBlank()) return null;
            Mode mode = visibility.mode(oid);
            if (mode == null || mode == Mode.HIDE_SUBTREE || (oid.equals(node.getOid()) && mode != Mode.SHOW))
                return null;
            if (mode == Mode.LIMIT_PATH) visible.clear();
            if (mode == Mode.SHOW) visible.add(oid);
        }
        int depth = visible.size() - 1;
        return node.toBuilder()
                .parentOid(depth == 0 ? null : visible.get(depth - 1))
                .nodeDepth(depth)
                .fullPath("/" + String.join("/", visible))
                .build();
    }

    private void requireWritable(String oid) {
        if (visibility == null || oid == null || oid.isBlank()) return;
        ShareGroup.DTO node = shareGroupService.get(oid);
        ShareGroup.DTO projected = project(node);
        if (projected == null || !projected.getFullPath().equals(node.getFullPath()))
            throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    @Override
    public ShareGroup.DTO add(ShareGroup.DTO dto) {
        requireWritable(dto.getParentOid());
        return super.add(dto);
    }

    @Override
    public ShareGroup.DTO edit(ShareGroup.DTO dto) {
        requireWritable(dto.getOid());
        return super.edit(dto);
    }

    @Override
    public ShareGroup.DTO remove(ShareGroup.DTO dto) {
        requireWritable(dto.getOid());
        return super.remove(dto);
    }
}
