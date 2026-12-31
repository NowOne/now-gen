package com.nowone.cms.service.impl;

import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import com.nowone.cms.cmm.util.CmsBoardPath;
import com.nowone.cms.persistence.CmsBoardRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentRepository.StaffPage;
import com.nowone.cms.persistence.CmsContentRepository.StaffRow;
import com.nowone.cms.service.CmsContentBoardService;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.cms.service.CmsStaffAccess.Item;
import com.nowone.cms.service.CmsStaffAccess.Rights;
import com.nowone.cms.service.CmsStaffFiles;
import com.nowone.cms.service.CmsStaffPosts;
import com.nowone.cms.service.util.CmsContentGuard;
import com.nowone.hr.inter.HrUserInfoInterService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jsoup.nodes.Entities;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 직원의 요청 범위를 확인한 뒤 기존 게시판 글 명령을 실행한다. */
@Service
@Transactional(readOnly = true)
public class DefaultCmsStaffPosts implements CmsStaffPosts {
    private static final int PAGE_SIZE = 15;
    private final CmsBoardRepository cmsBoardRepository;
    private final CmsContentRepository cmsContentRepository;
    private final CmsContentBoardService cmsContentBoardService;
    private final CmsStaffAccess cmsStaffAccess;
    private final Optional<LoggedInfoService> loggedInfoService;
    private final Optional<HrUserInfoInterService> hrUserInfoInterService;
    private final CmsStaffFiles cmsStaffFiles;

    public DefaultCmsStaffPosts(
            CmsBoardRepository cmsBoardRepository,
            CmsContentRepository cmsContentRepository,
            CmsContentBoardService cmsContentBoardService,
            CmsStaffAccess cmsStaffAccess,
            Optional<LoggedInfoService> loggedInfoService,
            Optional<HrUserInfoInterService> hrUserInfoInterService,
            CmsStaffFiles cmsStaffFiles) {
        this.cmsBoardRepository = cmsBoardRepository;
        this.cmsContentRepository = cmsContentRepository;
        this.cmsContentBoardService = cmsContentBoardService;
        this.cmsStaffAccess = cmsStaffAccess;
        this.loggedInfoService = loggedInfoService;
        this.hrUserInfoInterService = hrUserInfoInterService;
        this.cmsStaffFiles = cmsStaffFiles;
    }

    @Override
    public List<Board> boards() {
        SearchParam filter = SearchParam.builder()
                .addColumn("itemStatus", "ENABLED")
                .addColumn("boardType", List.copyOf(CmsBoardPath.STAFF_TYPES), OpType.IN)
                .addSort("sortOrder", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        List<Board> result = new ArrayList<>();
        Map<String, String> departments = null;
        for (CmsBoard.DTO board : cmsBoardRepository.list(filter)) {
            Rights rights = cmsStaffAccess.rights(board.getOid());
            if (!rights.read()) continue;
            String name = board.getBoardName();
            String audience = "사내 전체";
            if ("STAFF_DEPT".equals(board.getBoardType())) {
                if (departments == null) {
                    departments = new HashMap<>();
                    for (CmsStaffAccess.Department dept : cmsStaffAccess.departments()) {
                        departments.put(dept.oid(), dept.name());
                    }
                }
                String dept = departments.get(board.getDeptOid());
                if (dept == null || dept.isBlank()) continue;
                if (!name.contains(dept)) name = dept + " · " + name;
                audience = dept + "만";
            }
            result.add(new Board(board.getOid(), name, audience, rights.write(), rights.comment()));
        }
        return result;
    }

    private void requireRead(String board) {
        if (!cmsStaffAccess.rights(board).read()) throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    private Map<String, String> authors(List<StaffRow> rows) {
        if (rows.isEmpty()) return Map.of();
        List<String> owners = rows.stream().map(StaffRow::owner).distinct().toList();
        return hrUserInfoInterService.map(users -> users.listNames(owners)).orElseGet(Map::of);
    }

    private String author(Map<String, String> names, StaffRow row) {
        String name = names.get(row.owner());
        return name == null || name.isBlank() ? "이름 확인 불가" : name;
    }

    @Override
    public Page list(String board, String q, int page) {
        requireRead(board);
        String title = q == null ? "" : q.strip();
        if (title.length() > 100 || page < 0 || page > Integer.MAX_VALUE / PAGE_SIZE) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        }
        StaffPage result = cmsContentRepository.staffPosts(board, title, page * PAGE_SIZE, PAGE_SIZE);
        Map<String, String> names = authors(result.rows());
        return new Page(
                result.rows().stream()
                        .map(row -> new Summary(row.oid(), row.title(), author(names, row), row.time()))
                        .toList(),
                result.total());
    }

    private StaffRow current(String board, String oid) {
        requireRead(board);
        StaffRow row = cmsContentRepository.staffPost(board, oid);
        if (row == null) throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        return row;
    }

    @Override
    public Post get(String board, String oid) {
        return detail(board, current(board, oid));
    }

    private Post detail(String board, StaffRow row) {
        CmsStaffFiles.Info info = cmsStaffFiles.info(board, row.oid(), row.revision());
        boolean mine = loggedInfoService
                .map(LoggedInfoService::loginUser)
                .map(actor -> row.owner().equals(actor.getOid()))
                .orElse(false);
        return new Post(
                row.oid(),
                row.title(),
                Parser.unescapeEntities(row.body(), false),
                author(authors(List.of(row)), row),
                row.time(),
                mine,
                row.revision(),
                info == null ? null : info.oid(),
                info == null ? null : info.name());
    }

    /** 해당 게시판에서 글을 읽을 수 있을 때만 잠그고, 잠금 대기 중 발생한 변경도 검사한다. */
    private String lockOwned(String board, String oid, String revision) {
        StaffRow row = current(board, oid);
        CmsContent.DTO locked = cmsContentRepository.getForUpdate(oid);
        if (locked == null || !"ENABLED".equals(locked.getItemStatus()) || locked.getLiveRevOid() == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
        String writer = cmsStaffAccess.requireOwner(board, Item.POST, locked.getOwnerUserOid());
        CmsContentGuard.assertDraftUnchanged(revision, locked.getLiveRevOid());
        CmsContentGuard.assertDraftUnchanged(revision, row.revision());
        CmsContentGuard.assertDraftUnchanged(revision, locked.getDraftRevOid());
        return writer;
    }

    @Override
    @Transactional
    public Post save(String board, String oid, String revision, String title, String body, String fileOid) {
        if (title == null
                || title.isBlank()
                || title.length() > 250
                || body == null
                || body.isBlank()
                || body.length() > 100000
                || (oid == null && revision != null)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        }
        // 기존 게시판 명령이 HTML을 저장하므로 직원의 일반 텍스트는 한 번만 이스케이프한다.
        CmsContent.DTO input = CmsContent.DTO
                .builder()
                .oid(oid)
                .cntTitle(title.strip())
                .cntBody(Entities.escape(body))
                .build();
        CmsContentBoard.DTO saved;
        if (oid == null) {
            String writer = cmsStaffAccess.requireCreate(board, Item.POST);
            saved = cmsContentBoardService.createPost(input, board, "Y", writer);
        } else {
            String writer = lockOwned(board, oid, revision);
            saved = cmsContentBoardService.updatePost(input, board, writer);
        }
        StaffRow row = current(board, saved.getCntOid());
        cmsStaffFiles.bind(board, row.oid(), row.revision(), fileOid);
        return detail(board, row);
    }

    @Override
    @Transactional
    public void remove(String board, String oid, String revision) {
        String writer = lockOwned(board, oid, revision);
        cmsContentBoardService.deletePost(oid, board, writer);
    }
}
