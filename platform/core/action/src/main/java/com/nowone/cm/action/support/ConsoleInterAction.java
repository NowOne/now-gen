package com.nowone.cm.action.support;

import com.nowone.cm.action.CmDataMap;
import com.nowone.cm.action.InterAction;
import com.nowone.cm.action.InterActionParam;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * 화면(로그)에 데이터를 출력하는 액션입니다.
 *
 * <p><b>테스트 전용(Test-only) — 운영 사용 금지:</b> 실제 후처리 로직이 없는 검증/스텁 용도로만
 * 사용하며, 운영 환경의 후처리 구현체로 사용하지 않습니다.</p>
 */
@Slf4j
public class ConsoleInterAction implements InterAction {

    @Override
    public CmDataMap perform(InterActionParam param) {

        CmDataMap cmDataMap = param.getDataMap();

        Map<String, Object> dataMap = cmDataMap.getDataMap();

        log.info("type:{}, data size:{}", param.getType(), dataMap.size());

        return cmDataMap;
    }
}
