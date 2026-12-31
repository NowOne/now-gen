package com.nowone.web.mvc.controller;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.AttachmentReadAccess;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.constant.FlmConst;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileFolder;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.flm.service.FlmFileFolderService;
import com.nowone.flm.service.FlmFileService;
import com.nowone.web.mvc.upload.FileAccessChecker;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

/** 관리자 파일 작업의 메뉴 권한과 대상 소유권을 확인한다. */
@Component
public class AdminFileAccessChecker implements FileAccessChecker, FileBrowseAccess {
    private static final Pattern TEMPORARY_ID = Pattern.compile("[A-Za-z0-9_-]{1,50}");
    private static final String FILE_MANAGER = "/adm/flm-file-manager";
    private static final String ATTACHMENTS = "/adm/flm-attach";
    private static final Logger logger = LoggerFactory.getLogger(AdminFileAccessChecker.class);

    private final LoggedInfoService loggedInfoService;
    private final CmAccessChecker cmAccessChecker;
    private final FlmFileService flmFileService;
    private final FlmFileFolderService flmFileFolderService;
    private final FlmAttachService flmAttachService;

    private final List<AttachmentReadAccess> attachmentReaders;

    public AdminFileAccessChecker(
            LoggedInfoService loggedInfoService,
            @Qualifier("cmAccessChecker") CmAccessChecker cmAccessChecker,
            FlmFileService flmFileService,
            FlmFileFolderService flmFileFolderService,
            FlmAttachService flmAttachService) {
        this(loggedInfoService, cmAccessChecker, flmFileService, flmFileFolderService, flmAttachService, List.of());
    }

    @Autowired
    public AdminFileAccessChecker(
            LoggedInfoService loggedInfoService,
            @Qualifier("cmAccessChecker") CmAccessChecker cmAccessChecker,
            FlmFileService flmFileService,
            FlmFileFolderService flmFileFolderService,
            FlmAttachService flmAttachService,
            List<AttachmentReadAccess> attachmentReaders) {
        this.attachmentReaders = List.copyOf(attachmentReaders);
        this.loggedInfoService = loggedInfoService;
        this.cmAccessChecker = cmAccessChecker;
        this.flmFileService = flmFileService;
        this.flmFileFolderService = flmFileFolderService;
        this.flmAttachService = flmAttachService;
    }

    @Override
    public CmUserInfo requireFileManager() {
        return require(FILE_MANAGER, user -> true);
    }

    @Override
    public void requireFolder(String folderOid) {
        require(FILE_MANAGER, user -> ownsFolder(user, folderOid));
    }

    @Override
    public void requireFile(String fileOid) {
        require(FILE_MANAGER, user -> ownsFile(user, fileOid, null));
    }

    /** 공통 컨트롤러가 전달한 작업과 대상에 기존 관리자 메뉴 및 소유권 검사를 적용한다. */
    @Override
    public boolean check(String name, Map<String, Object> params) {
        if (name == null || params == null) {
            throw forbidden();
        }
        String fileOid = (String) params.get("fileOid");
        switch (name) {
            case uploadType -> requireUpload((String) params.get("folderOid"), fileOid);
            case downloadType -> requireFile((String) params.get("fileId"));
            case attachType -> require(ATTACHMENTS, user -> canStartTemporaryAttachment(user, fileOid));
            case attachDownType -> requireAttachmentRead((String) params.get("fileId"), fileOid);
            case removeType -> requireAttachmentCancel((String) params.get("itemOid"), fileOid);
            default -> throw forbidden();
        }
        return true;
    }

    private void requireUpload(String folderOid, String fileOid) {
        if (fileOid == null) {
            requireFolder(folderOid);
            return;
        }
        require(FILE_MANAGER, user -> ownsFile(user, fileOid, folderOid));
    }

    private void requireAttachmentRead(String itemOid, String fileOid) {
        validateAttachmentIds(itemOid, fileOid);
        require(ATTACHMENTS, user -> {
            FlmFileItem.DTO item = flmAttachService.getItem(itemOid);
            return item != null
                    && CmConst.ItemStatus.ENABLED.equals(item.getItemStatus())
                    && ownsAttachmentItem(user, item, fileOid, true);
        });
    }

    private void requireAttachmentCancel(String itemOid, String fileOid) {
        validateAttachmentIds(itemOid, fileOid);
        require(ATTACHMENTS, user -> {
            FlmFileItem.DTO item = flmAttachService.getItem(itemOid);
            if (item == null) {
                // 업로드 응답이 유실되면 항목 생성 전에 임시 그룹에 취소를 예약할 수 있다.
                return fileOid != null && canStartTemporaryAttachment(user, fileOid);
            }
            return (CmConst.ItemStatus.ENABLED.equals(item.getItemStatus())
                            || CmConst.ItemStatus.DISABLED.equals(item.getItemStatus()))
                    && ownsAttachmentItem(user, item, fileOid, false);
        });
    }

    private CmUserInfo require(String menu, Predicate<CmUserInfo> allows) {
        try {
            CmUserInfo user = loggedInfoService.loginUser();
            if (user != null
                    && StringUtils.hasText(user.getOid())
                    && StringUtils.hasText(user.getCompOid())
                    && cmAccessChecker.check(user.getOid(), menu)
                    && allows.test(user)) {
                return user;
            }
        } catch (RuntimeException failure) {
            // 판정 실패는 허용하지 않으며 예외 메시지에 포함될 수 있는 입력값은 남기지 않는다.
            logger.warn(
                    "File access could not be decided ({})", failure.getClass().getSimpleName());
        }
        throw forbidden();
    }

    private boolean ownsFile(CmUserInfo user, String fileOid, String folderOid) {
        FlmFile.DTO file = StringUtils.hasText(fileOid) ? flmFileService.get(fileOid) : null;
        return file != null
                && CmConst.ItemStatus.ENABLED.equals(file.getItemStatus())
                && (folderOid == null || folderOid.equals(file.getFolderOid()))
                && ownsFolder(user, file.getFolderOid());
    }

    private boolean ownsFolder(CmUserInfo user, String folderOid) {
        if (!StringUtils.hasText(folderOid)) {
            return false;
        }
        FlmFileFolder.DTO folder = flmFileFolderService.get(folderOid);
        return folder != null
                && CmConst.ItemStatus.ENABLED.equals(folder.getItemStatus())
                && user.getOid().equals(folder.getOwnerOid());
    }

    private boolean canStartTemporaryAttachment(CmUserInfo user, String fileOid) {
        if (!validTemporaryId(fileOid) || flmFileService.get(fileOid) != null) {
            return false;
        }
        FlmAttach.DTO attachment = flmAttachService.get(fileOid);
        return attachment == null || ownsTemporaryAttachment(user, attachment);
    }

    private static void validateAttachmentIds(String itemOid, String fileOid) {
        if (!validTemporaryId(itemOid) || (fileOid != null && !validTemporaryId(fileOid))) {
            throw forbidden();
        }
    }

    private boolean ownsAttachmentItem(CmUserInfo user, FlmFileItem.DTO item, String fileOid, boolean reading) {
        if (!user.getOid().equals(item.getInsertUser())
                || !validTemporaryId(item.getFileOid())
                || fileOid != null && !fileOid.equals(item.getFileOid())
                || flmFileService.get(item.getFileOid()) != null) {
            return false;
        }
        return canReadGroup(user, flmAttachService.get(item.getFileOid()), reading);
    }

    @Override
    public List<String> readableAttachmentIds(String groupOid) {
        CmUserInfo user = require(
                ATTACHMENTS,
                who -> validTemporaryId(groupOid)
                        && flmFileService.get(groupOid) == null
                        && canReadGroup(who, flmAttachService.get(groupOid), true));
        return flmAttachService.activeItems(groupOid).stream()
                .map(item -> {
                    if (!groupOid.equals(item.getFileOid())
                            || !user.getOid().equals(item.getInsertUser())
                            || !CmConst.ItemStatus.ENABLED.equals(item.getItemStatus())
                            || !validTemporaryId(item.getOid())) {
                        throw forbidden();
                    }
                    return item.getOid();
                })
                .toList();
    }

    private boolean canReadGroup(CmUserInfo user, FlmAttach.DTO group, boolean reading) {
        if (ownsTemporaryAttachment(user, group)) {
            return true;
        }
        return reading
                && group != null
                && "CMS".equals(group.getBizType())
                && CmConst.ItemStatus.ENABLED.equals(group.getItemStatus())
                && user.getOid().equals(group.getInsertUser())
                && cmAccessChecker.check(user.getOid(), "/adm/cms-content")
                && attachmentReaders.stream()
                        .anyMatch(reader ->
                                reader.mayReadAttachment(group.getBizType(), group.getBizOid(), user.getOid()));
    }

    private static boolean ownsTemporaryAttachment(CmUserInfo user, FlmAttach.DTO attachment) {
        return attachment != null
                && "TEMP".equals(attachment.getBizType())
                && !FlmConst.STAFF_UPLOAD.equals(attachment.getBizOid())
                && CmConst.ItemStatus.DISABLED.equals(attachment.getItemStatus())
                && user.getOid().equals(attachment.getInsertUser());
    }

    private static boolean validTemporaryId(String oid) {
        return oid != null && TEMPORARY_ID.matcher(oid).matches();
    }

    private static ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}
