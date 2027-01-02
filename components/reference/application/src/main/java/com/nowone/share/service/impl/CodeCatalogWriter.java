package com.nowone.share.service.impl;

/** 배포 권한을 확인한 트랜잭션 안에서 설치된 정의만 반영한다. */
interface CodeCatalogWriter {
    int applyCatalog(String actor);
}
