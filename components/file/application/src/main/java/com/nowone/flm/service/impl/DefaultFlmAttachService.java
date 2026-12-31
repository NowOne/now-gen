/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-21 14:34:57
 */

package com.nowone.flm.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.AttachmentLink;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.flm.cmm.constant.FlmConst;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmAttachRepository;
import com.nowone.flm.persistence.FlmFileItemRepository;
import com.nowone.flm.service.FlmAttachService;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultFlmAttachService")
public class DefaultFlmAttachService extends AbstractCmService<FlmAttach.DTO, String, FlmAttachRepository>
        implements FlmAttachService, AttachmentLink {

    private final java.util.List<com.nowone.flm.service.AttachmentHold> holds;

    protected final FlmFileItemRepository itemRepository;

    protected final EventPublisher eventPublisher;

    public DefaultFlmAttachService(
            IdGenerator idGenerator,
            FlmAttachRepository flmAttachRepository,
            FlmFileItemRepository itemRepository,
            EventPublisher eventPublisher) {
        this(idGenerator, flmAttachRepository, itemRepository, eventPublisher, java.util.List.of());
    }

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultFlmAttachService(
            IdGenerator idGenerator,
            FlmAttachRepository flmAttachRepository,
            FlmFileItemRepository itemRepository,
            EventPublisher eventPublisher,
            java.util.List<com.nowone.flm.service.AttachmentHold> holds) {
        super(idGenerator, flmAttachRepository);

        this.holds = holds;
        this.itemRepository = itemRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public FlmAttach.DTO add(FlmAttach.DTO dto) {

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        FlmAttach.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new FlmAttach.Event(FlmAttach.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public FlmAttach.DTO edit(FlmAttach.DTO dto) {
        FlmAttach.DTO preDTO = repository.getForUpdate(dto.getOid());
        if (preDTO != null
                && ("TEMP".equals(preDTO.getBizType())
                        || FlmConst.STAFF_POST.equals(preDTO.getBizType())
                        || dto.getBizType() != null && !dto.getBizType().equals(preDTO.getBizType())
                        || dto.getBizOid() != null && !dto.getBizOid().equals(preDTO.getBizOid()))) {
            throw new IllegalArgumentException("업무 연결은 첨부 확정 경로에서만 변경할 수 있습니다.");
        }

        FlmAttach.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        if (eventPublisher != null) {

            eventPublisher.publish(new FlmAttach.Event(FlmAttach.Event.EDIT, savedDTO, preDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public FlmAttach.DTO remove(FlmAttach.DTO dto) {
        FlmAttach.DTO beforeDTO = repository.getForUpdate(dto.getOid());
        if (beforeDTO != null
                && ("CMS".equals(beforeDTO.getBizType())
                        || FlmConst.STAFF_POST.equals(beforeDTO.getBizType())
                        || holds.stream().anyMatch(h -> h.retained(beforeDTO))))
            throw new IllegalArgumentException("글 또는 초안이 사용하는 파일은 삭제할 수 없습니다.");

        if (beforeDTO == null) {
            return null;
        }

        FlmAttach.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new FlmAttach.Event(FlmAttach.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    /**
     * 입력 삭제시 파일 정보 변경
     * @param fileOid
     * @return
     */
    protected FlmAttach.DTO changeCountAndSize(String oid) {
        FlmAttach.DTO fileDTO = repository.get(oid);

        List<FlmFileItem.DTO> itemList = activeItems(oid);

        int totalCount = itemList.size();
        long totalFileSize = 0L;

        for (FlmFileItem.DTO dto : itemList) {
            totalFileSize += dto.getFileSize();
        }

        FlmAttach.DTO newFileDTO = fileDTO.toBuilder()
                .fileCount(totalCount)
                .fileSize(totalFileSize)
                .build();

        return repository.edit(newFileDTO);
    }

    @Override
    @Transactional
    public FlmFileItem.DTO saveItem(FlmFileItem.DTO itemDTO) {
        String fileOid = itemDTO.getFileOid();
        boolean cancellation = CmConst.ItemStatus.DISABLED.equals(itemDTO.getItemStatus())
                && FlmConst.UploadStatus.FAILED.equals(itemDTO.getUploadStatus());
        String scanStatus =
                cancellation ? FlmConst.ScanStatus.SKIPPED : FlmConst.ScanStatus.forUpload(itemDTO.getScanStatus());
        boolean suppliedItemId = !StringCheck.isEmpty(itemDTO.getOid());

        if (cancellation
                && (!suppliedItemId || StringCheck.isEmpty(fileOid) || StringCheck.isEmpty(itemDTO.getInsertUser()))) {
            throw new IllegalArgumentException("임시 취소 식별자가 필요합니다.");
        }
        FlmAttach.DTO savedAttachDTO = StringCheck.isEmpty(fileOid) ? null : repository.getForUpdate(fileOid);
        if (savedAttachDTO != null
                && (FlmConst.STAFF_UPLOAD.equals(savedAttachDTO.getBizOid())
                        || !ownsTemporaryAttachment(savedAttachDTO, itemDTO.getInsertUser()))) {
            throw new IllegalArgumentException("소유한 임시 첨부만 변경할 수 있습니다.");
        }
        if (suppliedItemId) {
            FlmFileItem.DTO previous = itemRepository.get(itemDTO.getOid());
            if (previous != null) {
                boolean sameOwner = Objects.equals(previous.getFileOid(), fileOid)
                        && !StringCheck.isEmpty(itemDTO.getInsertUser())
                        && itemDTO.getInsertUser().equals(previous.getInsertUser())
                        && ownsTemporaryAttachment(savedAttachDTO, itemDTO.getInsertUser());
                if (sameOwner && cancellation) {
                    if (CmConst.ItemStatus.DISABLED.equals(previous.getItemStatus())) {
                        return previous;
                    }
                    if (CmConst.ItemStatus.ENABLED.equals(previous.getItemStatus())) {
                        return removeItem(previous.toBuilder()
                                .updateUser(itemDTO.getInsertUser())
                                .build());
                    }
                }
                if (sameOwner
                        && !cancellation
                        && !StringCheck.isEmpty(itemDTO.getFileHash())
                        && itemDTO.getFileHash().equals(previous.getFileHash())
                        && CmConst.ItemStatus.ENABLED.equals(previous.getItemStatus())) {
                    return previous;
                }
                if (sameOwner && !cancellation && CmConst.ItemStatus.DISABLED.equals(previous.getItemStatus())) {
                    throw CmException.builder()
                            .errorId("TEMPORARY_UPLOAD_CANCELLED")
                            .statusCode(409)
                            .message("취소된 임시 첨부는 다시 업로드할 수 없습니다.")
                            .build();
                }
                throw new IllegalArgumentException("이미 사용된 임시 파일 식별자입니다.");
            }
        }

        if (StringCheck.isEmpty(fileOid)) {
            fileOid = newOid();
        }

        boolean isFirst = false;
        if (savedAttachDTO == null) {
            // 확정 전 임시 첨부 그룹. 선행 취소는 활성 파일 수와 크기를 증가시키지 않는다.
            FlmAttach.DTO fileDTO = FlmAttach.DTO
                    .builder()
                    .oid(fileOid)
                    .compOid(itemDTO.getCompOid())
                    .insertUser(itemDTO.getInsertUser())
                    .updateUser(itemDTO.getUpdateUser())
                    .bizType("TEMP")
                    .bizOid(newOid())
                    .bizTitle(itemDTO.getItemName())
                    .fileCount(cancellation ? 0 : 1)
                    .fileSize(cancellation ? 0L : itemDTO.getFileSize())
                    .itemStatus(CmConst.ItemStatus.DISABLED)
                    .build();
            savedAttachDTO = repository.add(fileDTO);
            isFirst = true;
        }

        FlmFileItem.DTO.DTOBuilder<?, ?> builder = itemDTO.toBuilder()
                .fileOid(fileOid)
                .storageType(FlmConst.StorageType.LOCAL)
                .uploadStatus(cancellation ? FlmConst.UploadStatus.FAILED : FlmConst.UploadStatus.READY)
                .scanStatus(scanStatus);
        if (!suppliedItemId) {
            builder.oid(newOid());
        }

        FlmFileItem.DTO savedItemDTO = itemRepository.add(builder.build());
        if (!isFirst) {
            changeCountAndSize(fileOid);
        }
        return savedItemDTO;
    }

    private static boolean ownsTemporaryAttachment(FlmAttach.DTO attachment, String owner) {
        return attachment != null
                && "TEMP".equals(attachment.getBizType())
                && CmConst.ItemStatus.DISABLED.equals(attachment.getItemStatus())
                && !StringCheck.isEmpty(owner)
                && owner.equals(attachment.getInsertUser());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FlmFileItem.DTO> activeItems(String groupOid) {
        if (StringCheck.isEmpty(groupOid, true)) throw new IllegalArgumentException("첨부 그룹이 필요합니다.");
        return itemRepository.list(SearchParam.builder()
                .isAll(true)
                .addColumn("fileOid", groupOid)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build());
    }

    /** 취소와 같은 그룹 잠금을 획득하고 살아 있는 업로드가 있을 때만 업무에 연결한다. */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void confirm(String attachmentOid, String businessType, String businessOid, String actorOid) {
        FlmAttach.DTO group = StringCheck.isEmpty(attachmentOid, true) ? null : repository.getForUpdate(attachmentOid);
        if (group == null
                || StringCheck.isEmpty(businessOid, true)
                || StringCheck.isEmpty(businessType, true)
                || "TEMP".equals(businessType)
                || !ownsTemporaryAttachment(group, actorOid)
                || FlmConst.STAFF_UPLOAD.equals(group.getBizOid()) != FlmConst.STAFF_POST.equals(businessType)) {
            throw new IllegalArgumentException("확정할 수 없는 임시 첨부입니다.");
        }
        List<FlmFileItem.DTO> active = activeItems(attachmentOid);
        long size = 0L;
        if (active.isEmpty()) {
            throw new IllegalArgumentException("확정할 파일이 없습니다.");
        }
        for (FlmFileItem.DTO item : active) {
            if (!actorOid.equals(item.getInsertUser()) || !FlmConst.UploadStatus.READY.equals(item.getUploadStatus())) {
                throw new IllegalArgumentException("작성자의 업로드 완료 파일만 확정할 수 있습니다.");
            }
            FlmConst.ScanStatus.forUpload(item.getScanStatus());
            size = Math.addExact(size, item.getFileSize());
        }
        repository.edit(FlmAttach.DTO
                .builder()
                .oid(attachmentOid)
                .bizType(businessType)
                .bizOid(businessOid)
                .fileSize(size)
                .fileCount(active.size())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .updateUser(actorOid)
                .build());
    }

    @Override
    @Transactional
    public FlmFileItem.DTO removeItem(FlmFileItem.DTO dto) {
        if (StringCheck.isEmpty(dto.getFileOid(), true)
                || !ownsTemporaryAttachment(repository.getForUpdate(dto.getFileOid()), dto.getUpdateUser())) {
            throw new IllegalArgumentException("소유한 임시 첨부만 취소할 수 있습니다.");
        }
        FlmAttach.DTO group = repository.getForUpdate(dto.getFileOid());
        if (holds.stream().anyMatch(h -> h.retained(group)))
            throw new IllegalArgumentException("초안이 사용하는 파일은 삭제할 수 없습니다.");
        FlmFileItem.DTO current = itemRepository.get(dto.getOid());
        if (current == null
                || !dto.getFileOid().equals(current.getFileOid())
                || !dto.getUpdateUser().equals(current.getInsertUser())) {
            throw new IllegalArgumentException("첨부 그룹 또는 파일 소유자가 다릅니다.");
        }
        FlmFileItem.DTO removed = itemRepository.remove(dto);
        if (removed != null) {
            changeCountAndSize(dto.getFileOid());
        }
        return removed;
    }

    @Override
    public FlmFileItem.DTO getItem(String itemOid) {

        return itemRepository.get(itemOid);
    }
}
