/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.graphql.controller;

import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Mono;

// @Slf4j
@Controller("rootGqlController")
public class RootGqlController {

    @QueryMapping
    public Mono<Boolean> isAlive() {
        return Mono.just(true);
    }

    @MutationMapping
    public Mono<Boolean> alive() {
        return Mono.just(true);
    }
}
