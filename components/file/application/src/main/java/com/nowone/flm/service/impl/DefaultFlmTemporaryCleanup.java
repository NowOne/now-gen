package com.nowone.flm.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.util.DateUtil;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmAttachRepository;
import com.nowone.flm.persistence.FlmFileItemRepository;
import com.nowone.flm.service.FlmArtifactRemoval;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.flm.service.FlmTemporaryCleanup;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** 임시 첨부의 논리 삭제를 먼저 커밋하고 물리 정리가 끝난 항목에만 완료 시각을 남긴다. */
@Service
@Profile("attachment-cleanup")
public class DefaultFlmTemporaryCleanup implements FlmTemporaryCleanup {
    private static final System.Logger LOG = System.getLogger(DefaultFlmTemporaryCleanup.class.getName());

    private final java.util.List<com.nowone.flm.service.AttachmentHold> holds;

    private final FlmAttachRepository groups;
    private final FlmFileItemRepository items;
    private final FlmAttachService attachments;
    private final FlmArtifactRemoval removal;
    private final TransactionTemplate tx;

    public DefaultFlmTemporaryCleanup(
            FlmAttachRepository groups,
            FlmFileItemRepository items,
            FlmAttachService attachments,
            FlmArtifactRemoval removal,
            PlatformTransactionManager manager) {
        this(groups, items, attachments, removal, manager, java.util.List.of());
    }

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultFlmTemporaryCleanup(
            FlmAttachRepository groups,
            FlmFileItemRepository items,
            FlmAttachService attachments,
            FlmArtifactRemoval removal,
            PlatformTransactionManager manager,
            java.util.List<com.nowone.flm.service.AttachmentHold> holds) {
        this.holds = holds;
        this.groups = groups;
        this.items = items;
        this.attachments = attachments;
        this.removal = removal;
        tx = new TransactionTemplate(manager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public int expireBefore(long cutoff, int limit) {
        if (cutoff < 0 || cutoff > DateUtil.currentTime() || limit < 1 || limit > 500) {
            throw new IllegalArgumentException("정리 기간과 건수를 확인하세요.");
        }
        int completed = 0;
        for (FlmFileItem.DTO candidate : items.expiredTemporary(cutoff, limit)) {
            FlmFileItem.DTO item = tx.execute(status -> claim(candidate, cutoff));
            if (item == null) {
                continue;
            }
            try {
                removal.deleteExpired(item);
                tx.executeWithoutResult(status -> items.edit(FlmFileItem.DTO
                        .builder()
                        .oid(item.getOid())
                        .deleteTime(DateUtil.currentTime())
                        .build()));
                completed++;
            } catch (RuntimeException failure) {
                LOG.log(System.Logger.Level.WARNING, "임시 파일 정리 미완료. 다음 실행에서 재시도합니다.");
            }
        }
        return completed;
    }

    private FlmFileItem.DTO claim(FlmFileItem.DTO candidate, long cutoff) {
        FlmAttach.DTO group = groups.getForUpdate(candidate.getFileOid());
        if (group == null
                || !"TEMP".equals(group.getBizType())
                || !CmConst.ItemStatus.DISABLED.equals(group.getItemStatus())) {
            return null;
        }
        if (holds.stream().anyMatch(hold -> hold.retained(group))) return null;
        FlmFileItem.DTO item = items.get(candidate.getOid());
        if (item == null
                || !group.getOid().equals(item.getFileOid())
                || group.getInsertUser() == null
                || !group.getInsertUser().equals(item.getInsertUser())
                || item.getInsertTime() == null
                || item.getInsertTime() > cutoff
                || item.getDeleteTime() != null && item.getDeleteTime() > 0) {
            return null;
        }
        if (CmConst.ItemStatus.ENABLED.equals(item.getItemStatus())) {
            item = attachments.removeItem(
                    item.toBuilder().updateUser(item.getInsertUser()).build());
        }
        return item != null && CmConst.ItemStatus.DISABLED.equals(item.getItemStatus()) ? item : null;
    }
}
