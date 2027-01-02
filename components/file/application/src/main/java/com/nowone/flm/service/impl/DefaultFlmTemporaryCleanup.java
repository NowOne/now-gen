package com.nowone.flm.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.retention.RetentionPolicy;
import com.nowone.cm.util.DateUtil;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmAttachRepository;
import com.nowone.flm.persistence.FlmFileItemRepository;
import com.nowone.flm.service.AttachmentDestruction;
import com.nowone.flm.service.AttachmentDestruction.Decision;
import com.nowone.flm.service.FlmArtifactRemoval;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.flm.service.FlmTemporaryCleanup;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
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

    private final AttachmentDestruction policy;

    public DefaultFlmTemporaryCleanup(
            FlmAttachRepository groups,
            FlmFileItemRepository items,
            FlmAttachService attachments,
            FlmArtifactRemoval removal,
            PlatformTransactionManager manager,
            java.util.List<com.nowone.flm.service.AttachmentHold> holds) {
        this(groups, items, attachments, removal, manager, holds, List.of());
    }

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultFlmTemporaryCleanup(
            FlmAttachRepository groups,
            FlmFileItemRepository items,
            FlmAttachService attachments,
            FlmArtifactRemoval removal,
            PlatformTransactionManager manager,
            List<com.nowone.flm.service.AttachmentHold> holds,
            List<AttachmentDestruction> policies) {
        if (policies.size() > 1) throw new IllegalArgumentException("파기 정책은 한 개만 설치합니다");
        this.policy = policies.isEmpty() ? null : policies.getFirst();
        this.holds = holds;
        this.groups = groups;
        this.items = items;
        this.attachments = attachments;
        this.removal = removal;
        tx = new TransactionTemplate(manager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RetentionPolicy.Target> previewRetention(RetentionPolicy policy, long at, int limit) {
        long cutoff = policy.cutoff("FlmFileItem", at);
        if (limit < 1 || limit > 500) throw new IllegalArgumentException("모의 실행 건수를 확인하세요.");
        if (cutoff <= 0) return List.of();
        List<RetentionPolicy.Target> targets = new ArrayList<>();
        // 기존 후보 조회의 임시 그룹·파일 소유자와 업로드 조건을 재사용하되 잠금·삭제 단계에는 진입하지 않는다.
        for (FlmFileItem.DTO item : items.expiredTemporary(cutoff, limit)) {
            FlmAttach.DTO group = groups.get(item.getFileOid());
            if (group == null
                    || !"TEMP".equals(group.getBizType())
                    || !CmConst.ItemStatus.DISABLED.equals(group.getItemStatus())
                    || group.getInsertUser() == null
                    || !group.getInsertUser().equals(item.getInsertUser())
                    || holds.stream().anyMatch(hold -> hold.retained(group))) continue;
            policy.preview("FlmFileItem", item.getOid(), item.getInsertTime(), at)
                    .ifPresent(targets::add);
        }
        return List.copyOf(targets);
    }

    @Override
    public int expireBefore(long cutoff, int limit) {
        if (cutoff < 0 || cutoff > DateUtil.currentTime() || limit < 1 || limit > 500) {
            throw new IllegalArgumentException("정리 기간과 건수를 확인하세요.");
        }
        int completed = 0;
        for (FlmFileItem.DTO candidate : items.expiredTemporary(cutoff, limit)) {
            Decision preview = decision(candidate);
            if (!eligible(preview, candidate)) continue;
            Claim result = tx.execute(status -> {
                FlmFileItem.DTO claimed = claim(candidate, cutoff);
                if (claimed == null) return null;
                Decision execution = decision(claimed);
                // 승인 철회 시 선점으로 변경한 파일 행과 상위 첨부의 집계를 함께 복원한다.
                if (execution != null
                        && !execution.permits(claimed.getOid(), claimed.getInsertTime(), DateUtil.currentTime())) {
                    status.setRollbackOnly();
                    return new Claim(null, execution);
                }
                return new Claim(claimed, execution);
            });
            if (result == null) continue;
            FlmFileItem.DTO item = result.item();
            Decision execution = result.decision();
            if (item == null) {
                audit(execution, "BLOCKED");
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
                audit(execution, "DESTROYED");
            } catch (RuntimeException failure) {
                audit(execution, "FAILED");
                LOG.log(System.Logger.Level.WARNING, "임시 파일 정리 미완료. 다음 실행에서 재시도합니다.");
            }
        }
        return completed;
    }

    private record Claim(FlmFileItem.DTO item, Decision decision) {}

    private Decision decision(FlmFileItem.DTO item) {
        if (policy == null) return null;
        Decision result = java.util.Objects.requireNonNull(policy.current(item.getOid()));
        result.retention().cutoff("FlmFileItem", DateUtil.currentTime());
        return result;
    }

    private boolean eligible(Decision decision, FlmFileItem.DTO item) {
        if (policy == null || decision.permits(item.getOid(), item.getInsertTime(), DateUtil.currentTime()))
            return true;
        audit(decision, "BLOCKED");
        return false;
    }

    private void audit(Decision decision, String result) {
        if (policy != null) policy.audit(decision, result);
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
        if (!eligible(decision(item), item)) return null;
        if (CmConst.ItemStatus.ENABLED.equals(item.getItemStatus())) {
            item = attachments.removeItem(
                    item.toBuilder().updateUser(item.getInsertUser()).build());
        }
        return item != null && CmConst.ItemStatus.DISABLED.equals(item.getItemStatus()) ? item : null;
    }
}
