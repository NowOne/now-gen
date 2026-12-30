package com.nowone.share.graphql.service;

import com.nowone.share.cmm.dto.ShareSetting;
import java.util.List;

/** 관리 화면에 허용된 모듈 설정과 출처만 전달한다. */
@FunctionalInterface
public interface ShareSettingsGqlService {
    /** 현재 회사의 정책으로 계산된 설정값과 그 출처를 함께 반환한다. */
    List<ShareSetting> definitions();
}
