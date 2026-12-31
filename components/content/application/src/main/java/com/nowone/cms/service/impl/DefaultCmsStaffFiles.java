package com.nowone.cms.service.impl;

import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.persistence.CmsContentBoardRepository;
import com.nowone.cms.service.CmsContentMediaRefService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.cms.service.CmsStaffFiles;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 직원 첨부는 현재 게시본에만 연결하고 조회할 때마다 직원 권한을 대조한다. */
@Service
public class DefaultCmsStaffFiles implements CmsStaffFiles {
    private static final String FIELD = "editor_private_file";
    private final CmsStaffAccess cmsStaffAccess;
    private final CmsContentService cmsContentService;
    private final CmsContentBoardRepository cmsContentBoardRepository;
    private final CmsContentMediaRefService cmsContentMediaRefService;
    private final Optional<Storage> storage;

    public DefaultCmsStaffFiles(
            CmsStaffAccess cmsStaffAccess,
            CmsContentService cmsContentService,
            CmsContentBoardRepository cmsContentBoardRepository,
            CmsContentMediaRefService cmsContentMediaRefService,
            Optional<Storage> storage) {
        this.cmsStaffAccess = cmsStaffAccess;
        this.cmsContentService = cmsContentService;
        this.cmsContentBoardRepository = cmsContentBoardRepository;
        this.cmsContentMediaRefService = cmsContentMediaRefService;
        this.storage = storage;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void bind(String board, String oid, String revision, String fileOid) {
        if (fileOid == null || fileOid.isBlank()) return;
        CmsContent.DTO post = current(board, oid, revision);
        String actor = cmsStaffAccess.requireOwner(board, CmsStaffAccess.Item.POST, post.getOwnerUserOid());
        storage.orElseThrow(() -> new CmException(CmErrorCode.ACCESS_DENIED)).confirm(board, oid, fileOid, actor);
        cmsContentMediaRefService.bindFile(oid, revision, FIELD, fileOid);
    }

    @Override
    @Transactional(readOnly = true)
    public Info info(String board, String oid, String revision) {
        if (storage.isEmpty()) return null;
        if (!cmsStaffAccess.rights(board).read()) throw new CmException(CmErrorCode.ACCESS_DENIED);
        current(board, oid, revision);
        List<CmsContentMediaRef.DTO> files = cmsContentMediaRefService.listByField(oid, revision, FIELD);
        return files.size() == 1
                ? storage.get().info(board, oid, files.getFirst().getMediaOid())
                : null;
    }

    private CmsContent.DTO current(String board, String oid, String revision) {
        CmsContent.DTO post = cmsContentService.getLiveContent(oid);
        if (post == null
                || !"POST".equals(post.getCntType())
                || board == null
                || revision == null
                || !revision.equals(post.getLiveRevOid())
                || cmsContentBoardRepository.getFirst(SearchParam.builder()
                                .addColumn("cntOid", oid)
                                .addColumn("boardOid", board)
                                .addColumn("itemStatus", "ENABLED")
                                .build())
                        == null
                || cmsContentBoardRepository.conflictsWithStaffBoard(oid, board, true))
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        return post;
    }
}
