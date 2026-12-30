package com.nowone.common.inter;

/**
 * 회사 DB Schema 정보
 *
 */
public interface SchemaInterService {
    String get(String compOid, String defaultValue);
}
