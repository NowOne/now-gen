---
type: Requirements
title: "공통 업무 도메인 요구"
description: "공통 업무 도메인의 제품 범위와 공유 기능, 이관 시점의 수락 조건을 정리한다."
tags: [요구사항, 공통업무, 도메인]
---
# 공통 업무 · 도메인 요구

[요구 색인](README.md) · [구현 패턴](../design/patterns.md) · [검증](../review/checks.md)

`now-share` · 이관 시점의 범위와 검증 조건이다. 설계안·보류·과거 판정은 현행 구현의 증거로 사용하지 않는다.

## 제품 범위

### 포함 범위 (In-Scope)

이번 범위는 `now-share` 도메인의 표준 MSA 14모듈 셋과 9종 공유 엔티티, 그리고 이를 외부에 노출하는 6종 InterService 제공에 집중한다.

- **공통 자원 (설정 / 코드 / 그룹)**
  - `ShareConfig`: 회사/전사 공통 설정 CRUD + 캐시 evict
  - `ShareCode`: 코드 등록/수정/삭제 + 회사별 일괄 조회 + 캐시 evict
  - `ShareGroup`: 트리형 그룹 CRUD + 경로/사용여부 변경 이벤트

- **보안 자원 (서버 키 / 인증 코드 / IP 필터)**
  - `ShareServerKey`: 비대칭 키(서명/암호화) 조회 + 회전
  - `ShareAuthCode`: 인증 후속처리 코드 등록/조회
  - ShareIpFilter: 공통 IP + 엔티티별 IP 조회

- **캐시 자원**
  - ShareSolidCache: L1/L2/DB 하이브리드 캐시 (`get`/`put`/`evict`/`removeByGroup`)
  - `ShareDbCache`: 영속 캐시(`get`/`set`/`remove` + 그룹 단위)

- **변경 이력 자원**
  - `ShareHistory`: 변경 이력 기록과 복원 요청. 현재 구현은 롤백 지원 대상 참조
  - 도입을 검토하는 복원 대상: `ShareConfig`, `ShareCode`
  - 설계 범위 밖의 복원 대상: `ShareServerKey`, `ShareAuthCode`, `ShareGroup`, ShareIpFilter, ShareSolidCache, `ShareDbCache`, `ShareHistory`

- **외부 노출 인터페이스 (InterService 6종)**
  - ShareModelInterService / ShareAuthCodeInterService / ShareServerKeyInterService
  - SharePersistCacheInterService / ShareSolidCacheInterService / ShareEventHistoryInterService

- **GraphQL API (도메인 표준)**
  - 엔티티별 `get/list/listWithPage/count/countAll` Query
  - 엔티티별 `add/edit/remove` Mutation
  - 관리자 서버의 공유 스키마에서 엔티티별 조회·변경 필드를 정의한다.

- **표준 MSA 14모듈**
  - now-share-cmm / now-share-service / now-share-service-default
  - now-share-inter / now-share-inter-default
  - now-share-persistence / now-share-persistence-jpa / now-share-persistence-rest / now-share-persistence-rest-controller
  - now-share-graphql-service / now-share-graphql-service-default / now-share-graphql-service-default-controller
  - now-share-webmvc / now-share-webmvc-server

### 제외 범위 (Out-of-Scope)

- 도메인별 개별 비즈니스 로직 — 각 도메인 책임 영역이므로 `now-share`에서 구현하지 않는다.
- 인증/세션/토큰 발급 자체 — `now-login` 책임.
- 회사/법인/사용자/부서/HR 원천 데이터 — `now-corp`/`now-hr` 책임.
- UI/화면 템플릿 — now-cm-webui 공통 템플릿과 도메인 화면은 각 도메인 책임.
- AI 도메인 전용 자원 — `now-ai` 책임.
- 배치/동기화 파이프라인 — `now-sync`/`now-ncf` 책임.
- 다중 tenant 스키마 분리 — 1차 범위에서는 표준 단일 스키마 사용. 필요 시 `persistence-jpa-entity`/`-entity-schema` 모듈을 추가하는 2차 범위로 분리.

### 향후 확장 기능 (Future Enhancements)

- GraphQL Subscription / RSocket 기반 실시간 알림 (현재 RSocket 패턴은 DTO에 일부 흔적만 남아있음)
- 다중 회사(tenant) 스키마 분리(`persistence-jpa-entity` / `persistence-jpa-entity-schema`)
- `ShareGroup` 롤백 정책 옵션(초기 정책은 롤백 불가, 필요 시 정책 레지스트리 확장)
- 캐시 워밍/예열 정책 자동화
- 변경 이력 전용 조회 GraphQL UI/대시보드
- 도메인 이벤트(`AbstractEvent`) 외부 메시지 브로커 발행(현재는 in-process 이벤트)
- 다른 공유 자원 추가(예: `ShareScheduler`, `ShareTemplate`)

## 기능 요구사항

> 요구사항 ID는 `now-share` 도메인에서 `FR-` 접두사로 관리한다. 본 PRD는 1.0.0 기준의 초기 ID만 부여하며, 상세 설계/테스트에서 동일 ID를 참조한다.

### 기능 요구사항 목록

| ID | 기능 영역 | 요구사항 | 우선순위 | 상태 |
|---|---|---|---|---|
| FR-001 | 공통 설정 | `ShareConfig`를 GraphQL `get/list/listWithPage/count/countAll/add/edit/remove`로 CRUD 조회 가능해야 한다. | Must | Draft |
| FR-002 | 공통 설정 | `ShareConfig` 변경 시 `SHARE_CONFIG_MAP:{compOid}` 캐시 키가 evict되어야 한다. | Must | Draft |
| FR-003 | 공통 코드 | `ShareCode`를 `codeType` 단위로 일괄 조회(Map)하고 회사별 캐싱된 형태로 제공해야 한다. | Must | Draft |
| FR-004 | 공통 코드 | `ShareCode` 변경/삭제 시 `SHARE_CODE:{codeType}` 캐시 키가 evict되어야 한다. | Must | Draft |
| FR-005 | 그룹 | `ShareGroup`은 `groupType` 단위로 트리 구조를 구성하고 `PATH_CHANGE`/`USE_YN_CHANGE` 이벤트를 발행해야 한다. | Must | Draft |
| FR-006 | 그룹 | `ShareGroup` 트리 변경 시 fullpath 재계산이 일관되게 수행되어야 한다. | Should | Draft |
| FR-007 | 서버 키 | `ShareServerKey`는 `keyType=SIGN|ENCRYPT` 별로 활성 키 1개 이상을 보장하고, `expiredTime`을 기준으로 만료를 판단해야 한다. | Must | Draft |
| FR-008 | 서버 키 | `getSign()`/`getEncrypt()` 호출 시 `KeyPair`로 변환 가능해야 한다. | Must | Draft |
| FR-009 | 인증 후속처리 | `ShareAuthCode`는 `userOid`/`clientOid`/`sid`/`queryString`/`customInfo`/`expiredTime`을 저장하고 만료 전까지 조회 가능해야 한다. | Must | Draft |
| FR-010 | IP 필터 | ShareIpFilter는 “공통 IP”(`entityType=COMMON`)와 “엔티티별 IP” 두 종류로 조회 가능해야 한다. | Must | Draft |
| FR-011 | IP 필터 | IP 변경/삭제 시 `COMMON_IP:{compOid}` 캐시 키가 evict되어야 한다. | Should | Draft |
| FR-012 | 캐시 | ShareSolidCache는 L1(Caffeine) → L2(Solid Cache) → DB(원본) 순서로 조회하고, `put` 시 L1과 L2에 동시 저장해야 한다. | Must | Draft |
| FR-013 | 캐시 | ShareSolidCache는 그룹 단위 evict(`removeByGroup`)를 지원하고, evict 후 L1/L2/DB 일관성을 보장해야 한다. | Must | Draft |
| FR-014 | 캐시 | `ShareDbCache`는 `get/set/remove`와 그룹 단위 `remove(groupId)`를 제공해야 한다. | Must | Draft |
| FR-015 | 변경 이력 | `ShareHistory`는 모든 변경 대상(`targetType`+`targetOid`)에 대해 감사 이력을 기록하고, `histChecksum`/`histBefore`/`histAfter`/`rollbackOid`를 포함해야 한다. | Must | Draft |
| FR-016 | 변경 이력 | 설계 후보(`ShareConfig`, `ShareCode`)에 한해 “최신 이력 롤백”을 지원하고, “중간 이력 롤백”은 거부해야 한다. | Must | Draft |
| FR-017 | 변경 이력 | 롤백 실행 전 `histChecksum` 검증과 “현재 상태 일치 검증”을 통과해야만 롤백이 커밋되어야 한다. | Must | Draft |
| FR-018 | 변경 이력 | 무결성 의심 이력(체크섬 불일치)은 조회는 허용하되 롤백은 금지되어야 한다. | Must | Draft |
| FR-019 | 변경 이력 | 롤백 트랜잭션 커밋 후 캐시 evict는 “커밋 후 후속 처리”로 수행하며, 후속 처리 실패는 롤백 트랜잭션을 되돌리지 않아야 한다. | Must | Draft |
| FR-020 | InterService | 외부 도메인은 ShareXxxInterService 6종만으로 `now-share` 자원에 접근 가능해야 하며, JPA/RestClient 구현체에 직접 의존하지 않아야 한다. | Must | Draft |
| FR-021 | GraphQL | now-admin-mvc-server는 `graphqlall`의 루트·공통 정의와 `share/`의 엔티티별 스키마를 함께 조립해야 한다. | Must | Draft |
| FR-022 | GraphQL | 모든 엔티티 Query는 `SearchParam`(columnList/needPage/offset/limit/page/size/sortList) 공통 입력을 지원해야 한다. | Should | Draft |
| FR-023 | GraphQL | 페이지 결과는 `{list, totalCount, size, page}` 형태의 `*Result` 타입으로 반환해야 한다. | Should | Draft |
| FR-024 | 표준 모듈 | 표준 MSA 14모듈 셋이 모두 존재하고 Gradle 빌드가 성공해야 한다. | Must | Draft |
| FR-025 | 이벤트 | 모든 도메인 변경은 `AbstractEvent` 기반 `Event` 클래스를 통해 발행되어야 한다. | Must | Draft |

**우선순위 기준 (MoSCoW)**
- **Must:** 반드시 구현해야 하는 기능
- **Should:** 중요하지만 필수는 아닌 기능
- **Could:** 여건에 따라 구현할 기능
- **Won't:** 이번 범위에서 구현하지 않을 기능

### 기능별 상세 요구사항

#### FR-001: ShareConfig CRUD/조회 (대표 상세 예시)

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-001 |
| **기능명** | ShareConfig CRUD/조회 |
| **설명** | 회사/전사 공통 설정(`configId`/`configGroup`/`configTitle`/`configValue`)을 GraphQL로 CRUD/조회한다. |
| **목적** | 여러 도메인이 동일 키를 단일 진실 공급원에서 조회하도록 한다. |
| **우선순위** | Must |
| **관련 사용자** | Platform Administrator, Domain Developer, External System |
| **관련 Use Case** | UC-001 |
| **선행 조건** | 호출자가 `now-share` GraphQL 접근 권한 보유 |
| **입력** | `ShareConfigInput{oid?, configId, configGroup, configTitle, configValue, useYn?}` + `SearchParam` |
| **출력** | `ShareConfig{oid, configId, configGroup, configTitle, configValue, useYn, insertUser, insertTime, updateUser, updateTime}` 또는 `ShareConfigResult{list, totalCount, size, page}` |
| **처리 규칙** | BR-001: `configId`+`compOid` 유니크. BR-002: `useYn=Y`만 조회 결과에 포함. |
| **예외 처리** | 중복 키 → 409; 미존재 oid → 404; 검증 실패 → 400 |
| **관련 요구사항** | FR-002 (캐시 evict), FR-015 (이력 기록), FR-016 (롤백) |

**상세 동작**
1. `shareConfig.add(input)` 호출 시 `configId`/`compOid` 중복 검사 → `ShareConfig` row 등록 → `ShareHistory(actionType=ADD)` 기록 → `CONFIG_MAP_PREFIX` 캐시 evict.
2. `shareConfig.edit(input)` 호출 시 기존 row 조회 → 값 갱신 → `ShareHistory(actionType=EDIT, histBefore=이전 DTO JSON, histAfter=이후 DTO JSON)` 기록 → 캐시 evict.
3. `shareConfig.remove(oid)` 호출 시 soft delete(`useYn=N`) 또는 hard delete 정책은 `ShareConst`/`ShareHistory` 정책에 따름.
4. `shareConfig.list(searchParam)`은 `SearchColumn.column='useYn', keyword='Y'`를 자동 적용한다.

**비즈니스 규칙 (Business Rules)**
- BR-001: `configId`+`compOid`는 유니크해야 한다.
- BR-002: `ShareConfig` 변경/삭제 시 `ShareHistory`에 정규화된 `histBefore`/`histAfter`가 저장되어야 한다.
- BR-003: `histBefore`/`histAfter`는 “같은 의미의 상태는 항상 같은 문자열”이 되도록 정규화한다.

**인수 기준 (Acceptance Criteria)**
- [ ] AC-001: 동일 `configId`+`compOid`로 두 번 등록 시도 시 두 번째 호출은 거부된다.
- [ ] AC-002: 신규 등록 후 `shareConfig.list` 조회 시 1건이 반환되고 캐시 evict가 수행된다.
- [ ] AC-003: 존재하지 않는 `oid`로 `shareConfig.edit` 호출 시 404가 반환된다.
- [ ] AC-004: `useYn=N` row는 `shareConfig.list` 결과에서 제외된다.
- [ ] AC-005: `shareConfig.add` 성공 시 `ShareHistory`에 `actionType=ADD`, `histAfter` payload가 기록된다.

> FR-002 ~ FR-025의 상세 동작/BR/AC는 본 PRD 1.0.0에서 “FR-001과 동일한 형식으로 작성 예정” 상태로 둔다. 우선순위가 `Must`인 항목은 SRS에 상세 명세를 기재하고, 본 PRD는 추적 가능한 ID/요약/관련 UC를 보장한다.

## 데이터 요구사항

> 상세 DB 스키마는 SHARE DBML에서 정의한다. 본 섹션은 PRD 관점의 데이터 요구사항을 다룬다.

### 주요 데이터 객체

| 데이터 객체 | 설명 | 주요 속성 |
|---|---|---|
| `ShareConfig` | 회사/전사 공통 설정 | `oid (PK), comp_oid (NOT NULL, length 50, 멀티테넌시 1차 키), configId, configGroup, configTitle, configValue, itemStatus, insertUser/Time, updateUser/Time, deleteUser/Time` |
| `ShareCode` | 공통 코드 | `oid (PK), comp_oid (NOT NULL, length 50, 멀티테넌시 1차 키), codeType, code, codeName, codeNote, sortOrder, itemStatus, ...` |
| `ShareGroup` | 트리형 그룹 (`CmmTree` 상속) | `oid, compOid, groupType, groupName, groupId, groupNote, parentOid, fullpath, firstStr, secondStr, thirdStr, itemStatus, ...` |
| `ShareServerKey` | 비대칭 서버 키 (롤백 불가) | `oid, compOid, keyType, publicKey, privateKey, keyVersion, expired, expiredTime, itemStatus, ...` |
| `ShareAuthCode` | 인증 후속처리 코드 (롤백 불가) | `oid, compOid, userOid, userId, clientOid, clientId, sid, queryString, customInfo, expired, maxExpiredTime, expiredTime, insertTime, ...` |
| ShareIpFilter | IP 접근 제어 (롤백 불가) | `oid, compOid, entityOid, entityType, ipTitle, ipValue, ipType, accessType, itemStatus, ...` |
| `ShareDbCache` | 그룹별 문자열 저장 | `cacheId, keyHash, cacheKey, cacheGroup, cacheValue, byteSize, insertTime, expiresAt` |
| ShareSolidCache | 공유 객체 저장 | `ShareDbCache`와 같은 필드 구성 |
| `ShareHistory` | 변경·롤백 요청 이력 | `oid, sessionId, requestId, requestSeq, clientOid, eventTime, actorUserOid, actorClientIp, actorUserAgent, actionType, targetType, targetOid, targetKey1/2, targetVersion, histSummary, histReason, histBefore, histAfter, histSystem, histChecksum, rollbackOid, ...` |

### 데이터 처리 요구사항

- **DR-001:** `ShareConfig`/`ShareCode`는 회사(`compOid`)별로 분리 저장·조회되어야 한다.
- **DR-001-a:** `compOid`는 멀티테넌시 격리의 **1차 키**다. 모든 read/write 쿼리는 `compOid`를 필터에 포함해야 한다(SRS NFR-105 "권한/멀티테넌시 격리는 호출자 책임"과 일치).
- **DR-001-b:** `ShareConfig`/`ShareCode`의 유니크 제약은 `compOid`를 **포함한 복합 키**다(§6.3 참조). 회사마다 동일한 `configId`/`code`를 독립적으로 사용할 수 있다.
- **DR-001-c** — ShareModelInterService의 설정·코드 맵 조회는 요청 컨텍스트에서 회사 OID를 읽어 캐시 키에 포함한다.
- **DR-002:** `ShareGroup`은 `CmmTree`의 `parentOid`/`fullpath` 일관성을 트랜잭션 내에서 보장해야 한다.
- **DR-003:** `ShareServerKey`는 `keyType`별로 1개 이상의 활성 키가 존재해야 한다(시스템 설정에 따라 강제).
- **DR-004:** `ShareAuthCode`는 `expiredTime` 초과 시 조회 결과에서 제외되어야 한다.
- **DR-005:** ShareIpFilter는 `accessType=ALLOW|DENY`로 구분되어야 한다.
- **DR-006** — 각 캐시 테이블에서 `cacheKey`가 유일하다. 같은 키로 저장하면 그룹 태그도 갱신한다.
- **DR-007:** `ShareHistory`는 `targetType`+`targetOid`+`targetVersion` 조합이 유니크해야 한다.
- **DR-008:** 모든 엔티티는 soft delete(`useYn` 또는 `itemStatus`) 정책을 따르고, `deleteUser`/`deleteTime`을 기록한다(단, `ShareHistory` 자체는 hard 정책과 별도).

### 데이터 무결성 및 일관성

- `compOid`+`configId` 유니크 제약 (ShareConfig)
- `compOid`+`codeType`+`code` 유니크 제약 (ShareCode)
- `compOid`+`keyType`+`keyVersion` 유니크 제약 (ShareServerKey)
- 캐시 키의 유일성과 그룹 삭제 범위는 DR-006을 따른다.
- `targetType`+`targetOid`+`targetVersion` 유니크 제약 (ShareHistory)
- 트랜잭션 내에서 “원본 row 갱신 + ShareHistory 기록 + 캐시 evict 트리거”가 원자적으로 처리되어야 한다(캐시 evict는 FR-019에 따라 후속 처리 가능).
- 동시성: `ShareHistory`는 `targetVersion` 분배를 위해 row-level 락 또는 DB 시퀀스를 사용한다.

### 데이터 보존 및 삭제 정책
- **일반 운영 중**: `ShareConfig`/`ShareCode`/`ShareGroup`/ShareIpFilter/`ShareHistory`의 row는 `compOid`가 활성 상태인 동안 보존. soft delete(`useYn`/`itemStatus`)로 비활성화.
- **회사 폐지/비활성화 시**: `ShareConfig`/`ShareCode` row의 hard delete 정책은 **별도 백로그(NFR-BACKLOG-303 후보)**. 1차 SRS 범위에서는 soft delete로 비활성 row만 남고, 다른 도메인의 `getConfig()`/`getCodeMap(codeType)`은 `itemStatus=ENABLED` 필터를 적용해 결과에서 제외.
- **회사 폐지 후 재가입/데이터 복구**: `compOid`가 동일하면 동일 `configId`/`code`를 재사용할 수 있도록 유니크 제약에 `compOid` 포함(§6.3 DR-001-b와 일치).
- **회사 단위 백업/익스포트**: 1차 SRS 범위 외. 통합 DB 백업 정책으로 일괄 처리.

- 보존 기간: `ShareHistory`는 도메인 표준에 따라 장기 보존(감사). 운영/감사 정책 변경 시 SRS에 별도 명세.
- 논리 삭제/물리 삭제: 일반 엔티티는 soft delete(`useYn`/`itemStatus`) 우선. hard delete는 운영자 승인 하에만 허용.
- 백업/복구: now-mvc-server의 통합 DB 백업 정책에 따름. `now-share` 자체는 백업 정책을 별도 두지 않는다.
- 민감 정보: `ShareServerKey.privateKey`, `ShareAuthCode.queryString`/`customInfo`는 암호화 저장 권장. GraphQL 응답에서 `privateKey`는 마스킹 또는 별도 권한 게이트 적용.

## 인터페이스 및 연동 요구사항

### 외부 시스템 연동

| ID | 연동 시스템 | 목적 | 연동 방식 |
|---|---|---|---|
| IR-001 | `now-cm` | 공통 DTO 베이스(`CmmDTO`, `CmmTree`, `SolidCache`) 및 GraphQL/WebMVC 부트 | Gradle `api`/`implementation` 의존 |
| IR-002 | `now-inter` | 공통 InterService 베이스(컨슈머가 의존하는 표준 시그니처) | Gradle `api` 의존 |
| IR-003 | now-mvc-server | now-share-webmvc-server를 단일 Spring Boot 진입점으로 조립 | Gradle `implementation` 의존(now-admin-mvc-server 등) |
| IR-004 | `now-corp` / `now-hr` / `now-ct` | 회사/부서/클라이언트 정보 조회(읽기 전용) | ShareModelInterService 호출 |
| IR-005 | `now-login` / `now-am` | 인증/인가 흐름(인증 후속처리 코드, IP 필터) | ShareAuthCodeInterService / ShareIpFilter InterService 호출 |
| IR-006 | 운영 DB | `ShareConfig`/`ShareHistory` 등 핵심 원본 데이터 영속 | JPA(`spring-boot-starter-data-jpa`) |

### API 요구사항

- **API-001 (GraphQL Query):** 엔티티별 `getXxx(oid)` / `listXxx(searchParam)` / `listWithPageXxx(searchParam)` / `countXxx(searchParam)` / `countAllXxx` 제공.
- **API-002 (GraphQL Mutation):** 엔티티별 `addXxx(input)` / `editXxx(input)` / `removeXxx(oid)` 제공. 현재 관리자 서버는 `shareHistory.rollback(oid, reason)`으로 원본 이력을 반환한다.
- **API-003 (REST Persistence):** now-share-persistence-rest로 단일 JVM 외부에서 호출 가능한 REST 컨트롤러(now-share-persistence-rest-controller) 제공.
- **API-004 (InterService):** 6종 InterService를 통해 다른 도메인에서 호출 가능. 시그니처 안정성 보장(메이저 버전 시 호환성 정책 별도).
- **API-005 (페이징/검색 표준):** `SearchParam`/`Sort`/`SearchColumn` 공통 입력으로 모든 엔티티의 페이지/정렬/조건 검색 지원.

### 연동 처리 정책

- **인증/권한:** now-share-webmvc-server GraphQL 게이트웨이는 `now-login`/`now-am` 정책에 따름. `ShareServerKey`/`ShareAuthCode` 등 민감 자원은 별도 권한 게이트.
- **요청/응답 검증:** 모든 GraphQL Mutation은 `ShareXxxInput` 검증을 Service 단에서 수행.
- **오류 처리:** 표준 에러 포맷(`{valid:false, errorMap:{code,message}}`)을 사용. GraphQL은 표준 GraphQL Error 포맷.
- **중복 요청:** `ShareHistory`는 `targetVersion` 분배로 충돌 감지. 동일 payload 중복 요청은 `histChecksum` 동일성으로 보조 감지.
- **타임아웃/장애:** now-share-persistence-rest로 외부 호출 시 타임아웃/재시도 정책은 `now-inter` 정책에 따름.
- **데이터 일관성:** 캐시 evict는 FR-019(롤백 트랜잭션 외부) 또는 FR-002/FR-004/FR-011(원본 트랜잭션 내부 후속 처리) 정책에 따름.

## 비기능 요구사항

### 성능 (Performance)

| ID | 요구사항 | 목표 | 측정 기준 |
|---|---|---|---|
| NFR-001 | 단건 GraphQL 조회 응답 시간 | p95 ≤ 100ms (단일 JVM, H2, 캐시 적중) | 캐시 적중 단건 `getXxx` 측정 |
| NFR-002 | 페이지 GraphQL 조회 응답 시간 | p95 ≤ 300ms (페이지 크기 20, H2) | `listWithPageXxx` 측정 |
| NFR-003 | L1 캐시 적중 시 응답 시간 | p95 ≤ 10ms | L1만 적중 시 ShareSolidCache.get 측정 |

### 확장성 (Scalability)

- **NFR-004:** JPA 어댑터와 RestClient 어댑터를 교체 가능하도록 Repository 인터페이스를 추상화한다.
- **NFR-005:** L1 캐시는 Caffeine 사이즈 정책으로 메모리 사용량을 통제한다(기본 10,000 entries, 운영 시 조정).
- **NFR-006:** 신규 엔티티 추가 시 표준 MSA 모듈명(`*-cmm`/`*-service`/`*-inter`/...)을 따르며, 14모듈 외 신규 모듈 도입은 금지한다.

### 안정성 및 가용성 (Reliability & Availability)

- **NFR-007:** now-share-webmvc-server는 무중단 배포/롤링 업데이트를 지원한다(통합 서버 정책에 따름).
- **NFR-008:** 캐시(L1/L2) 장애는 DB 조회를 통해 fallback하며, 응답 실패로 이어지지 않아야 한다.
- **NFR-009:** 롤백 트랜잭션 실패 시 “롤백 실패 사유” 코드를 반환하고, `ShareHistory`에 실패 사실이 기록되어야 한다(무결성 의심 이력 처리).

### 보안 (Security)

- **NFR-010:** `ShareServerKey.privateKey`는 응답 시 마스킹 또는 권한 게이트가 적용되어야 한다.
- **NFR-011:** `ShareAuthCode`는 사용자 식별 정보(`userOid`/`clientOid`/`sid`)와 만료 시간(`expiredTime`)을 함께 저장하고, 만료 후 즉시 조회 불가해야 한다.
- **NFR-012:** ShareIpFilter는 `accessType=ALLOW|DENY`로 구분되며, 기본 정책(deny-by-default) 적용이 가능해야 한다.
- **NFR-013:** 모든 변경은 `ShareHistory`에 `actorUserOid`/`actorClientIp`/`actorUserAgent`/`sessionId`/`requestId`를 함께 기록하여 감사 추적이 가능해야 한다.

### 유지보수성 (Maintainability)

- **NFR-014:** `now-share` 모듈은 `구조 가이드`의 표준 MSA 14모듈 명명 규칙을 따른다.
- **NFR-015:** 모든 엔티티는 `DTO`(불변) + `Input`(가변) + `Event`(`AbstractEvent`) + `Id` 4종 클래스 패턴을 따른다.
- **NFR-016:** 빌드는 `./gradlew :now-share:now-share-webmvc-server:build`로 수행 가능해야 한다.

### 관측 가능성 (Observability)

- **NFR-017:** 모든 GraphQL 요청은 `requestId`/`sessionId`를 로그에 포함한다.
- **NFR-018:** 롤백 성공/실패 카운트는 메트릭으로 노출되어 운영 대시보드에서 조회 가능해야 한다.
- **NFR-019:** 캐시 적중률(L1/L2)은 메트릭으로 노출된다.
- **NFR-020:** 만료된 `ShareServerKey`/활성 키 없음 등 운영 알림 대상 이벤트는 운영 채널로 발송되어야 한다.

## 사용자 인터페이스 요구사항

> `now-share`는 백엔드 공유 서비스 도메인이므로 자체 관리 UI는 1차 범위에서 제공하지 않는다. 본 섹션은 향후 관리 UI가 추가될 때를 위한 가이드이다.

### 주요 화면

| 화면 ID | 화면명 | 주요 기능 |
|---|---|---|
| UI-001 | (향후) 공유 설정 관리 화면 | `ShareConfig` 등록/수정/롤백 (도메인 표준 now-cm-webui 기반) |
| UI-002 | (향후) 변경 이력 조회 화면 | `ShareHistory` 조회/필터/롤백 실행 |
| UI-003 | (향후) 캐시 운영 화면 | ShareSolidCache/`ShareDbCache` 키/그룹 조회 + evict |

### 사용자 경험 요구사항

- 도메인 표준 템플릿(now-cm-webui)을 그대로 사용하며, 화면 골격은 도메인 표준 패턴을 따른다.
- 입력 검증 오류는 도메인 표준 오류 표시 패턴(`errorMap`)으로 일관되게 표시한다.

### 화면 설계 문서

- 1차 범위에서는 별도 Wireframe/UI Design/Prototype 문서 없음. 향후 UI-001~003이 확정되면 WebUI 구조와 연동하여 별도 문서 추가.

## 시스템 동작 및 상태 요구사항

### 주요 처리 흐름

**흐름 A: 설정 변경 + 이력 기록 + 캐시 evict**

1. 다른 도메인 또는 관리자가 GraphQL `shareConfig.edit(input)` 호출.
2. now-share-graphql-service-default-controller가 ShareXxxGqlService로 라우팅.
3. DefaultShareConfigService가 입력 검증 + `ShareConfig` row 갱신.
4. 설정 변경 이력 자동 기록은 설계 목표다. 현재 자동 기록 범위는 이벤트 이력을 참조한다.
5. `ShareConfig` 트랜잭션 커밋 후 “후속 처리”로 `CONFIG_MAP_PREFIX` 캐시 evict.
6. now-share-graphql-service-default가 결과를 GraphQL 응답으로 반환.

**흐름 B: 최신 이력 롤백 설계 목표**

1. 관리자가 설정 변경 이력을 선택하고 복원을 요청하는 흐름을 계획한다.
2. “최신 이력” 여부 확인(`getNextTargetVersion` 등).
3. `histChecksum`/`현재 상태 일치` 검증.
4. `histBefore` payload 적용 → `targetVersion` 증가 → `actionType=ROLLBACK` 이력 신규 row 생성.
5. 트랜잭션 커밋 후 “후속 처리”로 캐시 evict.
6. 실패 시 `error.code=ROLLBACK_STATE_MISMATCH|INTEGRITY_SUSPECT|MIDDLE_HISTORY_NOT_ROLLBACKABLE`.

**흐름 C — 하이브리드 캐시 조회 목표**

1. 로컬 캐시 미스 시 공유 객체를 조회한다.
2. 공유 객체도 없을 때 원본을 가져오고 적재하는 정책은 호출자가 결정한다.

### 상태 정의

| 상태 | 설명 | 진입 조건 | 종료 조건 |
|---|---|---|---|
| ACTIVE | 활성(조회 가능) | 신규 등록 또는 `useYn=Y` | `useYn=N` 또는 삭제 |
| DISABLED | 비활성(조회 제외) | `useYn=N` | `useYn=Y` |
| EXPIRED | 만료(키/코드) | `expiredTime <= now` | 키 회전 / 재발급 |
| PENDING_ROLLBACK | 롤백 진행 중 | 롤백 트랜잭션 시작 | 롤백 커밋 또는 실패 |
| INTEGRITY_SUSPECT | 무결성 의심 이력 | `histChecksum` 불일치 | 운영자 검토/보정 |
| CACHED_L1 | L1 캐시 적재 | `get`/`put` 성공 | TTL 만료 또는 evict |
| CACHED_L2 | L2 캐시 적재 | `get`/`put` 성공 | TTL 만료 또는 evict |

### 상태 전이 규칙

- 허용: `ACTIVE ↔ DISABLED`, `ACTIVE → EXPIRED`(키), `CACHED_L1 → (evict) → 미적재`
- 금지: `DISABLED → EXPIRED`(키는 비활성/만료가 별도 의미), `INTEGRITY_SUSPECT → PENDING_ROLLBACK`
- 실패 시: 롤백 실패는 `INTEGRITY_SUSPECT`로 분류하고, 운영자 개입 대상.
- 재시도: `PENDING_ROLLBACK` 실패 시 자동 재시도 없이 운영자 수동 재시도.

### 예외 및 장애 처리

| 상황 | 기대 동작 |
|---|---|
| 잘못된 GraphQL 입력 | `errorMap` 형식 400 응답 |
| 권한 없는 호출 | GraphQL Error(`UNAUTHORIZED`) |
| 외부 마이크로서비스(`-rest`) 장애 | 타임아웃 후 5xx + 재시도 정책(`now-inter`) |
| 롤백 상태 불일치 | `error.code=ROLLBACK_STATE_MISMATCH` + `errorMap` |
| 체크섬 불일치 | `INTEGRITY_SUSPECT` 표시, 롤백 차단 |
| L1/L2 캐시 장애 | L1/L2 미적재로 응답은 DB 결과로 fallback, 경고 로그 + 메트릭 |
| `ShareServerKey` 활성 키 없음 | `error.code=KEY_EXPIRED` + 운영 알림(NFR-020) |

## 제약 사항 및 의존성

### 기술적 제약

- JDK 25 / Spring Boot / GraphQL / Spring Data JPA / RestClient / QueryDSL 스택 사용.
- 표준 MSA 14모듈 명명 규칙(`구조 가이드`)을 따른다.
- `now-cm`의 `CmmDTO`/`CmmTree`/`SolidCache`/`AbstractEvent` 베이스를 사용한다.
- Lombok + Jakarta Annotation 사용.
- H2(개발/테스트), 운영 DB는 통합 서버(now-mvc-server) 정책에 따름.

### 외부 의존성

| 의존 대상 | 설명 | 영향 |
|---|---|---|
| `now-cm` | 공통 베이스 | 베이스 변경 시 `now-share-*` 전체 재컴파일 |
| `now-inter` | 공통 인터페이스 | InterService 시그니처 안정성 영향 |
| now-mvc-server | 통합 서버 | bootJar 조립/배포 단위 영향 |
| 운영 DB | `ShareConfig`/`ShareHistory` 등 원본 | DB 스키마/백업 정책 영향 |
| `now-corp`/`now-hr`/`now-ct` | 회사/부서/클라이언트 | 참조만 함(쓰기 없음) |
| `now-login`/`now-am` | 인증/인가 | `ShareAuthCode`/ShareIpFilter 정책 합의 필요 |

### 전제 조건 (Assumptions)

- 다른 도메인은 ShareXxxInterService를 통해 `now-share`에 접근하며, JPA Entity/Repository에 직접 의존하지 않는다.
- 롤백 정책 레지스트리의 도입 후보는 `ShareConfig`와 `ShareCode`다.
- 공유 GraphQL API는 관리자 서버가 조립하고 서비스 모듈은 Java 계약을 제공한다.
- 캐시 무효화는 그룹 단위 evict로 충분히 대응 가능하다(키 개별 evict는 보조).

## 요구사항 우선순위 및 릴리스 계획

### MVP 범위

- [ ] FR-001 ShareConfig CRUD/조회
- [ ] FR-002 ShareConfig 변경 시 캐시 evict
- [ ] FR-003 ShareCode 코드맵 조회
- [ ] FR-004 ShareCode 변경 시 캐시 evict
- [ ] FR-005 ShareGroup 트리 관리 + 이벤트 발행
- [ ] FR-007 ShareServerKey 활성 키 보장
- [ ] FR-008 getSign/getEncrypt + KeyPair 변환
- [ ] FR-009 ShareAuthCode 등록/조회
- [ ] FR-010 ShareIpFilter 공통/엔티티별 IP 조회
- [ ] FR-012 ShareSolidCache L1/L2/DB 하이브리드 조회
- [ ] FR-013 ShareSolidCache 그룹 단위 evict
- [ ] FR-014 ShareDbCache 그룹/이름 영속 캐시
- [ ] FR-015 ShareHistory 변경 이력 기록
- [ ] FR-020 InterService 6종 외부 노출
- [ ] FR-021 GraphQL 스키마 통합
- [ ] FR-024 표준 MSA 14모듈 셋 빌드 성공
- [ ] FR-025 AbstractEvent 기반 이벤트 발행

### 릴리스별 기능

| Release | 주요 기능 | 목표 |
|---|---|---|
| MVP | FR-001/002/003/004/005/007/008/009/010/012/013/014/015/020/021/024/025 | 표준 MSA 셋 + 핵심 6개 자원(`ShareConfig`/`ShareCode`/`ShareAuthCode`/`ShareServerKey`/ShareIpFilter/`ShareGroup`) + 캐시/이력 1차 통합 |
| v1.0 | + FR-016/017/018/019 (롤백 정책) + FR-011 (IP 캐시 evict) + FR-006 (fullpath 재계산) | 설계 후보(`ShareConfig`, `ShareCode`)의 최신 이력 복원 지원 목표 |
| v1.1 | + FR-022/023 (페이징/검색 표준 강화) + NFR-005 (Caffeine 사이즈 조정) | 검색/페이지 표준 강화, 운영 캐시 사이즈 정책 |
| v2.0 | 다중 tenant 스키마 분리(`persistence-jpa-entity`/`-entity-schema`) + GraphQL Subscription/RSocket | 고도화 |

## 검증 및 인수 기준

### 요구사항 검증 방법

| 검증 유형 | 목적 |
|---|---|
| Unit Test | Service/Repository 단위 로직 검증(`DefaultShare*Service`) |
| Integration Test | GraphQL/REST 엔드투엔드 검증 (`@SpringBootTest`) |
| API Test | GraphQL Schema 호환성, `SearchParam`/`Sort` 입력 검증 |
| Performance Test | NFR-001~003 측정 |
| Security Test | `ShareServerKey.privateKey` 마스킹, 권한 게이트, IP 필터 |
| Acceptance Test | UC-001~010 시나리오 인수 |

### 요구사항 추적성 (Traceability)

| 요구사항 ID | 관련 Use Case | 인수 기준 | 테스트 ID |
|---|---|---|---|
| FR-001 | UC-001 | AC-001 ~ AC-005 (FR-001 상세) | TC-001 |
| FR-002 | UC-001 | 캐시 evict 후 재조회 시 갱신값 반환 | TC-002 |
| FR-003 | UC-002 | 동일 `codeType` 코드맵 일관성 | TC-003 |
| FR-004 | UC-002 | 코드 변경 후 캐시 evict 확인 | TC-004 |
| FR-005 | UC-006 | 트리 변경 이벤트 발행 확인 | TC-005 |
| FR-007 / FR-008 | UC-003 | 키 회전/만료 후 `KeyPair` 변환 검증 | TC-006 / TC-007 |
| FR-009 | UC-004 | 만료 후 조회 시 null 반환 | TC-008 |
| FR-010 | UC-005 | 공통/엔티티별 IP 분리 조회 | TC-009 |
| FR-012 / FR-013 | UC-007 | L1/L2/DB 적중 시나리오 | TC-010 |
| FR-014 | UC-008 | 그룹 단위 remove | TC-011 |
| FR-015 | UC-009 | `histChecksum`/`histBefore`/`histAfter` 기록 | TC-012 |
| FR-016 / FR-017 / FR-018 / FR-019 | UC-010 | 롤백 성공/실패/무결성 의심 | TC-013 |
| FR-020 | UC-001~010 | 외부 도메인이 InterService만 호출 | TC-014 |
| FR-021 | UC-001~010 | `graphqlall/` 통합으로 모든 도메인 스키마 노출 | TC-015 |
| NFR-001 | - | p95 ≤ 100ms | PT-001 |
| NFR-002 | - | p95 ≤ 300ms | PT-002 |
| NFR-013 | - | 변경 이력에 actor 정보 포함 | ST-001 |

### 완료 기준 (Definition of Done)

- [ ] 모든 Must 요구사항(FR-001/002/003/004/005/007/008/009/010/012/013/014/015/016/017/018/019/020/021/024/025) 구현 완료
- [ ] MVP 범위(§12.1) 모든 항목 체크
- [ ] 모든 인수 기준(§13.2) 충족
- [ ] 단위/통합/API 테스트 통과
- [ ] 성능/보안 기준 충족(NFR-001~003, NFR-010~013)
- [ ] now-mvc-server 통합 서버 조립 시 정상 기동 + 핵심 GraphQL Query/Mutation 응답 확인
- [ ] 문서 최신화(공유 모듈 개요, 용어집, 본 PRD)
- [ ] 릴리스 승인 완료

## 미결 사항 및 주요 결정

### 미결 사항 (Open Questions)

| ID | 내용 | 담당자 | 상태 |
|---|---|---|---|
| Q-001 | FR-005 `ShareGroup` fullpath 재계산의 비동기/동기 정책(트랜잭션 내부 vs 커밋 후 후속 처리) | Platform Architect | Open |
| Q-002 | NFR-005 Caffeine 사이즈 기본값(10,000) 운영 시 최적값 | Platform Ops | Open |
| Q-003 | `ShareServerKey.privateKey` 마스킹 vs 권한 게이트 정책 선택 | Platform Security | Open |
| Q-004 | ShareIpFilter 기본 정책(deny-by-default) 강제 여부 | Platform Security | Open |
| Q-005 | v1.0 롤백 정책 오픈 시 `ShareCode`만 우선 오픈 vs `ShareConfig`/`ShareCode` 동시 오픈 | Platform PM | Open |
| Q-006 | `ShareAuthCode` 만료 후 보존 기간(즉시 삭제 vs N일 보존) | Platform PM | Open |

### 주요 결정 사항 (Decisions)

| ID | 결정 내용 | 결정일 | 관련 문서 |
|---|---|---|---|
| D-001 | `now-share`는 표준 MSA 14모듈 셋(`구조 가이드`)을 따른다. | 2025-09-01 | `module-structure` |
| D-002 | 초기 설계의 복원 후보는 `ShareConfig`, `ShareCode`로 한정한다. | 2025-12-12 | `now-share/GLOSSARY` |
| D-003 | 롤백 정책은 “최신 이력 롤백”만 허용하며, “중간 이력 롤백”은 금지한다. | 2025-12-12 | `now-share/GLOSSARY` |
| D-004 | 하드 삭제는 일반 롤백으로 복원하지 않으며, 별도 복구 기능의 책임이다. | 2025-12-12 | `now-share/GLOSSARY` |
| D-005 | 롤백 트랜잭션 커밋 후 후속 처리(캐시 evict 등) 실패는 트랜잭션을 되돌리지 않는다. | 2025-12-12 | `now-share/GLOSSARY` |
| D-006 | 스키마 조립은 서버가 담당한다. 현재 배포 경로는 관리자 서버의 공유 스키마를 따른다. | 2026-06-30 | `architecture` |

## 공통 업무의 예외와 인수 조건

## 기능적 요구사항

각 FR은 **기능명, 설명, 입력/출력, 예외 흐름(Failure Modes)** 4요소를 가진다.

### FR-001 — 공통 설정(ShareConfig) 조회

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareModelInterService.getConfig() |
| 설명 | 회사(`compOid`) 단위로 `ShareConfig` row를 `Map<configId, configValue>` 형태로 반환. L1 캐시 적중 시 즉시 반환, 미스 시 DB 조회 후 캐시 적재. |
| 입력 | 인수 없음. 요청 컨텍스트에서 회사 OID를 읽는다. |
| 출력 | `Map<String, String>`. 활성(`itemStatus=ENABLED`) row만 포함. 비어 있으면 빈 `Map`. |
| 실패 흐름 | L1 캐시 손상 → 예외 없이 빈 `Map` 반환 후 로그 경고. DB 조회 실패 → `CmException` 전파. 매칭 row 없음 → 로그 warn + 빈 `Map`. |

### FR-002 — 공통 설정(ShareConfig) 변경

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareConfigMutationGqlController.shareConfigEdit(input) |
| 설명 | `ShareConfig.DTO` 수정. `insertUser/insertTime/updateUser/updateTime` 자동 관리. |
| 입력 | `ShareConfigInput { oid, configId, configGroup, configTitle, configValue, itemStatus, ... }` |
| 출력 | 수정된 `ShareConfig` row. |
| 실패 흐름 | 대상이 없거나 저장에 실패하면 변경을 커밋하지 않는다. 커밋된 변경만 FR-013에 따라 무효화한다. |

### FR-003 — 공통 코드(ShareCode) 코드 그룹별 조회

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareModelInterService.getCodeMap(codeType) |
| 설명 | 회사(`compOid`) × `codeType`별 `ShareCode` row를 `Map<oid, codeName>`으로 반환. `sortOrder` 오름차순 정렬. |
| 입력 | `codeType: String`. 회사 OID는 요청 컨텍스트에서 읽는다. |
| 출력 | 활성 코드의 OID와 코드명을 담은 `Map<String, String>`. 조회 결과가 없으면 빈 맵이다. |
| 캐시 미스 | ShareCodeService.list로 조회하고 로컬 캐시에 적재한다. |

### FR-004 — 공통 코드(ShareCode) 변경

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareCodeMutationGqlController |
| 설명 | 공통 코드를 등록·수정·삭제한다. 커밋 후 FR-014에 따라 해당 코드 유형의 캐시를 비운다. |
| 입력 | `ShareCodeInput { oid, codeType, code, codeName, codeNote, sortOrder, itemStatus }` |
| 출력 | 수정된 `ShareCode` row. |
| 실패 흐름 | `codeType` + `code` 유니크 위반, 잠금 대기 시간 초과, 자동 순번의 `Long` 범위 초과 시 등록을 중단하고 롤백한다. |

등록 시 `sortOrder`가 없거나 0 이하이면 JPA 저장소가 같은 유형의 최대 양수 순번에 1을 더한다. 양수 순번이 없으면 1부터 시작한다. 직접 지정한 양수 순번은 그대로 저장하며 기존 행을 재정렬하지 않는다.

동시 등록 테스트는 H2의 `READ_COMMITTED`에서 첫 등록과 기존 순번 이후의 동시 등록, 유형별 독립성, 연속 등록, 롤백 및 범위 초과를 확인한다.

### FR-005 — 서버 키(ShareServerKey) 신규 발급

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareServerKeyService.add(dto) |
| 설명 | `cryptoService.generateKeyPair()`로 RSA 키 쌍 생성. `keyPairCryptor.toStr(...)`로 직렬화. 입력 버전은 무시하고 JPA가 삽입 직전에 같은 `keyType`의 최대 버전에 1을 더한다. 유효한 버전이 없으면 1부터 시작한다. `itemStatus=DISABLED`로 시작. |
| 입력 | `ShareServerKeyInput { keyType, ... }` (oid 생략 시 자동 생성) |
| 출력 | 생성된 `ShareServerKey.DTO` (DISABLED 상태). |
| 실패 흐름 | (a) 키 생성 실패 → `CmException(CRYPTO_GENERATE_FAILED)`. (b) DB 저장 실패 → 자동 롤백. (c) 채번 대기 시간 초과나 정수 범위 초과 시 발급을 중단하고 예외를 전달한다. |

서버 키 저장소는 단일 JVM에서 Hibernate 테넌트 ID와 `keyType`이 같은 발급을 커밋·롤백까지 직렬화한다. 첫 발급도 같은 규칙을 따르며, 같은 트랜잭션의 연속 발급은 앞선 삽입을 반영한다. 다른 유형이나 이력 채번은 별도로 진행한다. 대기는 최대 10초이며, 같은 스레드에서 중단된 외부 트랜잭션이 같은 잠금을 보유하면 즉시 실패한다.

동시 발급 테스트는 H2의 `READ_COMMITTED`에서 첫 발급과 기존 버전 이후의 경합을 확인한다. 여러 JVM, 이전 커밋을 볼 수 없는 트랜잭션 스냅샷, 직접 SQL이나 기존 키 수정에는 이 보장이 적용되지 않는다.

### FR-006 — 서버 키 활성화/만료

| 항목 | 내용 |
| --- | --- |
| 기능명 | `enable(oid, updateUser)` / `expire(oid, updateUser)` |
| 설명 | 활성화는 DISABLED 키를 ENABLED로. 만료는 DISABLED 키를 EXPIRED로. |
| 입력 | `oid: String`, `updateUser: String` |
| 출력 | 갱신된 `ShareServerKey.DTO`. |
| 실패 흐름 | (a) `oid` 부재 → `DATA_NOT_FOUND`. (b) 이미 활성/만료된 키의 enable 호출 → no-op 반환. (c) 이미 만료된 키의 expire 호출 → no-op 반환. (d) **활성 키의 expire 호출 → `SERVER_KEY_NOT_EXPIRE_USING_KEY` 예외**. |

### FR-007 — 인증 코드(ShareAuthCode) 발급/조회/갱신

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareAuthCodeService.add(dto) / `get(oid)` / `edit(dto)` |
| 설명 | 발급 시 `oid` 자동 생성. 갱신 시 `updateUser/updateTime` 자동. |
| 입력 | `ShareAuthCodeInput { userOid, userId, clientOid, clientId, sid, queryString, customInfo, expired, maxExpiredTime, expiredTime }` |
| 출력 | `ShareAuthCode.DTO`. |
| 실패 흐름 | (a) 발급 시 `userId` 누락 → `@NotNull` 위반 전파. (b) `expiredTime > maxExpiredTime` 시 위반 책임은 호출자(§4-NFR-101 참조). (c) 슬라이딩 만료 갱신·자동 마킹·청소는 호출자 책임. |

### FR-008 — 그룹(ShareGroup) 트리 관리

| 항목 | 내용 |
| --- | --- |
| 기능명 | `add/edit/remove/changeParentOrder/changeUseYn` |
| 설명 | 공유 그룹 변경 기준에 따라 일반 속성 수정과 트리 이동을 구분한다. 부모 변경과 자손 경로 갱신은 같은 트랜잭션에서 처리한다. |
| 입력 | 추가·수정은 `ShareGroupInput`, 이동은 `oid`·`parentOid`·`preOid`, 사용 여부는 `oid`·`useYn`을 받는다. |
| 출력 | 트리 변경 후 `ShareGroup.DTO`. |
| 실패 흐름 | 이동 대상·부모·앞 형제 누락은 `DATA_NOT_FOUND`, 순환 이동 또는 일반 수정으로 부모를 변경하면 `INVALID_STATUS`다. 활성 직계 자식이 있는 그룹의 삭제는 `HAS_CHILDREN`으로 거부한다. |

### FR-009 — 그룹(ShareGroup) 변경 이력 자동 기록

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareGroupEventListener.on → EventHistoryService.add |
| 설명 | 커밋 후 그룹 이벤트를 비동기로 처리한다. 대상 유형은 `ShareGroup`이며 버전은 이력 저장 시 확정한다. |
| 입력 | `ShareGroup.Event` |
| 출력 | `ShareHistory.DTO` row. |
| 실패 흐름 | 커밋 전 동기 발행 예외는 트리 변경을 취소한다. 커밋 후 직렬화나 이력 저장이 실패하면 트리 변경은 유지된다. |

### FR-010 — IP 필터(ShareIpFilter) 조회/변경

| 항목 | 내용 |
| --- | --- |
| 기능명 | `listIpFilter(entityType, entityOid)` / `listCommonIpFilter()` |
| 설명 | 비공통 IP는 매 요청 DB 직접 조회. 공통(`entityType=COMMON`) IP는 `ShareConst.CacheKey.COMMON_IP_PREFIX + compOid` 키로 L1 캐시 적재. |
| 입력 | 개별 조회는 `entityType`과 `entityOid`를 받는다. 공통 조회는 요청 컨텍스트의 회사 OID를 사용한다. |
| 출력 | `List<ShareIpFilter.DTO>`. |
| 캐시 미스 | 공통 IP 목록을 다시 조회한다. 공통 목록에 영향을 주는 변경은 FR-015에 따라 처리한다. |

### FR-011 — 변경 이력(ShareHistory) 롤백

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareHistoryService.rollback(oid, reason) |
| 설명 | 원본 이력 행을 잠그고 대상, 체크섬, 최신 버전과 중복 여부를 검증한다. 통과한 원본의 전후 값을 교환해 새 `ROLLBACK` 이력을 저장한다. `rollbackOid`는 원본 이력의 OID다. 버전은 JPA 저장 시 확정한다. |
| 입력 | `oid: String, reason: String` |
| 출력 | 원본 `ShareHistory.DTO`. |
| 실패 흐름 | 롤백 지원 대상의 원본 검증에 실패하면 이력 추가와 이벤트 발행을 생략한다. 발행과 후속 처리 실패는 NFR-103을 따른다. |

### FR-012 — 공유 객체 캐시 조회

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareSolidCacheInterService.get(key, clazz) |
| 설명 | ShareSolidCache에서 키로 값을 읽는다. 로컬 캐시를 함께 쓰는 경우의 책임은 호출 경로와 만료 단위를 따른다. |
| 입력 | `key: String`, `clazz: Class<T>` |
| 출력 | `Optional<T>`. 미스 시 `Optional.empty()`. |
| 실패 흐름 | (a) L2 읽기 실패 → 로그 error + `Optional.empty()`. (b) 역직렬화 실패 → 로그 error + `Optional.empty()`. |

### FR-013 — Config 변경 후 캐시 evict

등록·수정·삭제 서비스가 저장 후 도메인 이벤트를 발행한다. 공유 모델 캐시 리스너는 쓰기 트랜잭션이 커밋된 후 같은 JVM의 `cmObjectCache`에서 변경된 키만 동기적으로 제거한다. 키 생성 규칙을 조회와 무효화에 함께 사용한다. 운영 범위와 검증을 참조한다.

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareModelCacheListener.onConfig(event) |
| 설명 | 설정 맵 전체를 담은 `ShareConst.CacheKey.configMap(compOid)` 키를 제거한다. |
| 입력 | `ShareConfig.Event` |
| 출력 | 없음(부수효과). |
| 실패 흐름 | 롤백 시 캐시를 유지한다. 제거 실패는 경고로 남기며 이미 커밋한 변경을 취소하지 않는다. 값이 남아 있으면 만료 또는 제거 후 첫 캐시 미스에서 다시 읽는다. |

### FR-014 — Code 변경 후 캐시 evict

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareModelCacheListener.onCode(event) |
| 설명 | `ShareConst.CacheKey.shareCode(compOid, codeType)` 키만 제거한다. 유형을 변경하면 이전 유형과 새 유형의 키를 모두 제거한다. |
| 입력 | `ShareCode.Event` |
| 출력 | 없음. |
| 실패 흐름 | FR-013과 동일. |

### FR-015 — IpFilter(COMMON) 변경 후 캐시 evict

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareModelCacheListener.onIpFilter(event) |
| 설명 | 변경 전후 중 하나라도 `entityType=COMMON`이면 `ShareConst.CacheKey.commonIp(compOid)` 키를 제거한다. |
| 입력 | ShareIpFilter.Event |
| 출력 | 없음. |
| 실패 흐름 | FR-013과 동일. |

### FR-016 — 변경 이력 체크섬 검증

| 항목 | 내용 |
| --- | --- |
| 기능명 | `ShareHistoryChecksum.calculate(dto)` |
| 설명 | `actionType`, `targetType`, `targetOid`, `histBefore`, `histAfter`, `eventTime` 순서로 U+001F 구분자를 넣고 UTF-8 바이트의 SHA-256을 계산한다. null 문자열은 U+007C, null 시각은 0으로 표현한다. |
| 입력 | `ShareHistory.DTO` |
| 출력 | hex SHA-256 문자열. |
| 실패 흐름 | 롤백 전 원본의 재계산 값이 저장된 `histChecksum`과 일치하지 않거나 체크섬이 누락되면 `HASH_CODE_NOT_EQUAL`로 거부한다. |

### FR-017 — 변경 이력의 다음 버전 조회

| 항목 | 내용 |
| --- | --- |
| 기능명 | ShareEventHistoryInterService.getNextTargetVersion(targetType, targetOid) |
| 설명 | `now_share_history`에서 다음 버전의 예상값을 조회한다. 기존 이력이 없으면 1이다. 이 조회는 번호를 예약하지 않으며 이력 저장 전에 호출할 필요가 없다. |
| 입력 | `targetType: String, targetOid: String` |
| 출력 | `Integer`. |
| 실패 흐름 | DB 조회 실패 시 예외를 호출자에게 전달한다. |

### FR-018 — 외부 도메인 롤백 이벤트 발행

| 항목 | 내용 |
| --- | --- |
| 기능명 | DefaultShareHistoryService.rollback 내부의 RollbackEventInterService.prepare(dto) 및 저장 후 발행 |
| 설명 | 기본 구현은 `HrUser` 수정 이력의 변경 전 사용자 OID가 대상과 일치하는지 확인한다. 검증한 이벤트는 새 이력을 저장한 뒤 커밋 전에 발행한다. |
| 입력 | 원본 `ShareHistory.DTO` |
| 출력 | 없음(부수효과). |
| 실패 흐름 | 발행 중 예외와 커밋 후 처리 실패는 NFR-103을 따른다. |

### FR-019 — GraphQL Query/Mutation Endpoint

| 항목 | 내용 |
| --- | --- |
| 기능명 | now-share-webmvc-server GraphQL endpoint |
| 설명 | 모든 엔티티에 대해 Query(Mutation과 분리)와 Mutation Controller 제공. AbstractBaseMutationGqlController<DTO, Input, ID> 패턴. |
| 입력 | GraphQL Query/Mutation 변수. |
| 출력 | GraphQL Response. |
| 실패 흐름 | (a) 검증 실패 → `CmException` → GraphQL error 응답. (b) 권한/격리는 호출자 책임(§3-NFR-105). |

### FR-020 — 마이크로 서비스 모드 원격 Repository Endpoint

| 항목 | 내용 |
| --- | --- |
| 기능명 | `*RestRepositoryController` |
| 설명 | now-share-persistence-rest의 RestClient 호출에 응답. 마이크로 서비스 모드에서 다른 노드의 `now-share`가 원격 IPC로 접근 가능. |
| 입력 | HTTP Request (PathVariable, RequestBody) |
| 출력 | HTTP Response (DTO JSON). |
| 실패 흐름 | (a) 헤더의 `compOid`/`sessionId` 신뢰 책임은 호출 측. (b) 네트워크 실패 → `CmException` 전파. |

## 비기능적 요구사항

### NFR-101 — AuthCode 슬라이딩 만료는 호출자 책임

인증 코드(`ShareAuthCode`)의 슬라이딩 만료 갱신(`expiredTime` 재계산), 만료 자동 마킹(`expired='Y'`), 만료 row 일괄 청소는 `now-share`가 수행하지 않는다. 호출자(주로 `now-login`)가 인증 검증 시 매 요청 `expiredTime < now`를 비교하고, 발급 시 `expiredTime ≤ maxExpiredTime`을 보장해야 한다. 위반 책임은 호출자에게 있다.

### NFR-102 — 롤백 원본 검증과 호출자 책임

서비스는 원본의 존재, 수정 이력 여부, 대상 OID, 체크섬, 최신 버전, 재롤백 여부를 확인한다. 기본 발행 구현은 지원 대상과 변경 전 데이터를 검증한다.
- 원본의 `targetVersion`은 1 이상의 정수여야 한다.
- 같은 대상 유형·OID에 대해 같거나 높은 버전의 다른 이력이 있으면 `INVALID_STATUS`로 거부한다. 이벤트 시각은 최신 여부와 무관하다.
- 사용자의 복원 권한 및 업무상 복원 가능 여부는 호출자가 확인한다.
- 현재 업무 데이터와 `histAfter`의 일치 여부도 호출자가 별도로 확인한다.

### NFR-103 — 롤백 이벤트 발행과 후속 처리의 트랜잭션 경계

`prepare`가 반환한 발행 작업은 이력 커밋 전에 실행한다. 발행 중 런타임 예외가 발생하면 서비스는 NFR-209에 따라 기록하고 동일한 예외를 다시 던진다. 이력 트랜잭션이 취소되면 사용자 복원 콜백은 실행되지 않으며 같은 원본으로 재시도할 수 있다. 커밋 후 HrUserEventListener의 비동기 수정은 별도 트랜잭션에서 실행하므로 실패해도 이미 커밋한 이력은 남는다. 이 경우 같은 원본의 재요청은 `INVALID_STATUS`로 거부한다.

### NFR-104 — 서버 키 동시 활성 ≤ 1 불변식

`ShareServerKey`의 `compOid` × `keyType` 조합에서 동시에 `ENABLED` 상태인 row는 최대 1개다. 다중 활성 키 운영은 호출자 책임이며 위반 시 키 충돌/서명 검증 실패 책임은 호출자에게 있다. 신규 키는 `add()` 시점에 `itemStatus=DISABLED`로 생성되며 운영 진입은 `enable(oid, updateUser)`을 명시 호출해야 한다.

### NFR-105 — 권한/멀티테넌시 격리는 호출자 책임

`now-share`의 모든 도메인 Service, Inter Service, GraphQL Controller는 권한 검증과 멀티테넌시 격리를 수행하지 않는다. 호출자는 `CmRequestContext.compOid`가 신뢰된 값이며, 해당 compOid 안에서 사용자 권한이 검증된 상태라는 가정 하에 IPC를 호출해야 한다. 향후 `now-am`(권한 도메인)과의 통합 시 AOP 미들웨어(`TenantGuard`, `RoleGuard`)를 도입한다(2차 백로그).

### NFR-106 — 그룹 변경 이력 기록

DefaultShareGroupService는 트리 변경을 트랜잭션 안에서 처리한다. 커밋 후 ShareGroupEventListener는 등록(`ADD`), 수정(`EDIT`), 삭제(`REMOVE`), 경로 변경(`PATH_CHANGE`), 사용 여부 변경(`USE_YN_CHANGE`) 이벤트를 별도 트랜잭션에서 비동기로 처리한다. 수신한 이벤트마다 EventHistoryService.add를 한 번 호출한다. 그룹 목록은 캐시하지 않으므로 무효화할 항목이 없다.

### NFR-107 — 캐시 인터페이스 책임 경계는 호출자 인지

공유 캐시 계약에 따라 그룹·이름 기반 문자열과 객체 공유의 호출 경로를 구분한다. 문자열 키 인코딩은 구현에 맡긴다. 한 번만 읽을 값은 `removeAndGet`으로 소비한다.

### NFR-108 — 공유 캐시의 만료와 삭제

두 공유 인터페이스는 TTL을 밀리초로 받는다. 만료 시각의 경계에서 조회와 일괄 정리의 차이를 확인한다.

### NFR-109 — 1차 SRS 범위 감사 대상

`ShareHistory` row를 생성하는 도메인은 **`ShareGroup` 단일**이다. 그 외 7엔티티의 변경 이력은 1차 SRS에서 기록되지 않는다. 기존 설계의 "모든 변경 이력은 감사 대상" 정의는 2차 백로그(`FR-BACKLOG-201`) 완료 후 일괄 갱신하며, 1차 SRS가 우선 해석 기준이다.

### NFR-201 — 트랜잭션 경계

| 호출 | 트랜잭션 |
| --- | --- |
| `Default*Service.add/edit/remove` | `@Transactional`. 부모 lock은 부모 row에 한함. |
| DefaultShareGroupService.changeParentOrder | 대상 이동, 형제 순번 조정, 부모가 달라질 때 자손 경로 갱신을 한 트랜잭션에서 처리한다. |
| ShareGroupEventListener.on | 원래 트랜잭션을 커밋한 뒤 `@Async`와 `REQUIRES_NEW`로 이력을 기록한다. |
| ShareHistoryService.rollback | `@Transactional` 안에서 이력 추가와 발행을 수행한다. 사용자 리스너는 `AFTER_COMMIT`, `@Async`, `REQUIRES_NEW`로 실행한다. |
| FR-013~015 로컬 캐시 무효화 | ShareModelCacheListener가 `AFTER_COMMIT`에서 처리한다. 별도 비동기 작업이나 새 트랜잭션을 만들지 않는다. |
| ShareDbCacheService.removeAndGetValueByKey | 기존 트랜잭션에 참여한다. 잠금 획득 후 만료를 판정하며 롤백하면 삭제도 취소된다. |

### NFR-202 — 동시성 정책

- **미커밋 값 격리** — 설정·공통 코드·공통 IP의 캐시가 비어 있을 때 쓰기 트랜잭션에서 조회한 결과는 다른 요청과 공유하지 않는다. 롤백 후에는 커밋된 값만 조회되어야 한다.
- **캐시 키 결정** — 공통 코드와 IP 필터를 수정·삭제할 때 대상 행의 쓰기 잠금을 획득한 뒤 최신 유형을 확인하고 트랜잭션 종료까지 잠금을 유지한다.
- **공통 코드 등록 순번** — 단일 JVM에서 같은 스키마와 `codeType`의 등록은 트랜잭션 잠금을 공유한다. 직접 순번을 지정한 등록도 커밋·롤백까지 잠그므로 뒤따르는 자동 채번에 반영된다. 대기는 최대 10초다. 여러 JVM, 앞선 커밋을 볼 수 없는 스냅샷, 직접 지정한 중복 순번, 기존 행 수정과 직접 SQL에는 자동 순번의 중복 방지가 적용되지 않는다.
- **그룹 순번 잠금** — 공유 그룹을 추가하거나 이동할 때 목적지 부모가 있으면 해당 행을 잠근다. 루트에 추가하거나 루트 위치로 이동할 때는 스키마별 잠금으로 단일 JVM에서 트랜잭션 종료까지 순번 변경을 직렬화한다.
- **버전 경합** — 서버 키는 FR-005의 테넌트·키 유형별 채번 규칙을 따른다. 이력의 `targetVersion`은 단일 JVM 채번 규칙에 따라 JPA가 대상별 잠금 안에서 행당 한 번 조회해 확정한다.
- **롤백 동시성** — 원본 행을 `PESSIMISTIC_WRITE`로 잠그고 단일 JVM의 대상별 채번 잠금 안에서 재롤백과 최신 버전을 검사한다. 두 잠금은 트랜잭션 종료 시 해제한다. FR-017의 예상값 조회로 번호를 미리 예약하지 않는다.

### NFR-203 — 캐시 TTL 정책

| 캐시 키 | TTL 기본값 | 외부화 설정 | 출처 |
| --- | --- | --- | --- |
| `SHARE_CONFIG_MAP:<compOid>` | `cmObjectCache` | 관리자 캐시 설정 | DefaultShareModelInterService.getConfig |
| `SHARE_CODE:<compOid>:<codeType>` | `cmObjectCache` | 위와 동일 | DefaultShareModelInterService.getCodeMap |
| `COMMON_IP:<compOid>` | `cmObjectCache` | 위와 동일 | DefaultShareModelInterService.listCommonIpFilter |
| ShareSolidCache 직접 호출 | 생략 시 만료 없음 | `solidTtlMillis` | ShareSolidCacheInterService.put |
| `ShareDbCache` | `null` 또는 0 이하이면 만료 없음 | `ttlMillis` | SharePersistCacheInterService.set |

### NFR-204 — 보안 / 인증

- **인증 코드 저장** — `ShareAuthCode.queryString`은 길이 ≤ 2000자. `ShareAuthCode.customInfo`는 길이 ≤ 4000자. 평문 저장(코드 확인 필요). 호출자가 암호화 후 저장 권장.
- **서버 키 저장** — `ShareServerKey.privateKey`는 `KeyPairCryptor.toStr()`로 직렬화된 문자열. DB 평문 저장. 키 자체는 RSA 공개키/개인키 쌍.
- **GraphQL 스키마** — 모든 mutation/query는 인증된 세션 컨텍스트에서만 호출되어야 함. 인증 미들웨어는 2차 백로그.

### NFR-205 — 파일 저장 / 암호화 / 키 관리

- **암호화 라이브러리** — `com.nowone.cm.crypto.service.CryptoService`(RSA 키 페어 생성), `KeyPairCryptor`(키 ↔ 문자열 직렬화).
- **개인키 보호** — DB 평문 저장이지만 컬럼 자체가 보안 영역으로 분류. 네트워크 노출 방지를 위해 마이크로 서비스 모드에서 동일 VPC 내 통제 필수.
- **키 회전** — 호출자 책임(§3-NFR-104). 2차 백로그: `rotateKey(keyType)` 트랜잭션 메서드.
- **JWT/세션 토큰** — 본 SRS 범위 외(`now-login` 도메인 책임).

### NFR-206 — 성능 응답시간 목표 (SLO)

| 기능 | 목표 응답시간 (P95, 캐시 적중) | 목표 응답시간 (P95, 캐시 미스) |
| --- | --- | --- |
| `getConfig()` | ≤ 5ms | ≤ 50ms |
| `getCodeMap(codeType)` | ≤ 5ms | ≤ 50ms |
| `listIpFilter(entityType, entityOid)` | N/A(캐시 없음) | ≤ 100ms |
| `listCommonIpFilter()` | ≤ 5ms | ≤ 50ms |
| `add/edit` (단일 row) | N/A | ≤ 200ms |
| `rollback(oid, reason)` | N/A | ≤ 300ms |

본 SLO는 1차 구현 후 부하 테스트로 검증한다. 미충족 시 2차 백로그의 캐시 키 추가/쿼리 튜닝으로 대응한다.

### NFR-207 — 가용성

- 단일 프로세스 모드: 1차 SRS 범위에서 HA 미보장.
- 마이크로 서비스 모드: 로드밸런서 앞단 + 다중 노드 배포 가능. 세션/캐시 일관성은 `now-cm`의 캐시 추상화에 위임.
- 이력과 사용자 데이터의 트랜잭션 경계는 NFR-103을 따른다.

### NFR-208 — 확장성

- **세로 확장(Scale-up)**: JPA + DB 단일 인스턴스. 1차 SRS 범위에서 sharding 미보장.
- **가로 확장(Scale-out)**: 마이크로 서비스 모드에서 stateless API 서버 다중 배포 가능. 단, `CmRequestContext` 기반 세션 정보와 컴퍼니 격리는 호출자 측에서 보장.

### NFR-209 — 관측성 / 로깅

- 모든 변경 트랜잭션은 ShareGroupEventListener 같은 `@TransactionalEventListener(AFTER_COMMIT)` 후처리로 감사 로그를 남긴다.
- 캐시 evict 실패는 `WARN` 레벨 로그.
- 외부 이벤트 발행 실패는 `ERROR` 레벨 로그와 알람 대상이다. 롤백 발행 실패 로그에는 원본 이력 OID, 새 이력 OID, 예외 클래스만 기록한다. 알람 연동은 운영 환경에서 구성한다.
- `ShareGroup.Event.PATH_CHANGE`/`USE_YN_CHANGE` 이벤트는 외부 도메인에 알리지 않는다(§3-NFR-106).

## 핵심 사용자 시나리오 및 주요 흐름

각 시나리오는 **Actor → Trigger → Action → Result → Failure Mode** 5요소로 표현한다.

### US-001 — 관리자가 공통 설정을 변경한다

| 단계 | 내용 |
| --- | --- |
| Actor | 관리자 (GraphQL Mutation 호출자) |
| Trigger | 운영 환경에서 기능 플래그 변경 필요 |
| Action | GraphQL의 `shareConfig.edit`으로 설정을 변경한다. |
| Result | 설정을 저장하고 해당 로컬 캐시 키를 제거한다. 제거에 성공하면 다음 조회에서 새 값을 읽는다. |
| Failure | 대상 부재 또는 저장 실패 시 갱신을 완료하지 않는다. |

### US-002 — 다른 도메인이 공통 설정을 조회한다

| 단계 | 내용 |
| --- | --- |
| Actor | 임의 도메인 (ShareModelInterService 주입) |
| Trigger | 비즈니스 로직 수행 중 설정값 필요 |
| Action | `getConfig()`가 현재 회사의 `cmObjectCache`를 확인한다. 미스이면 활성 설정을 조회해 설정 ID와 값의 맵을 구성한다. |
| Result | `Map<String, String>` 반환. |
| Failure | (a) DB 조회 실패 → `CmException`. (b) 캐시 적재 실패 → 로그만, 빈 `Map` 반환. |

### US-003 — 관리자가 코드 그룹을 추가한다

| 단계 | 내용 |
| --- | --- |
| Actor | 관리자 |
| Trigger | UI에 새 코드 그룹 표시 필요 |
| Action | GraphQL의 `shareCode.add`로 코드를 등록한다. |
| Result | 코드를 추가한다. 캐시 미스 시 `getCodeMap(codeType)`이 활성 코드 목록을 다시 읽는다. |
| Failure | 저장 실패 시 변경 사항을 커밋하지 않는다. |

### US-004 — 시스템이 서버 키를 회전한다

| 단계 | 내용 |
| --- | --- |
| Actor | 키 회전 스케줄러/관리자 (외부 시스템) |
| Trigger | 키 만료 임박 또는 정기 회전 |
| Action | (1) `shareServerKeyAdd(input: { keyType: "SIGN" })` 호출. (2) 새 RSA 키 페어 생성, `keyVersion=N+1`, `itemStatus=DISABLED`. (3) `shareServerKeyEnable(newOid)` 호출. (4) 기존 활성 키의 `shareServerKeyExpire(oldOid)` 호출. |
| Result | `compOid` × `keyType` 활성 키 정확히 1개 유지. |
| Failure | (a) 동시 활성 키 2개 → 키 충돌/서명 검증 실패 책임은 호출자. (b) 활성 키 expire 시도 → `SERVER_KEY_NOT_EXPIRE_USING_KEY`. (c) 회전 순서 어긋남 → 신규 키만 활성 또는 둘 다 비활성 상태 발생 가능. |

### US-005 — 다른 도메인이 인증 코드를 발급한다

| 단계 | 내용 |
| --- | --- |
| Actor | `now-login` 또는 다른 도메인 |
| Trigger | 사용자 로그인 성공 후 세션 토큰 필요 |
| Action | (1) ShareAuthCodeService.add(dto) 호출. (2) `oid` 자동 생성. (3) `userId` 필수, 나머지 부가 정보 입력. (4) `expiredTime ≤ maxExpiredTime` 보장 책임은 호출자. |
| Result | 토큰 row 생성. 추후 `get(oid)`로 조회 가능. |
| Failure | (a) `expiredTime > maxExpiredTime` → 책임은 호출자. (b) 슬라이딩 갱신/만료 청소 미수행 → 호출자가 별도 정책 운영. |

### US-006 — 인증 도메인이 토큰을 검증한다

| 단계 | 내용 |
| --- | --- |
| Actor | `now-login` |
| Trigger | 매 요청마다 토큰 검증 |
| Action | (1) ShareAuthCodeInterService.get(oid) 호출. (2) 반환된 DTO의 `expiredTime < now` 비교. (3) 만료 시 호출자가 재발급/로그아웃 처리. |
| Result | 인증 성공/실패 판정. |
| Failure | (a) row 부재 → 인증 실패. (b) 슬라이딩 갱신 미수행 → 만료 임박 토큰 사용 가능(보안 위험, 호출자 책임). |

### US-007 — 관리자가 공유 그룹을 추가한다

| 단계 | 내용 |
| --- | --- |
| Actor | 관리자 |
| Trigger | 기존 그룹 아래에 하위 그룹 추가 |
| Action | `shareGroup.add`가 부모를 잠그고 경로와 순번을 계산한 뒤 저장하고 `ADD`를 발행한다. |
| Result | 그룹을 커밋하면 리스너가 별도 트랜잭션에서 변경 이력을 기록한다. |
| Failure | 지정한 부모가 없거나 잠금 획득에 실패하면 그룹을 추가하지 않는다. 이력 실패의 영향은 FR-009를 따른다. |

### US-008 — 공유 그룹을 이동하거나 재정렬한다

| 단계 | 내용 |
| --- | --- |
| Actor | 관리자 |
| Trigger | 그룹 분류나 표시 순서 변경 |
| Action | 부모와 위치 지정에 따라 `shareGroup.changeParentOrder`를 호출한다. |
| Result | 부모 변경 시 자손 경로·깊이를 갱신하고 `PATH_CHANGE`를 발행한다. 같은 부모에서 순서만 바꾸면 해당 이벤트를 발행하지 않는다. |
| Failure | 이동 검증 실패는 FR-008을 따른다. |

### US-009 — 공유 그룹을 비활성화한다

| 단계 | 내용 |
| --- | --- |
| Actor | 관리자 |
| Trigger | 특정 그룹과 하위 그룹 사용 중단 |
| Action | `shareGroup.changeUseYn`에 해당 그룹 OID와 `N`을 전달한다. |
| Result | 상태가 변경되면 자신과 하위 그룹을 비활성화하고 대상 그룹의 `USE_YN_CHANGE`를 발행한다. |
| Failure | 서비스는 대상이 없으면 `null`, 이미 같은 상태이면 기존 DTO를 반환한다. 두 경우 모두 변경 이벤트가 없다. |

### US-010 — 다른 도메인이 IP 필터로 차단한다

| 단계 | 내용 |
| --- | --- |
| Actor | 다른 도메인 진입점 |
| Trigger | API 요청 |
| Action | (1) `shareModelInterService.listIpFilter(entityType, entityOid)` 호출(비공통). (2) `List<ShareIpFilter.DTO>` 반환. (3) 호출자가 client IP와 매칭하여 ALLOW/DENY 판정. (4) 공통 IP는 `listCommonIpFilter(compOid)` 호출로 캐시된 결과 사용. |
| Result | 접근 허용/차단. |
| Failure | (a) row 없음 → 기본 정책(허용 또는 차단)은 호출자 정책. (b) 무효화 실패 시 만료 또는 제거 전까지 이전 값이 반환될 수 있다. |

### US-011 — 관리자가 사용자 변경의 복원을 요청한다

| 단계 | 내용 |
| --- | --- |
| Actor | 관리자 (신뢰된 시스템) |
| Trigger | 복원할 사용자 수정 이력과 변경 전 사용자 정보를 확인한다. |
| Action | 호출자가 NFR-102를 확인한 뒤 롤백 요청 예제에 사용자 수정 이력 OID를 전달한다. |
| Result | 원본 이력이 반환된다. 커밋 후 사용자 수정이 별도로 실행되므로 실제 반영 여부는 사용자 조회로 확인한다. |
| Failure | 미지원 대상 및 중복 요청은 새 이력 없이 거부한다. 이력 트랜잭션을 취소하면 사용자 복원은 실행되지 않는다. |

### US-012 — 다른 도메인이 공유 객체를 저장하고 읽는다

| 단계 | 내용 |
| --- | --- |
| Actor | 임의 도메인 |
| Trigger | DB 직접 조회 비용 절감 |
| Action | ShareSolidCacheInterService.put으로 객체를 저장하고 같은 키와 대상 클래스로 `get`을 호출한다. |
| Result | 값이 있으면 요청 타입으로 변환해 반환한다. 미스일 때 원본 조회는 호출자가 결정한다. |
| Failure | 읽기·역직렬화 실패는 FR-012를 따른다. 직렬화 오류와 저장 오류의 차이는 공유 캐시 계약을 참조한다. |

### US-013 — 마이크로 서비스 모드에서 원격 IPC 한다

| 단계 | 내용 |
| --- | --- |
| Actor | 다른 노드의 `now-share` 클라이언트 |
| Trigger | 다른 노드에서 데이터 필요 |
| Action | (1) ShareXxxRestRepository.getValueByKey(key) 호출. (2) RestClient가 ShareXxxRestRepositoryController로 HTTP 요청. (3) 헤더의 `compOid`/`sessionId` 신뢰. (4) Controller가 JPA Repository 호출 후 DTO 반환. (5) 클라이언트가 DTO 역직렬화. |
| Result | 원격 데이터 획득. |
| Failure | (a) 네트워크 실패 → `CmException`. (b) 헤더 변조 → 데이터 노출 책임은 호출 측 신뢰 모델. |

## 도메인 데이터 모델 및 인티그리티 제약조건

### ER 다이어그램 (개념 모델)

```
                    ┌──────────────────────────────────────────┐
                    │           ShareHistory (변경 이력)         │
                    │  targetType + targetOid → 모든 엔티티 참조  │
                    │  rollbackOid → 다른 ShareHistory 참조     │
                    └──────────────────────────────────────────┘
                                       ▲
                                       │ (targetType=)
   ┌────────────┬────────────┬─────────┴──────┬────────────┬──────────────┬──────────────┐
   │ ShareConfig│ ShareCode  │ ShareServerKey │ ShareAuthCode│ ShareGroup   │ ShareIpFilter│
   │ (공통 설정)│ (공통 코드)│ (서버 키)      │ (인증 코드)   │ (트리 그룹)  │ (IP 필터)   │
   │ compOid   │ compOid   │ compOid       │ compOid      │ compOid      │ compOid      │
   └────────────┴────────────┴────────────────┴──────────────┴──────────────┴──────────────┘

   ┌──────────────────────┐    ┌──────────────────────┐
   │ ShareSolidCache      │    │ ShareDbCache         │
   │ 공유 객체 저장        │    │ 그룹별 문자열 저장     │
   │ cacheGroup, cacheKey │    │ cacheGroup, cacheKey │
   └──────────────────────┘    └──────────────────────┘
```

- `ShareHistory`는 다른 엔티티를 **외래 키 없이** 참조한다. `targetType`(문자열) + `targetOid`(문자열)만 보관. 의도적 결합도 절충.
- 두 캐시의 논리 키는 테이블별 `cacheKey`다. `cacheGroup`은 그룹 삭제 태그다.

### 엔티티별 인티그리티 제약

각 제약은 코드(`@Column(length, nullable)`, `@NotNull`, `@Size`, `@Index`)에서 직접 도출.

#### ShareConfig (`now_share_config`)

| 컬럼 | 타입 | 제약 | 의미 |
| --- | --- | --- | --- |
| `oid` | VARCHAR(50) | PK, NOT NULL, 1~50자 | 도메인 객체 식별자 |
| `comp_oid` | VARCHAR(50) | NOT NULL, 1~50자 | 테넌트 식별자 |
| `config_id` | VARCHAR(50) | NOT NULL, 1~50자 | 도메인 키 (lookup 단위) |
| `config_group` | VARCHAR(50) | NOT NULL, 1~50자 | 설정 그룹 분류 |
| `config_title` | VARCHAR(250) | NOT NULL, 1~250자 | 사람용 제목 |
| `config_value` | VARCHAR(4000) | NOT NULL, 1~4000자 | 설정 값 |
| `item_status` | (AbstractEntity) | - | ENABLED/DISABLED/REMOVED |
| `insert_user/update_user/delete_user` | VARCHAR(100) | - | 작업자 |
| `insert_time/update_time/delete_time` | Long (epoch millis) | - | 작업 시각 |

**유니크 제약(권장)**: `(comp_oid, config_id)` 단위로 활성 row 1개. 코드에 명시적 `@UniqueConstraint` 부재, 호출자 책임.
**불변식**: `config_value`는 4000자 이하. NULL 금지.
**외래 키**: 없음.

#### ShareCode (`now_share_code`)

| 컬럼 | 타입 | 제약 | 의미 |
| --- | --- | --- | --- |
| `oid` | VARCHAR(50) | PK, NOT NULL, 1~50자 | 도메인 객체 식별자 |
| `comp_oid` | VARCHAR(50) | NOT NULL | 테넌트 식별자 |
| `code_type` | VARCHAR(20) | NOT NULL, 1~20자 | 코드 그룹 |
| `code` | VARCHAR(200) | NOT NULL, 1~200자 | 코드 값 |
| `code_name` | VARCHAR(200) | NOT NULL, 1~200자 | 표시명 |
| `code_note` | VARCHAR(2000) | nullable, ≤2000자 | 보조 설명 |
| `sort_order` | Long | nullable | 표시 정렬 순서 |
| `item_status` | (AbstractEntity) | - | 활성 여부 |
| 감사 컬럼 | - | - | (위와 동일) |

**유니크 제약(권장)**: `(comp_oid, code_type, code)` 단위로 활성 row 1개.
**불변식**: `code_name` 200자 이하.
**외래 키**: 없음.

#### ShareServerKey (`now_share_server_key`)

| 컬럼 | 타입 | 제약 | 의미 |
| --- | --- | --- | --- |
| `oid` | VARCHAR(50) | PK, NOT NULL, 1~50자 | 키 식별자 |
| `key_type` | VARCHAR(20) | NOT NULL | 키 용도(SIGN/ENCRYPT) |
| `public_key` | VARCHAR(2000) | NOT NULL | PEM/base64 직렬화 |
| `private_key` | VARCHAR(4000) | NOT NULL | PEM/base64 직렬화 |
| `key_version` | Integer | - | 회전 버전 |
| `expired` | VARCHAR(1) | - | Y/N |
| `expired_time` | Long | - | 만료 epoch millis |
| `item_status` | (AbstractEntity) | - | DISABLED/ENABLED/EXPIRED |

**유일성** — DBML은 테넌트별 DB에 `(key_type, key_version)` 유일 인덱스를 정의한다. JPA 엔티티는 기본 키만 선언하므로 배포 DB의 인덱스 적용 여부는 별도로 확인한다.
**불변식** — §3-NFR-104에 따라 같은 테넌트의 `key_type`별 동시 활성 키는 최대 1개다.
**외래 키**: 없음.

#### ShareAuthCode (`now_share_auth_code`)

| 컬럼 | 타입 | 제약 | 의미 |
| --- | --- | --- | --- |
| `oid` | VARCHAR(50) | PK, NOT NULL, 1~50자 | 토큰 식별자 |
| `comp_oid` | VARCHAR(50) | NOT NULL | 테넌트 식별자 |
| `user_oid` | VARCHAR(50) | nullable | 사용자 OID |
| `user_id` | VARCHAR(100) | NOT NULL, 1~100자 | 사용자 ID |
| `client_oid` | VARCHAR(50) | nullable | 클라이언트 OID |
| `client_id` | VARCHAR(250) | nullable, ≤250자 | 클라이언트 ID |
| `sid` | VARCHAR(100) | nullable, ≤100자 | 세션 ID |
| `query_string` | VARCHAR(2000) | nullable, ≤2000자 | 발급 시점 쿼리 |
| `custom_info` | VARCHAR(4000) | nullable, ≤4000자 | 부가 정보 |
| `expired` | VARCHAR(1) | nullable | Y/N |
| `max_expired_time` | Long | - | 절대 만료 상한 |
| `expired_time` | Long | - | 슬라이딩 만료 |
| `insert_time` | (AbstractEntity) | - | 발급 시각 |

**유니크 제약**: 없음. `oid`만 unique.
**불변식**: §3-NFR-101 — 발급 시 `expired_time ≤ max_expired_time` 보장 책임은 호출자.
**외래 키**: 없음.

#### ShareGroup (`now_share_group`, AbstractTreeEntity 상속)

| 컬럼 | 타입 | 제약 | 의미 |
| --- | --- | --- | --- |
| `oid` | VARCHAR(50) | PK, NOT NULL, 1~50자 | 노드 식별자 |
| `parent_oid` | VARCHAR(50) | nullable, INDEXED | 부모 노드 OID |
| `group_type` | VARCHAR(50) | NOT NULL, 1~50자 | 그룹 분류 |
| `group_name` | VARCHAR(100) | NOT NULL, 1~100자 | 표시명 |
| `group_id` | VARCHAR(50) | nullable, ≤50자 | 도메인 키 |
| `group_note` | VARCHAR(250) | nullable, ≤250자 | 보조 설명 |
| `sort_order` | Long | - | 정렬 순서 |
| `full_path` | VARCHAR(500) | nullable | 루트에서 자신까지의 OID 경로 |
| `node_depth` | Integer | (CmmTree) | 트리 깊이 |
| `first_str/second_str/third_str` | VARCHAR(250) | nullable, ≤250자 | 확장 슬롯 |
| `item_status` | (AbstractEntity) | - | 활성 여부 |
| 감사 컬럼 | - | - | (위와 동일) |

**인덱스**: `idx_now_share_group_parent_oid (parent_oid)`.
**설계 제약** — 그룹 DBML에 형제 순번과 그룹 유형·ID의 유일성을 정의한다. JPA 매핑과 실제 배포 DDL은 별도로 확인한다.
**불변식**:
- 루트 행의 `parent_oid`는 `NULL`이고 깊이는 0이다.
- 부모 변경 시 `node_depth`/`full_path` 일관성 보존(트랜잭션 내 `updateChildrenPath`).
- 순환 참조 금지.

#### ShareIpFilter (`now_share_ip_filter`)

| 컬럼 | 타입 | 제약 | 의미 |
| --- | --- | --- | --- |
| `oid` | VARCHAR(50) | PK, NOT NULL, 1~50자 | 필터 식별자 |
| `comp_oid` | VARCHAR(50) | NOT NULL | 테넌트 식별자 |
| `entity_oid` | VARCHAR(50) | nullable | 적용 대상 OID |
| `entity_type` | VARCHAR(20) | NOT NULL, 1~20자 | 적용 대상 타입 (COMMON, USER, GROUP 등) |
| `ip_title` | VARCHAR(250) | NOT NULL, 1~250자 | 관리용 제목 |
| `ip_value` | VARCHAR(100) | NOT NULL, 1~100자 | IP 또는 CIDR |
| `ip_type` | VARCHAR(20) | NOT NULL, 1~20자 | IPv4/IPv6 등 |
| `access_type` | VARCHAR(20) | NOT NULL, 1~20자 | ALLOW/DENY |
| `item_status` | (AbstractEntity) | - | 활성 여부 |
| 감사 컬럼 | - | - | (위와 동일) |

**유니크 제약(권장)**: `(comp_oid, entity_type, entity_oid, ip_value)` 단위로 활성 row 1개.
**불변식**: `entity_type=COMMON`이면 `entity_oid`는 NULL 또는 무시. 호출자 정책.

#### ShareDbCache / ShareSolidCache (`now_share_db_cache`, `now_share_solid_cache`)

두 캐시는 같은 JPA 매핑을 사용한다. TTL은 입력값이며 저장 시 절대 만료 시각으로 변환한다.

| 컬럼 | 타입 | 제약 | 의미 |
| --- | --- | --- | --- |
| `cache_id` | BINARY(16) | PK, NOT NULL | 캐시 행 식별자 |
| `cache_group` | VARCHAR(50) | NOT NULL | 마지막 기록자의 그룹 삭제 태그 |
| `cache_key` | VARBINARY(512) | NOT NULL, UNIQUE | 키 바이트 |
| `key_hash` | Long | - | cache_key의 xx3 64-bit 파생 해시. 비유일 조회 보조 인덱스이며 단독 유일성이 아니다. |
| `cache_value` | BLOB | NOT NULL | 값 바이트 |
| `byte_size` | Long | NOT NULL | 값의 바이트 수 |
| `expires_at` | Long | - | 만료 epoch millis |
| `insert_time` | Long | NOT NULL | 저장 시각(epoch 밀리초) |

**유니크 제약**: `cache_key` 단독 unique. 캐시 키당 1행을 보장하며, `key_hash`는 비유일 조회 보조 인덱스일 뿐이고 `cache_group`은 키에서 제외된다.
**불변식**:
- `expires_at`이 `NULL`이면 만료되지 않는다.
- upsert는 `cache_group`을 마지막 기록자의 그룹으로 갱신한다.
- `removeByGroup(group)`은 현재 해당 그룹 태그가 붙은 행만 삭제한다.
- 읽기 시점 조회는 `(key_hash, cache_key)`를 함께 조건으로 사용해, 두 키가 같은 해시를 공유해도 단일 행을 반환한다.

#### ShareHistory (`now_share_history`)

| 컬럼 | 타입 | 제약 | 의미 |
| --- | --- | --- | --- |
| `oid` | VARCHAR(50) | PK, NOT NULL, 1~50자 | 이력 식별자 |
| `session_id` | VARCHAR(100) | NOT NULL, 1~100자 | 세션 ID |
| `request_id` | VARCHAR(100) | NOT NULL, 1~100자 | 요청 ID |
| `request_seq` | Integer | - | 요청 내 순번 |
| `client_oid` | VARCHAR(50) | nullable | 클라이언트 OID |
| `event_time` | Long | - | epoch millis |
| `actor_user_oid` | VARCHAR(50) | nullable | 행위자 OID |
| `actor_client_ip` | VARCHAR(50) | nullable | 행위자 IP |
| `actor_user_agent` | VARCHAR(250) | nullable | 행위자 UA |
| `action_type` | VARCHAR(50) | NOT NULL, 1~50자 | ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE/ROLLBACK |
| `target_type` | VARCHAR(50) | NOT NULL, 1~50자 | 대상 엔티티 타입 |
| `target_oid` | VARCHAR(50) | nullable | 대상 OID |
| `target_key1` | VARCHAR(250) | nullable | 보조 식별 키 1 |
| `target_key2` | VARCHAR(250) | nullable | 보조 식별 키 2 |
| `target_version` | Integer | - | 대상 버전 |
| `hist_summary` | VARCHAR(500) | nullable | 요약 |
| `hist_reason` | VARCHAR(500) | nullable | 변경 사유 |
| `hist_before` | LONG32VARCHAR | - | 변경 전 JSON 스냅샷 |
| `hist_after` | LONG32VARCHAR | - | 변경 후 JSON 스냅샷 |
| `hist_system` | VARCHAR(20) | nullable | 시스템 코드 |
| `hist_checksum` | VARCHAR(100) | NOT NULL, ≤100자 | SHA-256 hex |
| `rollback_oid` | VARCHAR(50) | nullable | 롤백 시 원본 OID |
| `first_str/second_str/third_str` | VARCHAR(250) | nullable | 확장 슬롯 |
| `insert_user` | VARCHAR(100) | - | 작업자 |
| `insert_time` | Long | - | 생성 시각 (기본 `DateUtil.currentTime()`) |

**유일성** — DBML은 요청 ID·순번과 대상 유형·OID·버전의 복합 유일 인덱스를 정의한다. 이력 엔티티는 기본 키만 선언한다. 배포 DB에는 별도로 인덱스 적용 여부를 확인한다.
**불변식**:
- 체크섬의 필드 순서와 구분자는 FR-016을 따른다.
- 변경 전후의 JSON 문자열 자체를 사용하므로 필드 순서나 공백이 달라지면 체크섬도 달라질 수 있다.
- `rollback_oid`는 `actionType=ROLLBACK`일 때만 의미 있음.

### 인덱스 정책

| 인덱스 | 대상 | 효과 |
| --- | --- | --- |
| `idx_now_share_group_parent_oid` | `now_share_group(parent_oid)` | 트리 자식 조회 가속 |
| 기본 키 | 두 캐시는 `cache_id`, 그 외는 `oid` | 행 조회 |
| (권장) `(comp_oid, config_id)` | `now_share_config` | Config 도메인 키 조회 |
| (권장) `(comp_oid, code_type, code)` | `now_share_code` | 코드 그룹 조회 |
| `(target_type, target_oid, target_version)` | `now_share_history` 설계 인덱스 | 같은 대상의 최신 버전 조회 |
| `(cache_key)` unique | `now_share_db_cache`, `now_share_solid_cache` | 캐시 키 조회(논리 키) |
| `(key_hash)` | `now_share_db_cache`, `now_share_solid_cache` | 해시 우선 조회 보조(비유일) |

### 트랜잭션 무결성

- **원자성** — 그룹 이동과 자손 갱신은 NFR-201의 서비스 트랜잭션에서 처리한다.
- **일관성(Consistency)** — `histChecksum` 검증(§2-FR-016), `compOid` × `keyType` 활성 키 ≤ 1(§3-NFR-104), 트리 부모-자식 depth 일관성.
- **격리성** — NFR-202의 잠금 범위를 적용한다. 일회성 소비는 행 잠금과 재시도를 따른다.
- **내구성** — 커밋 후 처리에 실패해도 먼저 커밋된 행은 유지된다. 이력 또는 업무 복원 결과는 별도로 확인한다.

## 도메인 예외 코드 (1차 확정)

| 코드 | 발생 조건 | 발생 위치 |
| --- | --- | --- |
| `DATA_NOT_FOUND` | 조회/수정 대상 row 부재 | DefaultShareServerKeyService.enable/expire 등 |
| `SERVER_KEY_NOT_EXPIRE_USING_KEY` | 활성 상태(`ENABLED`)인 키의 `expire()` 호출 | DefaultShareServerKeyService.expire() |
| `JSON_SYNTAX_ERROR` | 이력 JSON 처리 오류 | DefaultEventHistoryService 등 |
| `CRYPTO_GENERATE_FAILED` | RSA 키 페어 생성 실패 | DefaultShareServerKeyService.add() |
| `CACHE_WRITE_FAILED` (백로그) | L2 캐시 적재 실패 | (현재는 로그만, 향후 예외화 가능) |

`expire()` 호출 시점에 이미 만료된 키, `enable()` 호출 시점에 이미 활성/만료된 키는 예외 없이 **no-op**으로 종료한다.

## 요구사항 추적 매트릭스

| 요구사항 ID | 관련 코드/GraphQL | 비고 |
| --- | --- | --- |
| FR-001 | DefaultShareModelInterService.getConfig | 이미 구현됨 |
| FR-002 | DefaultShareConfigService.edit, ShareConfigMutationGqlController | 이미 구현됨 |
| FR-003 | DefaultShareModelInterService.getCodeMap | 이미 구현됨 |
| FR-004 | DefaultShareCodeService.edit | 이미 구현됨 |
| FR-005 | DefaultShareServerKeyService.add | 이미 구현됨 |
| FR-006 | DefaultShareServerKeyService.enable/expire | 이미 구현됨 |
| FR-007 | DefaultShareAuthCodeService.add/get/edit | 이미 구현됨 |
| FR-008 | DefaultShareGroupService 전체 | 이미 구현됨 |
| FR-009 | ShareGroupEventListener.on → EventHistoryService.add | 커밋 후 이력 기록 |
| FR-010 | DefaultShareIpFilterService.list, DefaultShareModelInterService.listCommonIpFilter | 이미 구현됨 |
| FR-011 | DefaultShareHistoryService.rollback | 원본 행 잠금, 원본 검증 및 재롤백 차단 |
| FR-012 | DefaultShareSolidCacheInterService.get/put | 이미 구현됨 |
| FR-013 | ShareModelCacheListener.onConfig | 설정 맵 제거 |
| FR-014 | ShareModelCacheListener.onCode | 변경 전후 코드 유형별 제거 |
| FR-015 | ShareModelCacheListener.onIpFilter | 공통 IP 목록 변경 시 제거 |
| FR-016 | `ShareHistoryChecksum.calculate` | 롤백 전 원본 체크섬 대조 |
| FR-017 | ShareHistoryRepository.getNextTargetVersion | 이미 구현됨 |
| FR-018 | DefaultRollbackEventInterService.prepare | 기본 구현은 `HrUser` 수정 이력만 허용 |
| FR-019 | `*GqlController` | 이미 구현됨 |
| FR-020 | `*RestRepositoryController` | 이미 구현됨 |
| NFR-101~109 | §3 참조 | 정책 명세 |
| NFR-201~209 | §3 참조 | 운영 명세 |

## 백로그 (2차 이후)

| ID | 제목 | 우선순위 후보 |
| --- | --- | --- |
| **FR-BACKLOG-201** | 그룹 외 7개 엔티티의 감사 이력 연동. FR-013~015의 캐시 전용 이벤트는 감사 대상에서 제외한다. | 상 |
| **FR-BACKLOG-202** | 현재 업무 데이터와 `histAfter`의 일치 검증 | 중 |
| **FR-BACKLOG-203** | `rotateKey(keyType)` 트랜잭션 메서드 (신규 키 생성 + enable + 이전 활성 키 expire) | 중 |
| **FR-BACKLOG-204** | `ShareAuthCode` 만료 자동화(`onRead` 슬라이딩 갱신 + 청소 스케줄러) | 중 |
| **FR-BACKLOG-205** | `now-am` 기반 권한/테넌트 AOP 미들웨어(`TenantGuard`, `RoleGuard`) | 상 |
| **FR-BACKLOG-206** | Kafka/RabbitMQ 외부 발행 채널 | 하 |
| **FR-BACKLOG-207** | SharePersistCacheInterService → ShareSolidCacheInterService 통합 | 하 |
| **FR-BACKLOG-208** | `ShareGroup` 자식 path 변경 외부 발행 | 하 |
| **NFR-BACKLOG-301** | GLOSSARY/GLOSSARY 정합성 갭 1차 SRS 기준으로 갱신 | 상 |
| **NFR-BACKLOG-302** | DB 유니크 제약식 추가(`ShareConfig`/`ShareCode`/`ShareGroup`/ShareIpFilter/`ShareServerKey`) | 상 |
