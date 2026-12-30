package com.nowone.share.service.event;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.share.cmm.constant.ShareConst.CacheKey;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.cmm.dto.ShareIpFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** 쓰기 요청이 반환되기 전에 같은 JVM의 조회 캐시를 비우도록 커밋 후 동기 실행한다. */
@Component
public class ShareModelCacheListener {

    private static final Logger log = LoggerFactory.getLogger(ShareModelCacheListener.class);
    private final CmCache<Object> cmObjectCache;

    public ShareModelCacheListener(@Qualifier("cmObjectCache") CmCache<Object> cmObjectCache) {
        this.cmObjectCache = cmObjectCache;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onConfig(ShareConfig.Event event) {
        evict(ShareConfig.Event.TYPE, CacheKey.configMap(ShareModelEvents.compOid(event)));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCode(ShareCode.Event event) {
        String compOid = ShareModelEvents.compOid(event);
        String before =
                event.getBeforeDTO() == null ? null : event.getBeforeDTO().getCodeType();
        String current = event.getDto() == null ? null : event.getDto().getCodeType();
        if (before != null && !before.equals(current)) {
            evict(ShareCode.Event.TYPE, CacheKey.shareCode(compOid, before));
        }
        if (current != null) {
            evict(ShareCode.Event.TYPE, CacheKey.shareCode(compOid, current));
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onIpFilter(ShareIpFilter.Event event) {
        if (isCommon(event.getBeforeDTO()) || isCommon(event.getDto())) {
            evict(ShareIpFilter.Event.TYPE, CacheKey.commonIp(ShareModelEvents.compOid(event)));
        }
    }

    private static boolean isCommon(ShareIpFilter.DTO dto) {
        return dto != null && CmConst.IpGroupType.COMMON.equals(dto.getEntityType());
    }

    private void evict(String target, String key) {
        try {
            cmObjectCache.remove(key);
            // 기본 캐시는 제거 예외를 내부에서 처리한다. 동시 재적재와 구별할 수 없어 실패로 단정하지 않는다.
            if (cmObjectCache.keys().contains(key)) {
                log.warn("공유 모델 캐시 무효화 확인 필요 target={}", target);
            }
        } catch (RuntimeException failure) {
            // 다른 키의 무효화는 계속한다. 키와 예외 메시지에는 회사 식별자가 포함될 수 있다.
            log.warn(
                    "공유 모델 캐시 무효화 실패 target={} exception={}",
                    target,
                    failure.getClass().getName());
        }
    }
}
