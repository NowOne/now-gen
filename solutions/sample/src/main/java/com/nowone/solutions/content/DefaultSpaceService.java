package com.nowone.solutions.content;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ShaUtil;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.service.CmsBoardService;
import com.nowone.flm.cmm.dto.FlmFileFolder;
import com.nowone.flm.service.FlmFileFolderService;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 단일 회사의 자료실은 한 게시판과 같은 OID의 첨부 폴더로 구성된다. */
@Service
class DefaultSpaceService implements SpaceService {
    private static final String SPACE = "SPACE";
    private static final String ATTACHMENT = "ATTACHMENT";
    private final CmsBoardService cmsBoardService;
    private final FlmFileFolderService flmFileFolderService;

    DefaultSpaceService(CmsBoardService cmsBoardService, FlmFileFolderService flmFileFolderService) {
        this.cmsBoardService = cmsBoardService;
        this.flmFileFolderService = flmFileFolderService;
    }

    @Override
    @Transactional
    public Space create(String name, String owner) {
        String displayName = name.strip();
        CmsBoard.DTO board = createBoard(displayName, owner);
        FlmFileFolder.DTO folder = flmFileFolderService.add(FlmFileFolder.DTO
                .builder()
                .oid(board.getOid())
                .folderName(displayName)
                .folderType(ATTACHMENT)
                .ownerOid(owner)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .insertUser(owner)
                .build());
        // 파일 업무는 같은 이름의 폴더가 있으면 재사용한다. 자료실 간 공유는 금지하므로 게시판까지 롤백한다.
        if (!board.getOid().equals(folder.getOid())) throw new SpaceConflict();
        return new Space(board.getOid(), board.getBoardName(), folder.getOid());
    }

    private CmsBoard.DTO createBoard(String name, String owner) {
        // 루트 폴더는 부모 잠금이 없다. 이름을 URL에 안전한 고정 길이 값으로 바꿔
        // CMS의 (board_type, board_slug) 유일 제약으로 동시 요청을 판정한다.
        String slug = ShaUtil.toSha256Hex(name.getBytes(StandardCharsets.UTF_8));
        try {
            return cmsBoardService.add(CmsBoard.DTO
                    .builder()
                    .boardName(name)
                    .boardType(SPACE)
                    .boardSlug(slug)
                    .ownerUserOid(owner)
                    .itemStatus(CmConst.ItemStatus.ENABLED)
                    .insertUser(owner)
                    .build());
        } catch (CmException exception) {
            if (CmErrorCode.ALREADY_REGISTERED_VALUE.isEqual(exception.getErrorId())
                    && Arrays.equals(exception.getMsgArgs(), new String[] {"boardSlug"})) {
                throw new SpaceConflict(exception);
            }
            throw exception;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Space> find(String oid) {
        CmsBoard.DTO board = cmsBoardService.get(oid);
        if (board == null
                || !SPACE.equals(board.getBoardType())
                || !CmConst.ItemStatus.ENABLED.equals(board.getItemStatus())) {
            return Optional.empty();
        }
        FlmFileFolder.DTO folder = flmFileFolderService.get(oid);
        if (folder == null
                || !ATTACHMENT.equals(folder.getFolderType())
                || !CmConst.ItemStatus.ENABLED.equals(folder.getItemStatus())
                || folder.getOwnerOid() == null
                || !folder.getOwnerOid().equals(board.getOwnerUserOid())) {
            return Optional.empty();
        }
        return Optional.of(new Space(board.getOid(), board.getBoardName(), folder.getOid()));
    }
}
