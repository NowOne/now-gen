package com.nowone.cms.service.impl;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.persistence.CmsCommentRepository;
import com.nowone.cms.persistence.CmsCommentRepository.Row;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.cms.service.CmsStaffAccess.Item;
import com.nowone.cms.service.CmsStaffComments;
import com.nowone.hr.inter.HrUserInfoInterService;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DefaultCmsStaffComments implements CmsStaffComments {
    private final CmsStaffAccess cmsStaffAccess;
    private final CmsContentRepository cmsContentRepository;
    private final CmsCommentRepository cmsCommentRepository;
    private final Optional<LoggedInfoService> loggedInfoService;
    private final Optional<HrUserInfoInterService> hrUserInfoInterService;

    public DefaultCmsStaffComments(
            CmsStaffAccess cmsStaffAccess,
            CmsContentRepository cmsContentRepository,
            CmsCommentRepository cmsCommentRepository,
            Optional<LoggedInfoService> loggedInfoService,
            Optional<HrUserInfoInterService> hrUserInfoInterService) {
        this.cmsStaffAccess = cmsStaffAccess;
        this.cmsContentRepository = cmsContentRepository;
        this.cmsCommentRepository = cmsCommentRepository;
        this.loggedInfoService = loggedInfoService;
        this.hrUserInfoInterService = hrUserInfoInterService;
    }

    private void readable(String board, String oid) {
        if (!cmsStaffAccess.rights(board).read()) throw new CmException(CmErrorCode.ACCESS_DENIED);
        if (cmsContentRepository.staffPost(board, oid) == null) throw new CmException(CmErrorCode.DATA_NOT_FOUND);
    }

    @Override
    public List<Comment> list(String board, String oid) {
        readable(board, oid);
        List<Row> rows = cmsCommentRepository.list(oid);
        Set<String> parents = new HashSet<>();
        Set<String> authors = new LinkedHashSet<>();
        for (Row row : rows) {
            if (row.deleted()) continue;
            authors.add(row.owner());
            if (row.parentId() != null) parents.add(row.parentId());
        }
        if (authors.isEmpty()) return List.of();
        Map<String, String> names = hrUserInfoInterService
                .map(users -> users.listNames(List.copyOf(authors)))
                .orElseGet(Map::of);
        String actor = loggedInfoService
                .map(LoggedInfoService::loginUser)
                .map(user -> user.getOid())
                .orElse(null);
        List<Comment> result = new ArrayList<>();
        for (Row row : rows) {
            if (row.deleted()) {
                if (row.parentId() == null && parents.contains(row.id()))
                    result.add(new Comment(row.id(), null, null, null, null, false, true));
                continue;
            }
            String name = names.get(row.owner());
            result.add(new Comment(
                    row.id(),
                    row.parentId(),
                    name == null || name.isBlank() ? "이름 확인 불가" : name,
                    row.time().toEpochMilli(),
                    row.body(),
                    row.owner().equals(actor),
                    false));
        }
        return result;
    }

    private void lock(String board, String oid) {
        // 원글 삭제 및 원댓글 삭제와 답글 등록이 엇갈리지 않도록 동일한 글을 먼저 잠근다.
        readable(board, oid);
        if (cmsContentRepository.getForUpdate(oid) == null || cmsContentRepository.staffPost(board, oid) == null)
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
    }

    private Row active(String oid, String id) {
        Row row = cmsCommentRepository.find(oid, id);
        if (row == null || row.deleted()) throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        return row;
    }

    private void lockOwned(String board, String oid, String id) {
        lock(board, oid);
        Row row = active(oid, id);
        cmsStaffAccess.requireOwner(board, row.parentId() == null ? Item.COMMENT : Item.REPLY, row.owner());
    }

    @Override
    @Transactional
    public String save(String board, String oid, String id, String parentId, String body) {
        if (body == null
                || body.length() > 2000
                || body.codePoints().allMatch(ch -> Character.isWhitespace(ch) || Character.isSpaceChar(ch))
                || (id != null && parentId != null)) throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        if (id != null) {
            lockOwned(board, oid, id);
            cmsCommentRepository.edit(oid, id, body);
            return id;
        }
        lock(board, oid);
        String actor = cmsStaffAccess.requireCreate(board, parentId == null ? Item.COMMENT : Item.REPLY);
        if (parentId != null && active(oid, parentId).parentId() != null)
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        return cmsCommentRepository.create(oid, parentId, actor, body);
    }

    @Override
    @Transactional
    public void remove(String board, String oid, String id) {
        lockOwned(board, oid, id);
        cmsCommentRepository.remove(oid, id);
    }
}
