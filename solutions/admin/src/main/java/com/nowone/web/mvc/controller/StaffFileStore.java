package com.nowone.web.mvc.controller;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.AttachmentLink;
import com.nowone.cms.service.CmsStaffFiles;
import com.nowone.flm.cmm.constant.FlmConst;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmAttachRepository;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.web.mvc.upload.FileDownInfo;
import com.nowone.web.mvc.upload.FileInfo;
import com.nowone.web.mvc.upload.FileUploadInfo;
import com.nowone.web.mvc.upload.FileUploadService;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 단일 첨부 그룹을 업로드 게시판에 예약하고, 글 확정 후에는 같은 글에서만 재사용한다. */
@Service
@Profile("http-upload")
@ConditionalOnClass(name = "com.nowone.cms.service.CmsStaffFiles")
public class StaffFileStore implements CmsStaffFiles.Storage, StaffFileTransfer {
    private final FlmAttachRepository flmAttachRepository;
    private final FlmAttachService flmAttachService;
    private final AttachmentLink attachmentLink;
    private final FileUploadService fileUploadService;

    public StaffFileStore(
            FlmAttachRepository flmAttachRepository,
            FlmAttachService flmAttachService,
            AttachmentLink attachmentLink,
            FileUploadService fileUploadService) {
        this.flmAttachRepository = flmAttachRepository;
        this.flmAttachService = flmAttachService;
        this.attachmentLink = attachmentLink;
        this.fileUploadService = fileUploadService;
    }

    @Override
    @Transactional
    public FileInfo upload(FileUploadInfo uploadInfo, String board) {
        FileInfo saved = fileUploadService.uploadAttach(uploadInfo);
        FlmAttach.DTO group = flmAttachRepository.get(saved.fileOid());
        if (group == null || !"TEMP".equals(group.getBizType()) || !"DISABLED".equals(group.getItemStatus()))
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        flmAttachRepository.edit(
                group.toBuilder().bizOid(FlmConst.STAFF_UPLOAD).bizTitle(board).build());
        return saved;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void confirm(String board, String oid, String fileOid, String author) {
        FlmAttach.DTO group = flmAttachRepository.getForUpdate(fileOid);
        if (group == null || !author.equals(group.getInsertUser()) || !board.equals(group.getBizTitle()))
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        if ("TEMP".equals(group.getBizType())
                && "DISABLED".equals(group.getItemStatus())
                && FlmConst.STAFF_UPLOAD.equals(group.getBizOid())) {
            attachmentLink.confirm(fileOid, FlmConst.STAFF_POST, oid, author);
        } else if (!bound(group, board, oid)) throw new CmException(CmErrorCode.ACCESS_DENIED);
        if (file(board, oid, fileOid) == null) throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    @Override
    public CmsStaffFiles.Info info(String board, String oid, String fileOid) {
        FileDownInfo download = file(board, oid, fileOid);
        return download == null ? null : new CmsStaffFiles.Info(fileOid, download.fileName());
    }

    private boolean bound(FlmAttach.DTO group, String board, String oid) {
        return group != null
                && FlmConst.STAFF_POST.equals(group.getBizType())
                && "ENABLED".equals(group.getItemStatus())
                && board.equals(group.getBizTitle())
                && oid.equals(group.getBizOid());
    }

    @Override
    public FileDownInfo file(String board, String oid, String fileOid) {
        FlmAttach.DTO group = flmAttachService.get(fileOid);
        if (!bound(group, board, oid)) return null;
        List<FlmFileItem.DTO> items = flmAttachService.activeItems(fileOid);
        if (items.size() != 1) return null;
        FlmFileItem.DTO item = items.getFirst();
        if (!fileOid.equals(item.getFileOid())
                || group.getInsertUser() == null
                || !group.getInsertUser().equals(item.getInsertUser())
                || !FlmConst.UploadStatus.READY.equals(item.getUploadStatus())) return null;
        try {
            FlmConst.ScanStatus.forUpload(item.getScanStatus());
            return fileUploadService.getAttachDownInfo(item.getOid());
        } catch (IllegalArgumentException blocked) {
            return null;
        }
    }
}
