package com.nowone.cm.action.support;

import com.nowone.cm.action.CmAction;
import com.nowone.cm.action.CmDataMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * 화면(로그)에 데이터를 출력하는 액션입니다.
 *
 * <p><b>테스트 전용(Test-only) — 운영 사용 금지:</b> 실제 후처리 로직이 없는 검증/스텁 용도로만
 * 사용하며, 운영 환경의 후처리 구현체로 사용하지 않습니다.</p>
 */
@Slf4j
public class ConsoleCmAction implements CmAction<CmDataMap, CmDataMap> {

    @Override
    public CmDataMap perform(CmDataMap param) {
        Map<String, Object> dataMap = param.getDataMap();

        log.info("data size:{}", dataMap.size());

        return param;
    }
}
