package com.nowone.cm.sns.service;

/** 인증 요청에 사용할 등록된 SNS 서비스만 조회한다. */
@FunctionalInterface
public interface SnsServiceResolver {
    OauthSnsAuthService get(String name);
}
