package com.nowone.share.service.event;

import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.cmm.dto.ShareIpFilter;
import java.util.Map;

/** 커밋 시점에 요청 범위가 끝나더라도 변경 시점의 회사 키를 사용한다. */
public final class ShareModelEvents {

    private static final String COMP_OID = "compOid";
    private static final String CACHE_ONLY = "cacheOnly";

    private ShareModelEvents() {}

    public static ShareConfig.Event config(String action, ShareConfig.DTO saved) {
        // 캐시 변경 통지에는 설정값이나 설명을 복사하지 않는다.
        ShareConfig.DTO target = ShareConfig.DTO.builder().oid(saved.getOid()).build();
        return new ShareConfig.Event(action, target, null, params());
    }

    public static ShareCode.Event code(String action, ShareCode.DTO saved, ShareCode.DTO before) {
        return new ShareCode.Event(action, saved, before, params());
    }

    public static ShareIpFilter.Event ipFilter(String action, ShareIpFilter.DTO saved, ShareIpFilter.DTO before) {
        return new ShareIpFilter.Event(action, saved, before, params());
    }

    private static Map<String, Object> params() {
        String compOid = CmScopedHelper.ctxOrSystem().getCompOid();
        return compOid == null ? Map.of(CACHE_ONLY, true) : Map.of(CACHE_ONLY, true, COMP_OID, compOid);
    }

    static boolean isCacheOnly(AbstractEvent<?> event) {
        return event.getParams() != null
                && Boolean.TRUE.equals(event.getParams().get(CACHE_ONLY));
    }

    static String compOid(AbstractEvent<?> event) {
        Object value = event.getParams() == null ? null : event.getParams().get(COMP_OID);
        return value instanceof String oid ? oid : null;
    }
}
