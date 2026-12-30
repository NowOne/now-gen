/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:17:47
 */

package com.nowone.share.service;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.service.CmService;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.cmm.dto.ShareSetting;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Interface
 * @Resource(name="${bean.share.config.service:defaultShareConfigService}")
 */
public interface ShareConfigService extends CmService<ShareConfig.DTO, String> {

    /** 모듈이 공개한 운영 설정의 기본값과 서버 시작 설정을 조회한다. */
    default Map<String, ShareSetting> definitions() {
        return Map.of();
    }

    /** 회사에서 정의한 변경분만 읽고 키 중복을 확인한다. */
    default List<ShareSetting> currentSettings(Map<String, String> client, Map<String, String> audience) {
        Map<String, String> values = new LinkedHashMap<>();
        SearchParam search = SearchParam.builder()
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();
        for (ShareConfig.DTO row : list(search)) {
            if (row.isUse()
                    && definitions().containsKey(row.getConfigId())
                    && values.put(row.getConfigId(), row.getConfigValue()) != null) {
                throw new IllegalStateException("중복 설정 키");
            }
        }
        return resolveSettings(values, client, audience);
    }

    /** 현재 회사의 변경분과 호출자가 확인한 Client 및 역할·사용자 유형별 제한을 순서대로 적용한다. */
    default List<ShareSetting> resolveSettings(
            Map<String, String> company, Map<String, String> client, Map<String, String> audience) {
        return definitions().values().stream()
                .map(setting -> setting.resolve(company, client, audience))
                .toList();
    }
}
