package com.nowone.corp.inter;

import com.nowone.corp.cmm.dto.CorpCompany;
import java.util.Map;

/**
 * 회사와 관려된 정보 Interface Service
 *
 */
public interface CorpModelInterService {
    CorpCompany.DTO getCompany(String compOid);

    Map<String, String> getSchemaMap();

    /** 활성 스키마가 전혀 없을 때만 null을 반환한다. 다중 구성의 누락·무효 매핑은 거부한다. */
    String getSchema(String compOid);
}
