/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:29:42
 */

package com.nowone.cms.service.impl;

import static com.nowone.cms.service.util.CmsMappingGuard.required;
import static com.nowone.cms.service.util.CmsMappingGuard.validateSortOrder;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import com.nowone.cms.cmm.util.CmsBoardPath;
import com.nowone.cms.persistence.CmsContentBoardRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.service.CmsBoardService;
import com.nowone.cms.service.CmsContentBoardService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.util.CmsBoardGuard;
import com.nowone.cms.service.util.CmsContentGuard;
import com.nowone.cms.service.util.CmsPostSummary;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCmsContentBoardService")
public class DefaultCmsContentBoardService
        extends AbstractCmService<CmsContentBoard.DTO, String, CmsContentBoardRepository>
        implements CmsContentBoardService {

    private final CmsContentRepository cmsContentRepository;

    private final CmsBoardService cmsBoardService;

    private final CmsContentService cmsContentService;

    protected final EventPublisher eventPublisher;

    /** 콘텐츠 잠금·게시판 검증·매핑 저장 및 기존 이벤트 발행 의존성을 구성한다. */
    public DefaultCmsContentBoardService(
            IdGenerator idGenerator,
            CmsContentBoardRepository cmsContentBoardRepository,
            CmsContentRepository cmsContentRepository,
            CmsBoardService cmsBoardService,
            CmsContentService cmsContentService,
            EventPublisher eventPublisher) {
        super(idGenerator, cmsContentBoardRepository);

        this.cmsContentRepository = cmsContentRepository;
        this.cmsBoardService = cmsBoardService;
        this.cmsContentService = cmsContentService;
        this.eventPublisher = eventPublisher;
    }

    /** 생성 기본 진입점에도 연결 규칙을 적용하며 명시 정렬 입력은 재연결 시 갱신한다. */
    @Override
    @Transactional
    public CmsContentBoard.DTO add(CmsContentBoard.DTO dto) {
        return connectCommand(dto);
    }

    /** 생성 기본 수정도 대표 단일성 및 불변 조합을 검증한다. */
    @Override
    @Transactional
    public CmsContentBoard.DTO edit(CmsContentBoard.DTO dto) {
        Targets targets = validateTargets(dto.getCntOid(), dto.getBoardOid());
        CmsContentBoard.DTO before = mapping(dto.getCntOid(), dto.getBoardOid());
        if (!Objects.equals(before.getOid(), dto.getOid())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"oid"});
        }
        CmsBoardGuard.validatePrimaryYn(dto.getPrimaryYn());
        validateSortOrder(dto.getSortOrder(), false);
        String primaryYn = dto.getPrimaryYn() == null ? before.getPrimaryYn() : dto.getPrimaryYn();
        String itemStatus = dto.getItemStatus() == null ? before.getItemStatus() : dto.getItemStatus();
        if (!"ENABLED".equals(itemStatus) && !"DISABLED".equals(itemStatus)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
        if (targets.staff()) requireEnabled(itemStatus);
        if ("Y".equals(primaryYn)) {
            requireEnabled(itemStatus);
            clearPrimary(dto.getCntOid(), before.getOid());
        }
        return update(
                before,
                before.toBuilder()
                        .primaryYn(primaryYn)
                        .itemStatus(itemStatus)
                        .sortOrder(dto.getSortOrder() == null ? before.getSortOrder() : dto.getSortOrder())
                        .build());
    }

    /** 생성 기본 삭제도 DISABLED 전환으로 위임하여 물리 삭제·DELETED 전환을 하지 않는다. */
    @Override
    @Transactional
    public CmsContentBoard.DTO remove(CmsContentBoard.DTO dto) {
        return unlink(dto.getCntOid(), dto.getBoardOid());
    }

    /**
     * 활성 중복은 오류이고 DISABLED 연결만 같은 행으로 복구한다(GLOSSARY §5.7.5 및 확정 지시).
     * 신규 행에는 ADD, 복구에는 EDIT 이벤트를 사용한다. 새 이벤트 타입은 만들지 않는다.
     */
    @Override
    @Transactional
    public CmsContentBoard.DTO connect(String cntOid, String boardOid, String primaryYn) {
        return connectCommand(CmsContentBoard.DTO
                .builder()
                .cntOid(cntOid)
                .boardOid(boardOid)
                .primaryYn(primaryYn)
                .build());
    }

    /** 생성 기본 add의 정렬 입력도 수용하고, 명시 정렬이 없는 connect는 기존 정렬을 유지한다. */
    private CmsContentBoard.DTO connectCommand(CmsContentBoard.DTO command) {
        CmsContent.DTO content =
                validateTargets(command.getCntOid(), command.getBoardOid()).content();
        CmsBoardGuard.validatePrimaryYn(command.getPrimaryYn());
        validateSortOrder(command.getSortOrder(), false);
        CmsContentBoard.DTO before = existingMapping(command.getCntOid(), command.getBoardOid());
        if (before != null && "ENABLED".equals(before.getItemStatus())) {
            throw new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"boardOid"});
        }
        if (before != null && !"DISABLED".equals(before.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
        String primaryYn = command.getPrimaryYn() == null ? "N" : command.getPrimaryYn();
        if ("Y".equals(primaryYn)) {
            clearPrimary(command.getCntOid(), before == null ? null : before.getOid());
        }
        if (before != null) {
            return update(
                    before,
                    before.toBuilder()
                            .itemStatus("ENABLED")
                            .primaryYn(primaryYn)
                            .sortOrder(command.getSortOrder() == null ? before.getSortOrder() : command.getSortOrder())
                            .build());
        }
        CmsContentBoard.DTO created = command.toBuilder()
                // comp_oid 컬럼은 제거되었다. 테넌트는 스키마로 구분하므로 DTO 호환 필드로만 남긴 값이고
                // 저장·스코핑에는 사용하지 않는다. 미지정이면 콘텐츠 값을 복사한다.
                .compOid(command.getCompOid() == null ? content.getCompOid() : command.getCompOid())
                .oid(StringCheck.isEmpty(command.getOid(), true) ? newOid() : command.getOid())
                .itemStatus("ENABLED")
                .primaryYn(primaryYn)
                .sortOrder(command.getSortOrder() == null ? 0L : command.getSortOrder())
                .build();
        CmsContentBoard.DTO saved = super.add(created);
        eventPublisher.publish(new CmsContentBoard.Event(CmsContentBoard.Event.ADD, saved, command));
        return saved;
    }

    /**
     * 콘텐츠를 게시판에 연결하고 곧바로 live 로 전환한다.
     *
     * <p>연결과 발행을 같은 트랜잭션에서 처리하므로 발행이 실패하면 연결도 롤백된다.
     * 이미 공개된 콘텐츠는 발행 단계가 필요 없으므로 연결만 만든다.</p>
     */
    @Override
    @Transactional
    public CmsContentBoard.DTO connectAndPublish(String cntOid, String boardOid, String primaryYn, String operatorOid) {

        CmsContentBoard.DTO connected = connect(cntOid, boardOid, primaryYn);

        // 콘텐츠를 즉시 live 로 전환한다. 같은 트랜잭션이므로 실패하면 연결도 함께 롤백된다.
        cmsContentService.publishImmediately(cntOid, operatorOid);

        // 발행으로 콘텐츠 상태가 바뀌었으므로 조인 값을 다시 읽어 응답을 맞춘다.
        return get(connected.getOid());
    }

    /**
     * 해제는 행 상태 수정이므로 기존 EDIT 이벤트를 발행한다(물리 삭제 REMOVE가 아님).
     */
    @Override
    @Transactional
    public CmsContentBoard.DTO unlink(String cntOid, String boardOid) {
        if (validateTargets(cntOid, boardOid).staff()) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"boardOid"});
        }
        return disableMapping(mapping(cntOid, boardOid));
    }

    private CmsContentBoard.DTO disableMapping(CmsContentBoard.DTO before) {
        return update(
                before, before.toBuilder().itemStatus("DISABLED").primaryYn("N").build());
    }

    /** 콘텐츠 잠금 안에서 기존 대표 해제와 대상 지정을 원자 처리하며 각 수정에 EDIT를 발행한다. */
    @Override
    @Transactional
    public CmsContentBoard.DTO setPrimary(String cntOid, String boardOid) {
        validateTargets(cntOid, boardOid);
        CmsContentBoard.DTO before = mapping(cntOid, boardOid);
        requireEnabled(before.getItemStatus());
        clearPrimary(cntOid, before.getOid());
        return update(before, before.toBuilder().primaryYn("Y").build());
    }

    /** 단건 정렬 값 수정이므로 기존 EDIT 이벤트를 발행한다. */
    @Override
    @Transactional
    public CmsContentBoard.DTO reorder(String cntOid, String boardOid, Long sortOrder) {
        validateTargets(cntOid, boardOid);
        validateSortOrder(sortOrder, true);
        CmsContentBoard.DTO before = mapping(cntOid, boardOid);
        return update(before, before.toBuilder().sortOrder(sortOrder).build());
    }

    /** 조회는 이벤트를 발행하지 않고 DB에서 활성 조건 및 결정적 정렬을 적용한다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsContentBoard.DTO> listByBoard(String boardOid) {
        validateBoard(boardOid);
        SearchParam searchParam = SearchParam.builder()
                .addColumn("boardOid", boardOid)
                .addColumn("itemStatus", "ENABLED")
                .addSort("sortOrder", SortOrderType.ASC)
                .addSort("insertTime", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        return list(searchParam);
    }

    /**
     * 게시판에 글을 작성하고 곧바로 live 로 공개한다.
     *
     * <p>연결이 아니라 실제 게시판 내용(콘텐츠 + 리비전)을 새로 만든다. 작성·공개·연결을 같은 트랜잭션에서
     * 처리하므로 하나라도 실패하면 전부 되돌아간다. 콘텐츠 유형과 본문 포맷은 서버가 고정하고, 사용자가
     * 요약을 입력하지 않으면 본문 앞부분에서 서버가 요약을 만든다.</p>
     */
    @Override
    @Transactional
    public CmsContentBoard.DTO createPost(
            CmsContent.DTO content, String boardOid, String primaryYn, String operatorOid) {

        required(boardOid, "boardOid");
        validateBoard(boardOid);

        requirePostContent(content);

        CmsContent.DTO command = content.toBuilder()
                // 콘텐츠 유형과 본문 포맷은 서버 소유 값이다. 화면에서 고르지 않는다.
                .cntType(CmsConst.ContentType.POST)
                .cntSummary(resolveSummary(content.getCntSummary(), content.getCntBody()))
                .bodyFormat(CmsConst.BodyFormat.HTML)
                // 소유자는 작업자다. 화면 입력으로는 소유자를 지정하지 않는다.
                .ownerUserOid(operatorOid)
                .insertUser(operatorOid)
                .updateUser(operatorOid)
                .build();

        CmsContent.DTO created = cmsContentService.add(command);

        // 등록과 동시에 live 로 공개한다. 같은 트랜잭션이므로 실패하면 작성·연결도 롤백된다.
        cmsContentService.publishImmediately(created.getOid(), operatorOid);

        CmsContentBoard.DTO connected = connect(created.getOid(), boardOid, primaryYn);

        // 공개로 콘텐츠 상태가 바뀌었으므로 조인 값을 다시 읽어 응답을 맞춘다.
        return get(connected.getOid());
    }

    /**
     * 게시판 글의 제목과 본문을 고치고 곧바로 live 로 공개한다.
     *
     * <p>새 리비전을 만들어 발행하므로 이전 리비전은 그대로 남는다. 사용자가 고칠 수 있는 값은 제목과
     * 본문이며, 요약은 사용자 입력을 우선하고 입력이 없으면 본문 앞부분에서 서버가 만든다. 그 밖의 값은
     * 서버가 이전 라이브 리비전 값을 유지한다.</p>
     */
    @Override
    @Transactional
    public CmsContentBoard.DTO updatePost(CmsContent.DTO content, String boardOid, String operatorOid) {

        requirePostContent(content);
        CmsContent.DTO current = validateTargets(content.getOid(), boardOid).content();

        // 이 게시판에 연결된 글만 수정할 수 있다.
        mapping(content.getOid(), boardOid);

        CmsContent.DTO live = cmsContentService.getLiveContent(content.getOid());

        if (live == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"cntOid"});
        }

        // 게시판 글(POST) 만 수정할 수 있다.
        CmsContentGuard.assertPostContent(live);

        CmsContent.DTO command = live.toBuilder()
                .oid(live.getOid())
                // 낙관 잠금 기준은 서버가 읽은 현재 작업중 리비전이다.
                .draftRevOid(current.getDraftRevOid())
                .cntTitle(content.getCntTitle())
                .cntSummary(resolveSummary(content.getCntSummary(), content.getCntBody()))
                .cntBody(content.getCntBody())
                .bodyFormat(CmsConst.BodyFormat.HTML)
                // 회사 값은 저장 컬럼이 아니라 호환 필드다. 요청에 있으면 그 값을 쓰고,
                // 없으면 라이브 값으로 채운다. 비면 저장 검증을 통과하지 못한다.
                .compOid(content.getCompOid() == null ? live.getCompOid() : content.getCompOid())
                .updateUser(operatorOid)
                .build();

        CmsContent.DTO edited = cmsContentService.edit(command);

        // 수정과 동시에 live 로 공개한다. 같은 트랜잭션이므로 실패하면 수정도 롤백된다.
        cmsContentService.publishImmediately(edited.getOid(), operatorOid);

        return get(mapping(content.getOid(), boardOid).getOid());
    }

    /**
     * 게시판 글을 논리 삭제한다.
     *
     * <p>물리 삭제하지 않고 콘텐츠의 행 상태를 {@code DELETED} 로 전환하고, 이 게시판의 연결을 비활성화한다.
     * 다른 게시판에 연결된 매핑은 유지한다.</p>
     */
    @Override
    @Transactional
    public CmsContentBoard.DTO deletePost(String cntOid, String boardOid, String operatorOid) {

        CmsContent.DTO content = validateTargets(cntOid, boardOid).content();
        CmsContentBoard.DTO before = mapping(cntOid, boardOid);

        // 물리 삭제 없이 논리 삭제한다. 리비전 이력과 포인터는 보존된다.
        cmsContentService.remove(CmsContent.DTO
                .builder()
                .oid(cntOid)
                .compOid(content.getCompOid())
                .updateUser(operatorOid)
                .build());

        // 이 게시판 연결만 비활성화한다. 다른 게시판 연결은 유지한다.
        return disableMapping(before);
    }

    /** 글 작성·수정에 필요한 제목과 본문을 확인한다. */
    private void requirePostContent(CmsContent.DTO content) {
        if (content == null) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"content"});
        }

        required(content.getCntTitle(), "cntTitle");
        required(content.getCntBody(), "cntBody");
    }

    /** 사용자 요약이 있으면 그대로 쓰고, 없으면 본문 앞부분에서 서버가 요약을 만든다. */
    private String resolveSummary(String cntSummary, String cntBody) {
        if (!StringCheck.isEmpty(cntSummary, true)) {
            return cntSummary;
        }

        return CmsPostSummary.fromBody(cntBody);
    }

    /**
     * 같은 콘텐츠의 모든 쓰기에서 getForUpdate를 먼저 선점해 대표 지정과 최초 연결까지 직렬화한다.
     * 기존 PESSIMISTIC_WRITE 조회를 잠금 앵커로만 사용하며 회사 조건은 적용하지 않는다.
     *
     * <p>게시판에 붙일 수 있는 콘텐츠는 게시판 글({@code cnt_type=POST}) 뿐이다. 공식 콘텐츠는
     * 라우트 경로로 공개한다.</p>
     */
    private Targets validateTargets(String cntOid, String boardOid) {
        required(cntOid, "cntOid");
        required(boardOid, "boardOid");
        CmsContent.DTO content = cmsContentRepository.getForUpdate(cntOid);
        if (content == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"cntOid"});
        }
        // 게시판 매핑은 게시판 글(POST) 만 허용한다.
        CmsContentGuard.assertPostContent(content);
        boolean staff = CmsBoardPath.isStaff(validateBoard(boardOid).getBoardType());
        // 콘텐츠 잠금 안에서 검사해 동시 최초 연결과 해제 후 이동도 차단한다.
        if (repository.conflictsWithStaffBoard(cntOid, boardOid, staff)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"boardOid"});
        }
        return new Targets(content, staff);
    }

    private record Targets(CmsContent.DTO content, boolean staff) {}

    /** 상위 get으로 게시판 존재를 확인하고 활성 상태만 검증한다. */
    private CmsBoard.DTO validateBoard(String boardOid) {
        required(boardOid, "boardOid");
        CmsBoard.DTO board = cmsBoardService.get(boardOid);
        if (board == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"boardOid"});
        }
        requireEnabled(board.getItemStatus());
        return board;
    }

    /** 동일 콘텐츠 잠금이 유지된 트랜잭션에서 기존 대표를 해제한다. */
    private void clearPrimary(String cntOid, String targetOid) {
        for (CmsContentBoard.DTO existing : findByCntOidAndPrimaryYn(cntOid, "Y")) {
            if (!Objects.equals(existing.getOid(), targetOid)) {
                update(existing, existing.toBuilder().primaryYn("N").build());
            }
        }
    }

    /** 수정 전후를 기존 EDIT 이벤트로 전달해 상태·대표·정렬 변경을 동일하게 알린다. */
    private CmsContentBoard.DTO update(CmsContentBoard.DTO before, CmsContentBoard.DTO command) {
        CmsContentBoard.DTO saved = super.edit(command);
        eventPublisher.publish(new CmsContentBoard.Event(CmsContentBoard.Event.EDIT, saved, before));
        return saved;
    }

    /** 콘텐츠·게시판 조합으로 조회하며 없는 매핑은 부재 오류로 구분한다. */
    private CmsContentBoard.DTO mapping(String cntOid, String boardOid) {
        CmsContentBoard.DTO found = existingMapping(cntOid, boardOid);
        if (found == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"boardOid"});
        }
        return found;
    }

    /** 콘텐츠·게시판 조합의 기존 매핑을 찾는다. 없으면 null 을 반환한다. */
    private CmsContentBoard.DTO existingMapping(String cntOid, String boardOid) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntOid", cntOid)
                .addColumn("boardOid", boardOid)
                .build();
        return getFirst(searchParam);
    }

    /** 기존 대표 해제를 위해 비활성 행까지 포함해 대표 여부로 조회한다. */
    private List<CmsContentBoard.DTO> findByCntOidAndPrimaryYn(String cntOid, String primaryYn) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntOid", cntOid)
                .addColumn("primaryYn", primaryYn)
                .build();
        return list(searchParam);
    }

    private void requireEnabled(String status) {
        if (!"ENABLED".equals(status)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
    }
}
