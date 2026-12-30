package com.nowone.hr.service.event;

import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.service.HrGroupService;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.Objects;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 부서 메타 변경 후 캐시 삭제와 이력 기록을 처리한다.
 */
public class HrGroupMetaEventListener extends AbstractEventListener<HrGroupMeta.Event> {

    private static final Logger log = LoggerFactory.getLogger(HrGroupMetaEventListener.class);

    protected final HrGroupService hrGroupService;

    protected final CmSolidCache<String> stringSolidCache;

    protected final ShareEventHistoryInterService eventHistoryService;

    public HrGroupMetaEventListener(
            HrGroupService hrGroupService,
            CmSolidCache<String> stringSolidCache,
            ShareEventHistoryInterService eventHistoryService) {
        this.hrGroupService = hrGroupService;
        this.stringSolidCache = stringSolidCache;
        this.eventHistoryService = eventHistoryService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(HrGroupMeta.Event event) {
        super.on(Objects.requireNonNull(event));
    }

    /** 메타가 이동하면 이전과 새 그룹을 모두 확인하되 같은 그룹이나 목록 키는 한 번만 처리한다. */
    protected void removeCache(String compOid, HrGroupMeta.DTO... metadata) {
        if (compOid == null || compOid.isBlank()) {
            return;
        }
        Stream.of(metadata)
                .filter(Objects::nonNull)
                .map(HrGroupMeta.DTO::getGroupOid)
                .filter(Objects::nonNull)
                .distinct()
                .map(hrGroupService::get)
                .filter(Objects::nonNull)
                .map(group -> HrConst.CacheKey.groupList(group.getGroupType(), compOid))
                .filter(Objects::nonNull)
                .distinct()
                .forEach(stringSolidCache::remove);
    }

    protected void addEventHistory(HrGroupMeta.Event event) {
        HrMetaHistory.add(eventHistoryService, event, log);
    }

    @Override
    protected void onAdded(HrGroupMeta.Event event) {
        removeCache(HrConst.CacheKey.eventCompany(event.getParams()), event.getDto());
        addEventHistory(event);
    }

    @Override
    protected void onEdited(HrGroupMeta.Event event) {
        handleGroupChange(event);
    }

    @Override
    protected void onRemoved(HrGroupMeta.Event event) {
        handleGroupChange(event);
    }

    /** 변경과 삭제에서 이전 대상까지 무효화하되 이력에는 원래 이벤트 종류를 남긴다. */
    private void handleGroupChange(HrGroupMeta.Event event) {
        removeCache(HrConst.CacheKey.eventCompany(event.getParams()), event.getBeforeDTO(), event.getDto());
        addEventHistory(event);
    }
}
