---
type: Requirements
title: "회사 도메인 요구"
description: "회사 도메인의 제품 범위와 회사 관리 기능, 이관 시점의 수락 조건을 정리한다."
tags: [요구사항, 회사, 도메인]
---
# 회사 · 도메인 요구

[요구 색인](README.md) · [구현 패턴](../design/patterns.md) · [검증](../review/checks.md)

`now-corp` · 이관 시점의 범위와 검증 조건이다. 설계안·보류·과거 판정은 현행 구현의 증거로 사용하지 않는다.

## 제품 범위

### 포함 범위 (In-Scope)

이번 범위는 `now-corp` 도메인의 표준 MSA 14모듈 셋과 3종 핵심 엔티티, 그리고 이를 외부에 노출하는 1종 InterService 제공에 집중한다.

- **회사 (CorpCompany) — 테넌트 원천 정보**
  - `compName`/`compId`/`groupOid`/`compNote`/`userCount`
  - 구독 모델: `subscribeYn` + `subscribeTime` + `unsubscribeTime`
  - `firstStr`/`secondStr`/`thirdStr` — 도메인 확장 슬롯
  - `compId → compOid` 매핑은 CorpCompanyRepository.getOid(compId)로 조회

- **회사 조직 (CorpGroup) — 트리형 그룹**
  - `groupType`/`groupId`/`groupName`/`groupNote`
  - `parentOid`/`fullPath`/`nodeDepth`/`sortOrder` — `CmmTree` 상속, 자기참조 트리
  - `sortOrder` 형제 정렬 보정 (`updateChildSortOrder`/`updateRootSortOrder`)
  - PESSIMISTIC_WRITE 부모 lock (`findByOidForUpdate`)
  - 트리 이동(`changeParentOrder`) 시 `depthOffset` 계산으로 자식 `fullPath`/`nodeDepth` 일괄 갱신

- **회사 스키마 (CorpSchema) — 운영 스키마 매핑**
  - `compOid`/`schemaId`/`schemaTitle`/`sortOrder`/`itemStatus`
  - 활성 매핑 1건 조회 (`getFirst`) + 전체 매핑 일괄 조회 (`list`)

- **외부 노출 인터페이스 (InterService 1종)**
  - CorpModelInterService — `getCompany(compOid)` / `getSchemaMap()` / `getSchema(compOid)`
  - 모든 메서드는 Solid Cache(=CmSolidCache) 우선 조회 후 DB fallback

- **회사 lifecycle (CorpCompanyService)**
  - `add`/`edit`/`remove`/`getById(compId)`/`getOid(compId)`
  - 모든 변경은 `CorpCompany.Event`(ADD/EDIT/REMOVE) 발행
  - **row 하드 삭제 금지**: `remove`는 `itemStatus=REMOVED`로 처리

- **조직 lifecycle (CorpGroupService)**
  - `add`/`edit`/`remove`
  - `changeParentOrder(oid, parentOid, preOid)` — 부모 lock + `groupType` 일치 검증 + `depthOffset` 보정 + `PATH_CHANGE` 이벤트
  - `changeUseYn(oid, useYn)` — 자기 + 하위 트리 일괄 토글 + `USE_YN_CHANGE` 이벤트

- **스키마 lifecycle (CorpSchemaService)**
  - `add`/`edit`/`remove`
  - 모든 변경은 `CorpSchema.Event`(ADD/EDIT/REMOVE) 발행

- **표준 MSA 모듈 셋 (14종 + 멀티 스키마 Entity 변형)**
  - now-corp-cmm, now-corp-service/`-default`
  - now-corp-inter/`-inter-default`
  - now-corp-persistence/`-persistence-jpa`/`-persistence-rest`/`-persistence-rest-controller`
  - now-corp-graphql-service/`-graphql-service-default`/`-graphql-service-default-controller`
  - now-corp-webmvc/`-now-corp-webmvc-server`
  - **멀티 스키마 PostgreSQL 운영 모드**용 추가 Entity 모듈:
    - now-corp-persistence-jpa-entity — `@Table(schema="public_schema")` 미적용
    - now-corp-persistence-jpa-entity-schema — `@Table(schema="public_schema")` 적용

- **GraphQL 도메인 API**
  - 엔티티별 `get/list/listWithPage/count/countAll` Query
  - 엔티티별 `add/edit/remove` Mutation + `CorpGroup` 전용 `changeParentOrder`/`changeUseYn`
  - 통합 진입점: `now-corp-webmvc-server/src/main/resources/graphqlall/`(`root.schema.graphqls`, `common.graphqls`) + 게이트 패턴(`corpCompany.add` 등)

- **도메인 이벤트 (`targetType` 매핑)**
  - `CorpCompany`: `ADD`/`EDIT`/`REMOVE`
  - `CorpGroup`: `ADD`/`EDIT`/`REMOVE`/`PATH_CHANGE`/`USE_YN_CHANGE`
  - `CorpSchema`: `ADD`/`EDIT`/`REMOVE`

- **캐시**
  - Spring Cache: `CorpConst.CORP_CACHE_NAME = "CorpModelCache"` (회사/조직/스키마 단건 조회)
  - Solid Cache: `corpCompanySolidCache`(회사 단건), `stringSolidCache`(스키마 맵 + 회사별 스키마)
  - 캐시 키: `CORP_COMP_SCHEMA_MAP`(전체 맵), `CORP_COMP_SCHEMA_MAP.{compOid}`(회사별 단건)

### 제외 범위 (Out-of-Scope)

- **인증/세션/토큰 발급 자체** — `now-login` 도메인의 책임이며, `now-corp`는 회사 원천 정보만 다룬다.
- **사용자/부서 마스터 자체** — `now-hr` 도메인의 책임이며, `now-corp`는 회사↔사용자/부서 식별자(`compId`/`groupOid`)만 보관한다. 사용자-회사 관계, 사용자-부서 관계는 보관하지 않는다.
- **역할·메뉴·접근 권한 모델** — `now-am` 책임이며, `now-corp`는 "어떤 회사가 어떤 조직/스키마를 가지는가"만 보장한다.
- **콘텐츠·AI 자원** — `now-cms`/`now-ai` 책임이며 `now-corp`와 분리한다.
- **UI/화면 템플릿** — now-cm-webui의 공통 템플릿과 도메인 화면은 각 도메인 책임이며, `now-corp` 자체 관리 화면이 필요한 경우 도메인 화면에서 별도 구현한다.
- **회사/조직/스키마 변경 이력 자체의 영속화** — `now-share`의 `ShareHistory`/ShareEventHistoryInterService를 통해 기록된다. `now-corp`는 도메인 이벤트 발행까지만 책임진다.
- **배치/동기화 파이프라인** — `now-sync`/`now-ncf` 책임이며, `now-corp`는 원본만 제공한다.
- **DB 스키마 자동 분리/병합 작업** — 멀티 스키마 PostgreSQL 운영은 Entity 모듈 분리만 지원하며, 스키마 마이그레이션 자체는 DBA 책임이다.
- **`CorpGroup` 트리의 추가 validator (하위 부서 존재·대표 부서·VG 사용자 존재 검사)** — 1차 범위에서는 HrGroupValidator 수준 정책 강제를 하지 않음. 향후 §4.3 향후 확장 기능으로 분류.

### 향후 확장 기능 (Future Enhancements)

- **CorpGroup validator 강화** — DEPT 삭제 시 하위 부서 존재, DEPT 비활성화 시 대표 부서(자신/하위 트리) 사용 중 검사, VG 삭제 시 그룹 사용자 존재 검사를 CorpGroupValidator로 강제.
- **자동 캐시 evict** — `CorpCompany`/`CorpGroup`/`CorpSchema` 변경 이벤트에 후속 처리로 `corpCompanySolidCache`/`stringSolidCache` 자동 evict 추가. 현재는 적재만 있고 명시적 evict 없음.
- **CorpSchema 우선순위 필드** — `getSchema(compOid)`가 다중 활성 매핑 중 첫 매핑만 반환하는 정책을 우선순위(`priority`) 필드 도입으로 보강.
- **다중 회사 일괄 라우팅** — `CorpSchema.compOid` 외에 클라이언트/사이트 단위 라우팅이 필요해질 경우 `CorpClient`/`CorpSite` 같은 후속 엔티티 검토.
- **GraphQL Subscription / RSocket** — 일부 DTO에 `Request`/`Response` RSocket 패턴 흔적이 있으나, 1차 범위에서는 표준 GraphQL Query/Mutation 중심으로 운영.
- **컴퍼니 통합 마이그레이션 도구** — 두 회사를 하나로 합치거나 회사 코드를 변경하는 운영 도구.
- **도메인 이벤트 외부 발행** — `CorpGroup.PATH_CHANGE`/`USE_YN_CHANGE` 이벤트의 WebHook / 메시지 큐 발행.

## 기능 요구사항

> 요구사항 ID는 `now-corp` 도메인에서 `FR-` 접두사로 관리한다. 본 PRD는 1.0.0 기준의 초기 ID만 부여하며, 상세 설계/테스트에서 동일 ID를 참조한다.

### 기능 요구사항 목록

| ID | 기능 영역 | 요구사항 | 우선순위 | 상태 |
|---|---|---|---|---|
| FR-001 | 회사 | `CorpCompany`를 GraphQL `get/list/listWithPage/count/countAll/add/edit/remove`로 CRUD 조회 가능해야 한다. | Must | Draft |
| FR-002 | 회사 | `CorpCompany.DTO`는 `compName`/`compId`/`groupOid`/`userCount`/`subscribeYn`/`subscribeTime`/`unsubscribeTime`/`compNote`/`firstStr`/`secondStr`/`thirdStr` 필드를 가지며 `CmmDTO.DTO`를 상속한다. | Must | Draft |
| FR-003 | 회사 | CorpCompanyRepository.getOid(compId)로 `compId → compOid` 매핑이 가능해야 한다. `findOidByCompId` 쿼리는 `compId` 1건당 oid 0 또는 1개를 반환한다. | Must | Draft |
| FR-004 | 회사 | CorpCompanyRepository.getNames(List<String> oids)로 oid 리스트 → `{oid: compName}` 매핑을 일괄 조회할 수 있어야 한다. | Should | Draft |
| FR-005 | 구독 | 회사의 구독 상태는 `subscribeYn`(`Y`/`N`) + `subscribeTime` + `unsubscribeTime` 3개 필드로만 표현한다. | Must | Draft |
| FR-006 | 구독 | `subscribeYn='Y'`이면 `subscribeTime`이 세팅되어 있어야 한다. `subscribeYn='N'`이면 `unsubscribeTime`이 세팅되어 있어야 한다. | Must | Draft |
| FR-007 | 구독 | 회사는 row 하드 삭제되지 않으며, 해지는 `subscribeYn`/`unsubscribeTime` 갱신으로 표현한다. `remove` Mutation은 `itemStatus=REMOVED`로 처리한다. | Must | Draft |
| FR-008 | 구독 | 회사 재가입은 새 `CorpCompany` row 생성이 아니라 기존 row의 `subscribeYn`/`subscribeTime`/`unsubscribeTime` 상태만 재전환하여 표현한다. (`HrUser.재입사` 정책과 다름) | Must | Draft |
| FR-009 | 조직 | `CorpGroup`을 트리 구조로 관리하고 `parentOid`/`fullPath`/`nodeDepth`/`sortOrder`는 `CmmTree` 의미로 일관되며, 자기참조 트리(`parentOid` → `oid`)다. | Must | Draft |
| FR-010 | 조직 | CorpGroupService.add는 부모에 PESSIMISTIC_WRITE 잠금을 걸고 insert해야 한다(`lockByOid` → `findByOidForUpdate`). | Must | Draft |
| FR-011 | 조직 | CorpGroupService.changeParentOrder는 부모를 lock하고 `groupType` 일치를 검증한 뒤 `depthOffset` 계산으로 하위 `fullPath`/`nodeDepth`를 일괄 갱신해야 한다. 부모-자식 `groupType`이 다르면 `TYPE_MISMATCH` 오류로 거절한다. | Must | Draft |
| FR-012 | 조직 | CorpGroupService.changeUseYn은 자기 자신과 하위 트리의 `itemStatus`를 토글하고 `USE_YN_CHANGE` 이벤트를 발행해야 한다. | Must | Draft |
| FR-013 | 조직 | `CorpGroup`의 `sortOrder`는 형제 간 유니크하게 관리되며 `updateChildSortOrder`/`updateRootSortOrder`로 일괄 보정된다. | Should | Draft |
| FR-014 | 조직 | CorpGroupService.remove는 row 삭제 대신 `itemStatus=DISABLED`로 무효화한다(hard delete 아님). 하위 노드는 자동 비활성화되지 않는다. | Must | Draft |
| FR-015 | 스키마 | `CorpSchema`를 GraphQL `get/list/listWithPage/count/countAll/add/edit/remove`로 CRUD 조회 가능해야 한다. | Must | Draft |
| FR-016 | 스키마 | `CorpSchema.DTO`는 `compOid`/`schemaId`/`schemaTitle`/`sortOrder` 필드를 가지며 `CmmDTO.DTO`를 상속한다. | Must | Draft |
| FR-017 | 스키마 | `getSchema(compOid)`는 활성(`itemStatus=ENABLED`) `CorpSchema` 중 첫 매핑을 반환한다. 매핑이 없으면 `null`을 반환한다. | Must | Draft |
| FR-018 | InterService | CorpModelInterService.getCompany(compOid)는 `corpCompanySolidCache`(Solid Cache) 적중 시 DB 조회 없이 반환하고, 미적중 시 CorpCompanyService.get로 DB 조회 후 캐시 적재한다. | Must | Draft |
| FR-019 | InterService | CorpModelInterService.getSchemaMap()은 활성 스키마 전체를 `Map<oid, schemaId>`로 반환하고 `CORP_COMP_SCHEMA_MAP` Solid Cache 키로 캐시한다. | Must | Draft |
| FR-020 | InterService | CorpModelInterService.getSchema(compOid)는 `CORP_COMP_SCHEMA_MAP.{compOid}` Solid Cache 키로 캐시하고, 미적중 시 활성 스키마 1건을 조회해 캐시 적재한다. | Must | Draft |
| FR-021 | InterService | 외부 도메인은 CorpModelInterService 인터페이스로만 `now-corp` 자원에 접근해야 하며, 내부 `*Service`나 JPA Entity/Repository에 직접 의존하지 않는다. | Must | Draft |
| FR-022 | 이벤트 | 모든 변경은 `AbstractEvent` 기반 `Event` 클래스를 통해 발행되어야 하며, `targetType`은 `"CorpCompany"`/`"CorpGroup"`/`"CorpSchema"` 중 하나여야 한다. | Must | Draft |
| FR-023 | 이벤트 | `CorpGroup.PATH_CHANGE`/`USE_YN_CHANGE` 이벤트는 `beforeDTO`/`savedDTO`를 동봉해 발행되어야 한다. | Should | Draft |
| FR-024 | GraphQL | now-corp-webmvc-server는 `graphqlall/root.schema.graphqls` + `common.graphqls` + 도메인별 `*.graphqls`를 통합 조립해야 한다. 게이트 패턴(`corpCompany.add(input)` 등) 진입점을 노출해야 한다. | Must | Draft |
| FR-025 | GraphQL | 모든 엔티티 Query는 `SearchParam`(columnList/needPage/offset/limit/page/size/sortList) 공통 입력을 지원해야 한다. | Should | Draft |
| FR-026 | 표준 모듈 | 표준 MSA 14모듈 셋(`*-cmm`/`-service`/`-service-default`/`-inter`/`-inter-default`/`-persistence`/`-persistence-jpa`/`-persistence-rest`/`-persistence-rest-controller`/`-graphql-service`/`-graphql-service-default`/`-graphql-service-default-controller`/`-webmvc`/`-webmvc-server`)이 모두 존재하고 Gradle 빌드가 성공해야 한다. | Must | Draft |
| FR-027 | 멀티 스키마 | 멀티 스키마 PostgreSQL 운영 모드를 위해 now-corp-persistence-jpa-entity / now-corp-persistence-jpa-entity-schema 두 Entity 모듈이 빌드 타깃별로 선택 가능해야 한다. 차이는 `@Table(schema="public_schema")` 어노테이션 유무다. | Should | Draft |

**우선순위 기준 (MoSCoW)**
- **Must:** 반드시 구현해야 하는 기능
- **Should:** 중요하지만 필수는 아닌 기능
- **Could:** 여건에 따라 구현할 기능
- **Won't:** 이번 범위에서 구현하지 않을 기능

### 기능별 상세 요구사항

#### FR-011: 회사 조직 트리 이동 (대표 상세 예시)

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-011 |
| **기능명** | 회사 조직(`CorpGroup`) 부모 변경 (`changeParentOrder`) |
| **설명** | 조직의 부모를 변경하고 하위 트리의 `fullPath`/`nodeDepth`를 트랜잭션 내에서 일괄 갱신한다. `groupType` 일치를 강제하고 `PATH_CHANGE` 이벤트를 발행한다. |
| **목적** | 조직 개편 시 트리 무결성을 보장하면서 변경 사실을 도메인 이벤트로 추적한다. |
| **우선순위** | Must |
| **관련 사용자** | Platform Administrator |
| **관련 Use Case** | UC-006 |
| **선행 조건** | 부모와 자식 모두 활성 `CorpGroup`, `groupType` 일치. |
| **입력** | `changeCorpGroupParentOrder(oid, parentOid, preOid)` — 이동 대상 `oid`, 새 부모 `parentOid`, 정렬 기준 `preOid`. |
| **출력** | 갱신된 `CorpGroup.DTO` (자기 + 하위 `fullPath`/`nodeDepth` 일관) + `CorpGroup.Event(PATH_CHANGE)` 발행 |
| **처리 규칙** | BR-001: 부모-자식 `groupType` 일치 필수. BR-002: 트리 이동 시 `depthOffset = new.nodeDepth - old.nodeDepth` 계산 후 하위 일괄 갱신. BR-003: 부모 lock은 PESSIMISTIC_WRITE(`LockModeType.PESSIMISTIC_WRITE`). |
| **예외 처리** | 부모-자식 `groupType` 불일치 → `error.code=TYPE_MISMATCH("groupType")`. 부모/자식 미존재 또는 비활성 → `error.code=DATA_NOT_FOUND`. |
| **관련 요구사항** | FR-009(트리), FR-013(sortOrder), FR-022(이벤트). |

**상세 동작**

1. Platform 관리자가 `changeCorpGroupParentOrder(oid, parentOid, preOid)` 호출.
2. 부모 lock(`lockByOid(parentOid)` → `findByOidForUpdate`)과 자식(`oid`) lock 순차 획득.
3. 부모와 자식 `groupType` 일치 검증. 불일치 시 `error.code=TYPE_MISMATCH`로 거절.
4. `beforeDTO = get(oid)`로 자식의 현재 상태 조회.
5. `processChangeParentOrder(oid, parentOid, preOid, ...)` 실행:
   - `psDTO.nodeDepth = parentDTO.nodeDepth + 1`로 보정.
   - `psDTO.fullPath = parentDTO.fullPath + "/" + 자기 oid`로 보정.
   - `psDTO.sortOrder` 자동 계산.
6. `depthOffset = psDTO.nodeDepth - beforeDTO.nodeDepth` 계산.
7. `updateChildrenPath(oid, depthOffset)`로 하위 노드의 `fullPath`/`nodeDepth` 일괄 갱신.
8. `super.edit(psDTO)`로 JPA 갱신.
9. `CorpGroup.Event(PATH_CHANGE, savedDTO, beforeDTO)` 발행 → `ShareHistory(targetType="CorpGroup", actionType=PATH_CHANGE)`.

**비즈니스 규칙 (Business Rules)**

- BR-001: 부모와 자식의 `groupType`이 동일해야 한다. 불일치 시 `TYPE_MISMATCH` 오류로 거절.
- BR-002: 트리 이동 시 `depthOffset`을 계산해 하위 트리 전체의 `fullPath`/`nodeDepth`를 트랜잭션 내에서 일괄 갱신한다.
- BR-003: 부모 lock은 `LockModeType.PESSIMISTIC_WRITE`(`findByOidForUpdate`)로 동시 변경을 직렬화한다.
- BR-004: `changeParentOrder`는 자기 자신이 부모인 row를 가질 수 없다(순환 참조 방지). 운영 측 검증으로 보강.

**인수 기준 (Acceptance Criteria)**

- [ ] AC-001: 정상 호출 시 자기 + 하위 모든 노드의 `fullPath`/`nodeDepth`가 일관되게 갱신된다.
- [ ] AC-002: 부모-자식 `groupType`이 다른 상태로 호출 시 `TYPE_MISMATCH` 오류로 거절된다.
- [ ] AC-003: 자기 + 하위 노드의 `nodeDepth` 차이(`depthOffset`)가 정확히 계산되어 하위에 반영된다.
- [ ] AC-004: `CorpGroup.Event(PATH_CHANGE, savedDTO, beforeDTO)`가 발행되고 `ShareHistory(targetType="CorpGroup", actionType=PATH_CHANGE)`로 영속화된다.
- [ ] AC-005: 부모 lock 실패/타임아웃 시 트랜잭션 롤백되고 트리 상태가 변경 전으로 복원된다.

> FR-001 ~ FR-027 중 본 절은 FR-011을 대표 상세 예시로 다룬다. 다른 Must/Should 항목의 상세 동작/BR/AC는 본 PRD 1.0.0에서 "FR-011과 동일한 형식으로 작성 예정" 상태로 둔다. 우선순위가 `Must`인 항목의 추적 ID/요약/관련 UC는 §13.2에서 보장한다.

## 데이터 요구사항

> 상세 DB 스키마는 회사 JPA 엔티티에 정의되어 있다. 본 섹션은 PRD 관점의 데이터 요구사항을 다룬다.

### 주요 데이터 객체

| 데이터 객체 | 설명 | 주요 속성 |
|---|---|---|
| `CorpCompany` | 회사(테넌트) | `oid, compOid (PK=oid), compName, compId, groupOid, userCount, compNote, subscribeYn, subscribeTime, unsubscribeTime, firstStr, secondStr, thirdStr, itemStatus, insertUser, insertTime, updateUser, updateTime, deleteUser, deleteTime, loginOid` |
| `CorpGroup` | 회사 조직 트리 (자기참조) | `oid, compOid, groupType, groupName, groupId, groupNote, parentOid, fullPath, nodeDepth, sortOrder, firstStr, secondStr, thirdStr, itemStatus, insertUser, insertTime, updateUser, updateTime, deleteUser, deleteTime, loginOid` |
| `CorpSchema` | 회사↔운영 스키마 매핑 | `oid, compOid, schemaId, schemaTitle, sortOrder, itemStatus, insertUser, insertTime, updateUser, updateTime, deleteUser, deleteTime, loginOid` |

### 데이터 처리 요구사항

- **DR-001:** `CorpCompany`/`CorpGroup`/`CorpSchema`는 모두 `compOid`를 가지며, 회사(`compOid`) 단위로 분리 저장·조회되어야 한다.
- **DR-002:** `CorpCompany.subscribeYn`은 `Y`/`N` 문자열(`CmConst.YES`/`CmConst.NO` 비교). `subscribeYn`이 `Y`이면 `subscribeTime`이 세팅, `N`이면 `unsubscribeTime`이 세팅되어 있어야 한다.
- **DR-003:** `CorpCompany.userCount`는 회사 사용자 수 비정규화 통계이며 진실 공급원은 `now-hr.HrUser`. 직접 갱신은 권장하지 않으며 운영 측 정책에 따라 배치/이벤트로 동기화한다.
- **DR-004:** `CorpGroup`은 `CmmTree`의 `parentOid`/`fullPath`/`nodeDepth` 일관성을 트랜잭션 내에서 보장해야 한다. 부모 변경 시 `depthOffset`으로 자식 일괄 갱신.
- **DR-005:** `CorpGroup.groupType`은 부모-자식 간 동일해야 한다(`TYPE_MISMATCH` 검증).
- **DR-006:** `CorpGroup.sortOrder`는 형제 간 유니크하게 관리되며 `updateChildSortOrder`/`updateRootSortOrder`로 보정된다.
- **DR-007:** `CorpSchema.compOid`는 활성(`itemStatus=ENABLED`) `CorpCompany`를 가리켜야 한다.
- **DR-008:** `CorpSchema` 매핑은 `getFirst(compOid=..., itemStatus=ENABLED)`로 활성 매핑 1건을 조회하며, 다중 활성 매핑 중 첫 매핑만 반환한다(결정성 약함 — §14 Q-001).

### 데이터 무결성 및 일관성

- `CorpCompany.oid`/`CorpGroup.oid`/`CorpSchema.oid`는 50자 이내 문자열 PK.
- `CorpGroup`: `(parentOid → oid)` 자기참조. `CmmTree.isRoot(parentOid)` (`parentOid == null`)가 루트 판정. `parentOid`가 빈문자열로 들어오면 null로 보정하여 루트로 만든다.
- `CorpGroup.fullPath`는 `/` 구분 루트→자신 경로. 부모 변경 시 자동 갱신.
- 트랜잭션 내에서 "원본 row 갱신 + Event 발행 + (캐시 evict는 후속 처리 가능)"이 원자적으로 처리되어야 한다.
- 동시성: `CorpGroup.add`/`changeParentOrder`/`changeUseYn`은 부모 row에 대한 동시성을 `findByOidForUpdate`(`@Lock(PESSIMISTIC_WRITE)`)로 직렬화.
- `CorpCompany.compId`는 unique 의미로 사용되며, 중복 등록은 도메인 표준 409 규칙 적용.

### 데이터 보존 및 삭제 정책

- 보존 기간: `CorpCompany` row는 해지 후에도 남는다(재가입 정책). `subscribeYn`/`unsubscribeTime`만 갱신.
- 논리 삭제/물리 삭제: `CorpCompany.remove`/`CorpGroup.remove`는 row 삭제 대신 `itemStatus=REMOVED` 또는 `DISABLED`. `CorpSchema.remove`도 동일 정책. 일반 row 변경은 soft delete 우선.
- 백업/복구: now-mvc-server의 통합 DB 백업 정책에 따름. `now-corp` 자체는 백업 정책을 별도 두지 않는다.
- 민감 정보: `now-corp`는 사용자 연락처 같은 민감 정보를 보관하지 않는다. 회사/조직/스키마 자원만 보관.

## 인터페이스 및 연동 요구사항

### 외부 시스템 연동

| ID | 연동 시스템 | 목적 | 연동 방식 |
|---|---|---|---|
| IR-001 | `now-cm` | 공통 베이스(`CmmDTO`, `CmmTree`), `CmConst.ItemStatus`/`CmConst.Event`, AbstractEntity/AbstractTreeEntity, CmSolidCache 캐시 추상, `IdGenerator` | Gradle `api`/`implementation` 의존 |
| IR-002 | `now-inter` | 공통 InterService 베이스(컨슈머가 의존하는 표준 시그니처) | Gradle `api` 의존 |
| IR-003 | `now-share` | `Corp*Event`를 받아 `ShareHistory`로 영속화 (회사 변경, 조직 트리 이동, 스키마 매핑 변경 등) | `EventPublisher` → ShareEventHistoryInterService |
| IR-004 | now-mvc-server | now-corp-webmvc-server를 단일 Spring Boot 진입점으로 조립 | Gradle `implementation` 의존 (now-admin-mvc-server 등) |
| IR-005 | `now-hr` | 회사 사용자 식별자(`compId ↔ userId`) cross-walk, 회사 조직 트리(`CorpGroup` ≠ `HrGroup`) 분리 확인 | 식별자 일치만, 인터페이스 의존 없음 |
| IR-006 | `now-login` / `now-am` | 인증/인가 흐름에서 회사/조직/스키마 조회 | CorpModelInterService 호출 |
| IR-007 | `now-cms` / `now-ct` / `now-ai` | 콘텐츠/클라이언트/AI 처리에서 회사 식별자(`compOid`) 사용 | CorpModelInterService.getCompany 호출 |
| IR-008 | 운영 DB (통합 서버) | `CorpCompany`/`CorpGroup`/`CorpSchema` 원본 영속 | JPA(`spring-boot-starter-data-jpa`). 멀티 스키마 PostgreSQL 모드는 `-entity-schema` 사용 |
| IR-009 | Spring Cache (Caffeine) | 회사/조직/스키마 단건 조회 응답 캐시 | `@Cacheable` 기반 `CorpModelCache` |
| IR-010 | Solid Cache (CmSolidCache) | DB 영속 캐시. 회사 단건 + 스키마 맵/단건 | DefaultCorpModelInterService |

### API 요구사항

- **API-001 (GraphQL Query):** 엔티티별 `getXxx(oid)` / `listXxx(searchParam)` / `listWithPageXxx(searchParam)` / `countXxx(searchParam)` / `countAllXxx` 제공. 게이트 패턴(`corpCompany.get(oid)` 등)으로 노출.
- **API-002 (GraphQL Mutation):** 엔티티별 `addXxx(input)` / `editXxx(input)` / `removeXxx(oid)` 제공. CorpGroupService.changeUseYn / `changeParentOrder` 같은 도메인 특수 Mutation 제공.
- **API-003 (REST Persistence):** now-corp-persistence-rest로 단일 JVM 외부에서 호출 가능한 REST 컨트롤러(now-corp-persistence-rest-controller) 제공.
- **API-004 (InterService):** 1종 InterService(CorpModelInterService)를 통해 다른 도메인에서 호출 가능. 시그니처 안정성 보장(메이저 버전 시 호환성 정책 별도).
- **API-005 (페이징/검색 표준):** `SearchParam`/`Sort`/`SearchColumn` 공통 입력으로 모든 엔티티의 페이지/정렬/조건 검색 지원.

### 연동 처리 정책

- **인증/권한:** now-corp-webmvc-server GraphQL 게이트웨이는 `now-login`/`now-am` 정책에 따름.
- **요청/응답 검증:** 모든 GraphQL Mutation은 `*Input` 검증을 Service 단에서 수행.
- **오류 처리:** 표준 에러 포맷(`{valid:false, errorMap:{code,message}}`)을 사용. GraphQL은 표준 GraphQL Error 포맷.
- **중복 요청:** `compId` 중복 등록은 도메인 표준 409 규칙으로 검출. `CorpGroup` 트리 이동은 부모 lock으로 동시성 보호.
- **타임아웃/장애:** now-corp-persistence-rest로 외부 호출 시 타임아웃/재시도 정책은 `now-inter` 정책에 따름.
- **데이터 일관성:** 캐시 적재는 CorpModelInterService의 Solid Cache 사용. 캐시 evict는 FR-022 이벤트 발행과 별도로 운영 측 합의 필요(현재 자동 evict 없음 → §14 Q-002).

## 비기능 요구사항

### 성능 (Performance)

| ID | 요구사항 | 목표 | 측정 기준 |
|---|---|---|---|
| NFR-001 | 단건 GraphQL 조회 응답 시간 | p95 ≤ 100ms (단일 JVM, H2, 캐시 적중) | 캐시 적중 단건 `getXxx` 측정 |
| NFR-002 | 페이지 GraphQL 조회 응답 시간 | p95 ≤ 300ms (페이지 크기 20, H2) | `listWithPageXxx` 측정 |
| NFR-003 | 회사 단건 캐시 적중 시 응답 시간 | p95 ≤ 10ms | `corpCompanySolidCache` 적중 시 CorpModelInterService.getCompany 측정 |
| NFR-004 | 스키마 맵/단건 캐시 적중 시 응답 시간 | p95 ≤ 10ms | `stringSolidCache` 적중 시 `getSchema`/`getSchemaMap` 측정 |

### 확장성 (Scalability)

- **NFR-005:** JPA 어댑터와 RestClient 어댑터를 교체 가능하도록 Repository 인터페이스를 추상화한다.
- **NFR-006:** L1 캐시(Caffeine)는 사이즈 정책으로 메모리 사용량을 통제한다(기본 10,000 entries, 운영 시 조정).
- **NFR-007:** 신규 엔티티 추가 시 표준 MSA 모듈명(`*-cmm`/`*-service`/`*-inter`/...)을 따르며, 14모듈 외 신규 모듈 도입은 금지한다(예외: 멀티 스키마 Entity 변형은 FR-027에 따라 허용).
- **NFR-008:** 회사/스키마 단건 캐시 키는 `compOid` 단위로 분리되어 회사 수 증가에 따른 캐시 키 분산을 허용한다.
- **NFR-009:** 멀티 스키마 PostgreSQL 운영 모드에서 `@Table(schema="public_schema")` 적용 Entity를 별도 빌드 타깃으로 제공하여 운영 환경의 라우팅 정책에 맞춘 배포가 가능하다.

### 안정성 및 가용성 (Reliability & Availability)

- **NFR-010:** now-corp-webmvc-server는 무중단 배포/롤링 업데이트를 지원한다(통합 서버 정책에 따름).
- **NFR-011:** 캐시(L1/L2) 장애는 DB 조회를 통해 fallback하며, 응답 실패로 이어지지 않아야 한다.
- **NFR-012:** 조직 트리 정합성(부모 lock + `depthOffset` 보정 + `fullPath`/`nodeDepth` 일괄 갱신)은 `*Service`에서 트랜잭션 내에서 보장한다.
- **NFR-013:** 회사의 구독/해지 상태는 row 하드 삭제 없이 `subscribeYn`/`subscribeTime`/`unsubscribeTime` 필드로만 표현하여 데이터 손실을 방지한다.

### 보안 (Security)

- **NFR-014:** 외부 도메인은 CorpModelInterService만 호출하며, 내부 `*Service`/`*JPARepository`에 직접 의존해서는 안 된다.
- **NFR-015:** `subscribeYn`이 `N`인 회사는 운영 측 합의에 따라 라우팅/모니터링에서 비활성으로 취급되어야 한다. 본 PRD는 상태 모델만 보장한다.
- **NFR-016:** 모든 도메인 변경은 `Corp*Event`를 통해 발행되며, `targetType`이 그대로 `ShareHistory.targetType`으로 흘러가 `actorUserOid`/`actorClientIp`/`actorUserAgent`/`sessionId`/`requestId`가 함께 기록되어 감사 추적이 가능해야 한다.

### 유지보수성 (Maintainability)

- **NFR-017:** `now-corp` 모듈은 `구조 가이드`의 표준 MSA 14모듈 명명 규칙을 따른다(예외: now-corp-persistence-jpa-entity-schema).
- **NFR-018:** 모든 엔티티는 `DTO`(불변) + `Input`(가변) + `Event`(`AbstractEvent`) + `Id` 4종 클래스 패턴을 따른다.
- **NFR-019:** 빌드는 `./gradlew :now-corp:now-corp-webmvc-server:build`로 수행 가능해야 한다.
- **NFR-020:** 도메인 어휘는 `업무 지도`로 고정한다. 새 어휘 추가 시 본 문서에 동시 반영.

### 관측 가능성 (Observability)

- **NFR-021:** 모든 GraphQL 요청은 `requestId`/`sessionId`를 로그에 포함한다.
- **NFR-022:** 도메인 이벤트 발행 카운트(`targetType`별)는 메트릭으로 노출되어 운영 대시보드에서 조회 가능해야 한다.
- **NFR-023:** 캐시 적중률(`corpCompanySolidCache`/`stringSolidCache`/`CorpModelCache`)은 메트릭으로 노출된다.
- **NFR-024:** 조직 트리 거절(`TYPE_MISMATCH`/부모 lock 실패) 카운트는 운영 알림 대상이다.

## 사용자 인터페이스 요구사항

> `now-corp`는 백엔드 도메인이므로 자체 관리 UI는 1차 범위에서 제공하지 않는다. 본 섹션은 향후 관리 UI가 추가될 때를 위한 가이드이다.

### 주요 화면

| 화면 ID | 화면명 | 주요 기능 |
|---|---|---|
| UI-001 | (향후) 회사 관리 화면 | `CorpCompany` 등록/구독/해지/검색 (도메인 표준 now-cm-webui 기반) |
| UI-002 | (향후) 회사 조직 관리 화면 | `CorpGroup` 트리 편집/이동/비활성화, 루트 그룹 관리 |
| UI-003 | (향후) 스키마 매핑 관리 화면 | `CorpSchema` 등록/편집/삭제, 멀티 스키마 PostgreSQL 운영 |
| UI-004 | (향후) 도메인 이벤트 조회 화면 | `Corp*Event` 발행 로그, `PATH_CHANGE`/`USE_YN_CHANGE`/`subscribeYn` 변경 조회 |

### 사용자 경험 요구사항

- 도메인 표준 템플릿(now-cm-webui)을 그대로 사용하며, 화면 골격은 도메인 표준 패턴을 따른다.
- 입력 검증 오류는 도메인 표준 오류 표시 패턴(`errorMap`)으로 일관되게 표시한다.
- 도메인 특수 오류 코드(`TYPE_MISMATCH`/`groupType`/캐시 evict 실패 등)는 화면에서 의미가 분명한 한국어 안내문으로 표시한다.

### 화면 설계 문서

- 1차 범위에서는 별도 Wireframe/UI Design/Prototype 문서 없음. 향후 UI-001~004가 확정되면 WebUI 구조와 연동하여 별도 문서 추가.

## 시스템 동작 및 상태 요구사항

### 주요 처리 흐름

**흐름 A: 신규 회사 등록 + Event 발행**

1. Platform 관리자가 GraphQL `addCorpCompany(input)` 호출.
2. now-corp-graphql-service-default-controller가 CorpCompanyGqlService로 라우팅.
3. DefaultCorpCompanyService.add가 `compId`/`groupOid`/`subscribeYn`/`subscribeTime` 검증 → oid 입력.
4. CorpCompanyEntity 영속화.
5. `CorpCompany.Event(ADD, savedDTO, dto)` 발행 → `ShareHistory(targetType="CorpCompany", actionType=ADD)` 기록.
6. now-corp-graphql-service-default가 결과를 GraphQL 응답으로 반환.

**흐름 B: 회사 구독/해지 (row 보존)**

1. Platform 관리자가 `editCorpCompany(input)` 호출 (`subscribeYn='Y'`/`'N'`).
2. `subscribeYn='Y'` + `subscribeTime` null이면 현재 시각 보정. `subscribeYn='N'` + `unsubscribeTime` null이면 현재 시각 보정.
3. CorpCompanyEntity 갱신.
4. `CorpCompany.Event(EDIT, savedDTO, dto)` 발행 → `ShareHistory(targetType="CorpCompany", actionType=EDIT)` 기록.
5. row는 삭제되지 않는다.

**흐름 C: 회사 조직 트리 이동 (changeParentOrder)**

1. Platform 관리자가 `changeCorpGroupParentOrder(oid, parentOid, preOid)` 호출.
2. 부모 lock + `groupType` 일치 검증. 불일치 시 `error.code=TYPE_MISMATCH("groupType")`로 거절.
3. `processChangeParentOrder`에서 `nodeDepth = parentDTO.nodeDepth + 1`로 보정.
4. `depthOffset = savedDTO.nodeDepth - beforeDTO.nodeDepth` 계산.
5. `updateChildrenPath(oid, depthOffset)`로 하위 노드 `fullPath`/`nodeDepth` 일괄 갱신.
6. `super.edit(dto)`로 row 갱신.
7. `CorpGroup.Event(PATH_CHANGE, savedDTO, beforeDTO)` 발행.

**흐름 D: 회사 조직 사용여부 변경 (changeUseYn)**

1. Platform 관리자가 `changeCorpGroupUseYn(oid, "N")` 호출.
2. `processChangeUseYn`로 자기 + 하위 트리 일괄 비활성화(`changeSelfAndChildrenUseYn`).
3. `CorpGroup.Event(USE_YN_CHANGE, savedDTO, beforeDTO)` 발행.

**흐름 E: 스키마 단건 캐시 조회**

1. 호출 측이 CorpModelInterService.getSchema(compOid) 호출.
2. `CORP_COMP_SCHEMA_MAP.{compOid}` 키로 `stringSolidCache` hit 시도.
3. miss면 `SearchParam(compOid=..., itemStatus=ENABLED)`로 `corpSchemaService.getFirst` 호출.
4. 결과가 null이 아니면 캐시 적재 (`schemeMapCacheSeconds`).
5. 결과 반환.

**흐름 F: 스키마 맵 일괄 캐시 조회**

1. 호출 측이 CorpModelInterService.getSchemaMap() 호출.
2. `CORP_COMP_SCHEMA_MAP` 키로 `stringSolidCache` hit 시도.
3. miss면 `corpSchemaService.list(itemStatus=ENABLED)` 조회.
4. `Map<oid, schemaId>` 변환 → JSON 직렬화 → 캐시 적재.
5. 결과 반환.

### 상태 정의

| 상태 | 설명 | 진입 조건 | 종료 조건 |
|---|---|---|---|
| `SUBSCRIBED` | 회사 구독 중 | `subscribeYn='Y'` + `subscribeTime` 세팅 | `editCorpCompany(subscribeYn='N')` |
| `UNSUBSCRIBED` | 회사 해지 | `subscribeYn='N'` + `unsubscribeTime` 세팅 | `editCorpCompany(subscribeYn='Y')` (재가입, row는 유지) |
| `REMOVED` | 회사 row 삭제(soft) | `removeCorpCompany(oid)` → `itemStatus=REMOVED` | 운영 측 restore 또는 영구 보존 |
| `GROUP_ROOT` | 조직 루트 노드 | `parentOid == null`, `nodeDepth == 0` | 부모 추가 (`changeParentOrder`) |
| `GROUP_ACTIVE` | 조직 활성 | `itemStatus=ENABLED`, `isUse()` true | `changeUseYn("N")` → `DISABLED` |
| `GROUP_DISABLED` | 조직 비활성 | `itemStatus=DISABLED` | `changeUseYn("Y")` 또는 `remove` |
| `SCHEMA_MAPPED` | 스키마 매핑 활성 | `itemStatus=ENABLED` | `editCorpSchema(itemStatus="DISABLED")` 또는 `removeCorpSchema` |
| `CACHED_CORP_COMPANY` | 회사 단건 캐시 적재 | `getCompany` 성공 | TTL 만료 또는 운영 측 evict |
| `CACHED_SCHEMA_MAP` | 스키마 맵 캐시 적재 | `getSchemaMap` 성공 | TTL 만료 또는 운영 측 evict |
| `CACHED_SCHEMA_BY_COMPOID` | 회사별 스키마 캐시 적재 | `getSchema` 성공 | TTL 만료 또는 운영 측 evict |

### 상태 전이 규칙

- 허용: `SUBSCRIBED` ↔ `UNSUBSCRIBED` (row는 항상 유지). 단, `UNSUBSCRIBED` → `SUBSCRIBED`는 새 row 생성이 아닌 상태 재전환.
- 허용: `GROUP_ROOT` ↔ `GROUP_ACTIVE`/`GROUP_DISABLED` (부모 변경 시).
- 허용: `GROUP_ACTIVE` ↔ `GROUP_DISABLED` (`changeUseYn`).
- 허용: `SCHEMA_MAPPED` → 비활성 → `removeCorpSchema`.
- 허용: `CorpCompany.remove` → `itemStatus=REMOVED` (soft delete, hard delete 아님).
- 허용: `CorpGroup.remove` → `itemStatus=DISABLED` (soft delete, hard delete 아님). 하위 노드는 자동 비활성화 아님.
- 금지: `CorpCompany` row 하드 삭제 (도메인 표준 위반).
- 금지: `CorpGroup.changeParentOrder`에서 부모-자식 `groupType` 불일치 (`TYPE_MISMATCH`).
- 실패 시: `changeParentOrder`/`changeUseYn` 실패는 트랜잭션 롤백, 사용자에게 오류 코드 반환.
- 재시도: 캐시 evict 실패는 재시도하지 않고 후속 보정 작업으로 분리(통합 서버 정책).

### 예외 및 장애 처리

| 상황 | 기대 동작 |
|---|---|
| 잘못된 GraphQL 입력 | `errorMap` 형식 400 응답 |
| 권한 없는 호출 | GraphQL Error(`UNAUTHORIZED`) |
| 외부 마이크로서비스(`-rest`) 장애 | 타임아웃 후 5xx + 재시도 정책(`now-inter`) |
| `compId` 중복 등록 | `error.code=DUPLICATE` (도메인 표준 409) |
| `groupOid`가 활성 `CorpGroup`이 아님 | `error.code=DATA_VALIDATE_ERROR` + `groupOid` |
| `subscribeYn='Y'`인데 `subscribeTime` null | `error.code=DATA_VALIDATE_ERROR` + `subscribeTime` |
| `CorpGroup.add` 부모 lock 실패 | 트랜잭션 롤백 + `error.code=DATA_NOT_FOUND` 또는 동등 오류 |
| `CorpGroup.changeParentOrder` 부모-자식 `groupType` 불일치 | `error.code=TYPE_MISMATCH` + `groupType` |
| `CorpGroup.changeParentOrder` 하위 `fullPath`/`nodeDepth` 정합성 검증 실패 | 트랜잭션 롤백 |
| `getSchema(compOid)` 다중 활성 매핑 | 첫 매핑만 반환 (결정성 약함 — §14 Q-001) |
| `getSchema(compOid)` 활성 매핑 없음 | `null` 반환 |
| 캐시(L1/L2) 장애 | DB 결과로 fallback, 경고 로그 + 메트릭 |
| 멀티 스키마 Entity 모듈 빌드 타깃 혼동 | 통합 서버 부트 검증에서 사전 차단 (§14 Q-003) |

## 제약 사항 및 의존성

### 기술적 제약

- JDK 25 / Spring Boot / GraphQL / Spring Data JPA / RestClient / QueryDSL 스택 사용.
- 표준 MSA 14모듈 명명 규칙(`구조 가이드`)을 따른다.
- `now-cm`의 `CmmDTO`/`CmmTree`/`CmConst.ItemStatus`/`CmConst.Event`/AbstractEntity/AbstractTreeEntity/CmSolidCache/`IdGenerator` 베이스를 사용한다.
- Lombok + Jakarta Annotation 사용.
- H2(개발/테스트), 운영 DB는 통합 서버(now-mvc-server) 정책에 따름. 멀티 스키마 PostgreSQL 운영은 FR-027에 따라 별도 Entity 모듈로 분리.
- 도메인 표준 MSA 모듈명을 벗어나는 신규 모듈 추가는 금지한다. 예외: now-corp-persistence-jpa-entity-schema는 멀티 스키마 운영 모드 지원을 위해 허용.

### 외부 의존성

| 의존 대상 | 설명 | 영향 |
|---|---|---|
| `now-cm` | 공통 베이스 (DTO/Enum/Cache/Event) | 베이스 변경 시 `now-corp-*` 전체 재컴파일 |
| `now-inter` | 공통 인터페이스 | InterService 시그니처 안정성 영향 |
| `now-share` | 변경 이력 | `Corp*Event`를 `ShareHistory`로 영속화하는 흐름 영향 |
| now-mvc-server | 통합 서버 | bootJar 조립/배포 단위 영향 |
| `now-hr` | 회사 사용자 식별자 cross-walk | `compId ↔ userId` 일치 정책 합의 필요 |
| 운영 DB | `CorpCompany`/`CorpGroup`/`CorpSchema` 원본 | DB 스키마/백업 정책 영향. 멀티 스키마 PostgreSQL 운영은 DBA 협조 |
| `now-login`/`now-am` | 인증/인가 | CorpModelInterService 정책 합의 필요 |
| `now-cms`/`now-ct`/`now-ai` | 콘텐츠/클라이언트/AI | CorpModelInterService.getCompany 호출 합의 |

### 전제 조건 (Assumptions)

- 다른 도메인은 CorpModelInterService를 통해 `now-corp`에 접근하며, JPA Entity/Repository에 직접 의존하지 않는다.
- `CorpGroup` 트리는 `now-hr.HrGroup` 트리와 별개다. 두 트리는 cross-reference가 필요하면 `compOid` + 별도 매핑 테이블을 둔다.
- `CmConst.ItemStatus`(`ENABLED`/`DISABLED`/`REMOVED`)의 canonical 값은 `now-cm`에서 관리하며, `now-corp`는 이를 그대로 사용한다.
- GraphQL 스키마 통합 디렉토리(`graphqlall/`)는 now-corp-webmvc-server 단독 부트에 충분하다.
- 회사의 구독/해지 상태 표현은 `subscribeYn`/`subscribeTime`/`unsubscribeTime` 3개 필드만 사용한다. 별도 `status` 필드 추가는 금지한다.
- 멀티 스키마 PostgreSQL 운영 모드는 now-corp-persistence-jpa-entity-schema 빌드 타깃 선택으로 결정되며, 통합 서버 부트 정책으로 결정된다.

## 요구사항 우선순위 및 릴리스 계획

### MVP 범위

- [ ] FR-001 `CorpCompany` CRUD/조회
- [ ] FR-002 `CorpCompany.DTO` 필드 정의
- [ ] FR-003 `getOid(compId)` 매핑
- [ ] FR-005 구독 상태 3필드 표현
- [ ] FR-006 `subscribeYn` ↔ `subscribeTime`/`unsubscribeTime` 일관성
- [ ] FR-007 row 하드 삭제 금지
- [ ] FR-008 재가입 = 상태 재전환 (새 row 금지)
- [ ] FR-009 `CorpGroup` 트리 관리
- [ ] FR-010 `CorpGroup.add` 부모 PESSIMISTIC_WRITE lock
- [ ] FR-011 `changeParentOrder` + `groupType` 검증 + `depthOffset` 보정 + `PATH_CHANGE`
- [ ] FR-012 `changeUseYn` + 자기/하위 토글 + `USE_YN_CHANGE`
- [ ] FR-014 `CorpGroup.remove` soft delete
- [ ] FR-015 `CorpSchema` CRUD/조회
- [ ] FR-016 `CorpSchema.DTO` 필드 정의
- [ ] FR-017 `getSchema(compOid)` 첫 활성 매핑 반환
- [ ] FR-018 `getCompany(compOid)` Solid Cache + DB fallback
- [ ] FR-019 `getSchemaMap()` Solid Cache
- [ ] FR-020 `getSchema(compOid)` Solid Cache
- [ ] FR-021 외부 도메인은 CorpModelInterService만 사용
- [ ] FR-022 `targetType=CorpCompany/CorpGroup/CorpSchema` Event 발행
- [ ] FR-024 `graphqlall/` 통합 + 게이트 패턴
- [ ] FR-026 표준 MSA 14모듈 셋 빌드 성공

### 릴리스별 기능

| Release | 주요 기능 | 목표 |
|---|---|---|
| MVP | FR-001/002/003/005/006/007/008/009/010/011/012/014/015/016/017/018/019/020/021/022/024/026 | 표준 MSA 셋 + 3종 핵심 엔티티 + 조직 트리 lifecycle + 구독 상태 모델 + InterService 1차 통합 |
| v1.0 | + FR-004 (`getNames` 일괄 매핑) + FR-013 (`sortOrder` 형제 정렬 보정 명문화) + FR-023 (`PATH_CHANGE`/`USE_YN_CHANGE` 이벤트 동봉화) + FR-025 (페이징/검색 표준 강화) | 운영 환경 배포, 감사 추적 강화 |
| v1.1 | + FR-027 (멀티 스키마 PostgreSQL Entity 모듈 분리 명문화) + NFR-006 (Caffeine 사이즈 조정) | 멀티 스키마 PostgreSQL 운영 모드, 운영 캐시 사이즈 정책 |
| v2.0 | `CorpGroup` validator 강화 (하위 부서·대표 부서·VG 사용자 존재 검사) + 자동 캐시 evict + `CorpSchema` 우선순위 필드 + GraphQL Subscription/RSocket | 고도화 |

## 검증 및 인수 기준

### 요구사항 검증 방법

| 검증 유형 | 목적 |
|---|---|
| Unit Test | Service/Repository 단위 로직 검증(`DefaultCorp*Service`, `*JPAdapterRepository`) |
| Integration Test | GraphQL/REST 엔드투엔드 검증 (`@SpringBootTest`) |
| API Test | GraphQL Schema 호환성, `SearchParam`/`Sort` 입력 검증, 게이트 패턴 검증 |
| Performance Test | NFR-001~004 측정 |
| Security Test | InterService만 외부 노출, 내부 `*Service`/`*JPARepository` 직접 접근 차단 |
| Acceptance Test | UC-001~012 시나리오 인수 |

### 요구사항 추적성 (Traceability)

| 요구사항 ID | 관련 Use Case | 인수 기준 | 테스트 ID |
|---|---|---|---|
| FR-001 | UC-001 | `CorpCompany` GraphQL CRUD/조회 동작 | TC-001 |
| FR-002 | UC-001 | `CorpCompany.DTO` 필드 일관성 | TC-002 |
| FR-003 | UC-001 | `getOid(compId)` 매핑 동작 | TC-003 |
| FR-004 | UC-010 | `getNames(oidList)` oid → compName 매핑 | TC-004 |
| FR-005 | UC-001/UC-002/UC-003 | `subscribeYn`/`subscribeTime`/`unsubscribeTime` 3필드 표현 | TC-005 |
| FR-006 | UC-002/UC-003 | `subscribeYn='Y'` ↔ `subscribeTime` 일관, `subscribeYn='N'` ↔ `unsubscribeTime` 일관 | TC-006 |
| FR-007 | UC-003 | row 하드 삭제 차단 (`remove` → `itemStatus=REMOVED`) | TC-007 |
| FR-008 | UC-004 | 재가입 시 새 row 생성 거절 (기존 row 상태만 재전환) | TC-008 |
| FR-009 | UC-005/UC-006 | `CorpGroup` 자기참조 트리 일관성 | TC-009 |
| FR-010 | UC-005 | `add` 시 부모 PESSIMISTIC_WRITE lock | TC-010 |
| FR-011 | UC-006 | AC-001 ~ AC-005 (FR-011 상세) | TC-011 |
| FR-012 | UC-007 | `changeUseYn` 자기+하위 토글 + `USE_YN_CHANGE` 발행 | TC-012 |
| FR-013 | UC-005/UC-006 | `sortOrder` 형제 정렬 보정 | TC-013 |
| FR-014 | UC-008 | `remove` 시 `itemStatus=DISABLED` (hard delete 아님) | TC-014 |
| FR-015 | UC-009 | `CorpSchema` GraphQL CRUD/조회 동작 | TC-015 |
| FR-016 | UC-009 | `CorpSchema.DTO` 필드 일관성 | TC-016 |
| FR-017 | UC-011 | `getSchema(compOid)` 첫 활성 매핑 반환 | TC-017 |
| FR-018 | UC-010 | `corpCompanySolidCache` 적중 시 DB 조회 0회 | TC-018 |
| FR-019 | UC-012 | `CORP_COMP_SCHEMA_MAP` 캐시 적중 + JSON 직렬화 | TC-019 |
| FR-020 | UC-011 | `CORP_COMP_SCHEMA_MAP.{compOid}` 캐시 적중 | TC-020 |
| FR-021 | UC-001~012 | 외부 도메인이 InterService만 호출 | TC-021 |
| FR-022 | UC-001~012 | `targetType` 매핑 일관 + `ShareHistory` 영속화 | TC-022 |
| FR-023 | UC-006/UC-007 | `PATH_CHANGE`/`USE_YN_CHANGE` `beforeDTO`/`savedDTO` 동봉 | TC-023 |
| FR-024 | UC-001~012 | `graphqlall/` 통합 + 게이트 패턴 노출 | TC-024 |
| FR-025 | UC-001~012 | `SearchParam`/`Sort` 표준 입력 | TC-025 |
| FR-026 | UC-001~012 | 표준 MSA 14모듈 빌드 성공 | TC-026 |
| FR-027 | UC-001~012 | 멀티 스키마 PostgreSQL Entity 모듈 빌드 타깃 분리 | TC-027 |
| NFR-001 | - | p95 ≤ 100ms (단일 JVM, H2, 캐시 적중) | PT-001 |
| NFR-002 | - | p95 ≤ 300ms (페이지 크기 20, H2) | PT-002 |
| NFR-003 | - | 회사 캐시 적중 p95 ≤ 10ms | PT-003 |
| NFR-004 | - | 스키마 캐시 적중 p95 ≤ 10ms | PT-004 |
| NFR-012 | - | 조직 트리 정합성 트랜잭션 보장 | ST-001 |
| NFR-013 | - | 회사 row 보존 정책 (`subscribeYn`/`unsubscribeTime`만 갱신) | ST-002 |
| NFR-014 | - | InterService만 외부 노출 (내부 `*Service`/`*JPARepository` 직접 의존 차단) | ST-003 |
| NFR-016 | - | 변경 이력에 actor 정보 포함 | ST-004 |

### 완료 기준 (Definition of Done)

- [ ] 모든 Must 요구사항(FR-001/002/003/005/006/007/008/009/010/011/012/014/015/016/017/018/019/020/021/022/024/026) 구현 완료
- [ ] MVP 범위(§12.1) 모든 항목 체크
- [ ] 모든 인수 기준(§13.2) 충족
- [ ] 단위/통합/API 테스트 통과
- [ ] 성능/보안 기준 충족(NFR-001~004, NFR-012~016)
- [ ] now-mvc-server 통합 서버 조립 시 정상 기동 + 핵심 GraphQL Query/Mutation 응답 확인
- [ ] 멀티 스키마 PostgreSQL Entity 모듈(`-entity` vs `-entity-schema`) 빌드 검증
- [ ] 문서 최신화(`업무 지도`, `업무 지도`, 본 PRD)
- [ ] 릴리스 승인 완료

## 미결 사항 및 주요 결정

### 미결 사항 (Open Questions)

| ID | 내용 | 담당자 | 상태 |
|---|---|---|---|
| Q-001 | `getSchema(compOid)`가 다중 활성 매핑 중 첫 매핑만 반환하는 정책의 결정성 강화(우선순위 필드 도입 여부) | Platform Architect | Open |
| Q-002 | `Corp*Event` 발행 후 `corpCompanySolidCache`/`stringSolidCache`의 자동 evict 정책(현재 적재만, evict는 운영 측 수동) | Platform Architect | Open |
| Q-003 | 멀티 스키마 PostgreSQL Entity 모듈(`-entity` vs `-entity-schema`) 빌드 타깃 결정 정책 (통합 서버 부트 시점 / 환경 변수 / 별도 배포 유닛) | Platform Architect / DBA | Open |
| Q-004 | NFR-006 Caffeine 사이즈 기본값(10,000) 운영 시 최적값 | Platform Ops | Open |
| Q-005 | `CorpGroup` 트리 이동의 `fullPath`/`nodeDepth` 일괄 갱신이 트랜잭션 내부에서 모두 수행되어야 하는지, 아니면 자기 row만 트랜잭션 + 하위는 커밋 후 비동기 처리로 분리 가능한지 | Platform Architect | Open |
| Q-006 | `CorpGroup` 트리 validator 강화 (하위 부서 존재·대표 부서·VG 사용자 존재 검사) 1차 범위 제외 — 언제/어떤 정책으로 도입할지 | Platform Architect | Open |
| Q-007 | 회사 해지(`subscribeYn='N'`) 회사에 대해 다른 도메인의 캐시가 stale일 가능성 — 운영 측 캐시 eviction 합의 | Platform PM | Open |

### 주요 결정 사항 (Decisions)

| ID | 결정 내용 | 결정일 | 관련 문서 |
|---|---|---|---|
| D-001 | `now-corp`는 표준 MSA 14모듈 셋(`구조 가이드`)을 따른다. 예외: now-corp-persistence-jpa-entity-schema는 멀티 스키마 PostgreSQL 운영 지원을 위해 허용한다. | 2025-05-22 | `module-structure` |
| D-002 | 회사의 구독/해지 상태는 `subscribeYn` + `subscribeTime`/`unsubscribeTime` 3개 필드로만 표현하며, row 하드 삭제는 금지한다. | 2025-05-22 | `도메인 기준` |
| D-003 | 회사 재가입은 새 `CorpCompany` row 생성이 아니라 기존 row의 `subscribeYn`/`subscribeTime`/`unsubscribeTime` 상태만 재전환하여 표현한다. (`HrUser.재입사` 정책과 다름) | 2025-05-22 | `GLOSSARY` |
| D-004 | `CorpGroup` 트리 이동 시 `depthOffset` 계산으로 하위 `fullPath`/`nodeDepth`를 트랜잭션 내에서 일괄 갱신하며, `groupType` 불일치 시 `TYPE_MISMATCH` 오류로 거절한다. | 2025-08-17 | `GLOSSARY` |
| D-005 | `CorpGroup.add` 시 부모에 `LockModeType.PESSIMISTIC_WRITE`(`findByOidForUpdate`) 잠금을 적용해 동시 변경을 직렬화한다. | 2025-08-17 | `GLOSSARY` |
| D-006 | `CorpGroup`은 자기참조 트리이며 `CmmTree.isRoot(parentOid)` (`parentOid == null`)로 루트를 판정한다. 빈문자열 parentOid는 null로 보정하여 루트로 만든다. | 2025-09-07 | `GLOSSARY` |
| D-007 | `CorpGroup` row의 삭제는 `remove`에서 `itemStatus=DISABLED`로 무효화한다(hard delete 아님). 하위 노드는 자동 비활성화하지 않는다. | 2025-08-17 | `GLOSSARY` |
| D-008 | `CorpSchema`는 회사↔DB 스키마 매핑을 운영 데이터로 보관하며, `getSchema(compOid)`는 첫 활성(`itemStatus=ENABLED`) 매핑을 반환한다. | 2025-10-31 | `GLOSSARY` |
| D-009 | 외부 도메인은 CorpModelInterService 인터페이스로만 `now-corp` 자원에 접근하며, 내부 `*Service`/`*JPARepository`에 직접 의존하지 않는다. | 2025-05-22 | `module-structure` |
| D-010 | 모든 도메인 변경은 `Corp*Event`를 통해 발행되며, `targetType`은 `"CorpCompany"`/`"CorpGroup"`/`"CorpSchema"` 중 하나다. | 2025-10-31 | `GLOSSARY` |
| D-011 | 캐시 키 prefix(`CorpModelCache`, `CORP_COMP_SCHEMA_MAP`, `CORP_COMP_SCHEMA_MAP.{compOid}`)는 도메인 표준이며 매직 스트링을 금지한다. | 2025-10-31 | `GLOSSARY` |
| D-012 | 멀티 스키마 PostgreSQL 운영을 위해 now-corp-persistence-jpa-entity와 now-corp-persistence-jpa-entity-schema 두 Entity 모듈을 빌드 타깃별로 분리 제공한다. 차이는 `@Table(schema="public_schema")` 어노테이션 유무다. | 2025-10-31 | `architecture` |
