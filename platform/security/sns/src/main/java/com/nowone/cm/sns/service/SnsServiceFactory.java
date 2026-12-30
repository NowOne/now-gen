package com.nowone.cm.sns.service;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SnsServiceFactory implements SnsServiceResolver {

    private Map<String, OauthSnsAuthService> serviceMap = new ConcurrentHashMap<>();

    /** 초기화 시점에만 호출 */
    public void put(OauthSnsAuthService snsAuthService) {
        serviceMap.put(snsAuthService.getSnsSite(), snsAuthService);
    }

    @Override
    public OauthSnsAuthService get(String name) {
        OauthSnsAuthService service = serviceMap.get(name);
        if (service == null) {
            log.error("Unsupported SNS site: {}", name);
            throw CmException.builder()
                    .errorCode(CmErrorCode.SNS_SITE_NOT_SUPPORTED)
                    .msgArgs(new String[] {name})
                    .build();
        }
        return service;
    }

    public List<String> getInfo() {
        return List.copyOf(serviceMap.keySet());
    }
}
