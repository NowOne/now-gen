package com.nowone.cms.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;

/** Spring Boot 솔루션에서 CMS 전체 스캔 없이 게시판과 접근 권한 구현을 실행 의존성으로 조립한다. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ImportAutoConfiguration
public @interface EnableCmsBoards {}
