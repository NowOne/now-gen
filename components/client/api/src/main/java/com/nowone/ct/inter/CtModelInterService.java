package com.nowone.ct.inter;

import com.nowone.ct.cmm.dto.CtClient;
import java.util.Map;

/**
 * Client Model Interface
 */
public interface CtModelInterService {
    CtClient.DTO getClient(String clientOid);

    Map<String, String> getUriMap(String clientOid);
}
