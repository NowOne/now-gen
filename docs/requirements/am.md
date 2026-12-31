---
type: Requirements
title: "권한 도메인 요구"
description: "권한 도메인의 제품 범위와 접근 제어 기능, 이관 시점의 수락 조건을 정리한다."
tags: [요구사항, 권한, 도메인]
---
# 권한 · 도메인 요구

[요구 색인](README.md) · [구현 패턴](../design/patterns.md) · [검증](../review/checks.md)

`now-am` · 이관 시점의 범위와 검증 조건이다. 설계안·보류·과거 판정은 현행 구현의 증거로 사용하지 않는다.

## 제품 범위

### 포함 범위 (In-Scope)

이번 범위는 `now-am` 도메인의 표준 MSA 14모듈 셋과 11종 핵심 엔티티, 그리고 이를 외부에 노출하는 1종 InterService 제공에 집중한다.

- **역할 (AmRole)**
  - `roleId`/`roleName` — 외부 노출 ID + 표시명
  - `roleCate` — 역할 분류 문자열(자유 라벨)
  - `groupOid` — 역할 소유 그룹 OID(부서/팀 한정 역할일 때)
  - `delegateYn` — `Y`/`N`. 역할 위임 가능 여부
  - `securityLevel` — 정수. 권한 우선순위 비교용
  - `roleNote` — 비고

- **리소스 (AmResource) — 트리형 보호 대상**
  - `parentOid`/`fullPath`/`nodeDepth`/`sortOrder` — AbstractTreeEntity 상속, 자기참조 트리
  - `clientOid` — 멀티 클라이언트 분리용 OID
  - `resType` — `MENU`/`PAGE`/`API`/`BUTTON` 등
  - `resId` — 외부 식별자(URL 패턴, 컨트롤러 키 등)
  - `ownerUserOid`/`ownerGroupOid` — 리소스 소유자
  - `permHashOid` — 매핑된 퍼미션 해시 (비면 권한 체크 제외)
  - `resName`/`resUrl`/`resIcon`/`resI18n` — 표시 정보

- **퍼미션 (AmPerm)**
  - `permCode` — 정책 canonical key. 외부 시스템/리소스가 참조하는 정식 키
  - `permAction` — `READ`/`WRITE`/`UPDATE`/`DELETE`/`EXEC` 등
  - `permScope` — `SELF`/`GROUP`/`DEPT`/`ALL` 등
  - `resType` — 대상 리소스 종류 (AmResource.resType과 같은 어휘)
  - `clientOid` — 적용 클라이언트 OID
  - `permName` — 표시명
  - `extId` — 외부 시스템 연결 ID
  - `firstStr`/`secondStr`/`thirdStr` — 도메인 확장 자유 슬롯

- **역할 ↔ 퍼미션 매핑 (AmRolePerm, M:N 해소)**
  - `roleOid`/`permOid` + `@ManyToOne` lazy (`amRole`/`amPerm`)

- **역할 ↔ 주체 매핑 (AmRoleSubject)**
  - `roleOid` + `subjectType`(`USER`/`GROUP`) + `subjectOid`
  - Unique 제약 `(comp_oid, role_oid, subject_type, subject_oid)`
  - `[startTime, endTime)` 반열림 구간(미래 예약 매핑 가능)

- **퍼미션 ↔ 주체 직접 매핑 (AmPermSubject)**
  - `permOid` + `subjectType`(`USER`/`GROUP`) + `subjectOid`
  - `effectType` — `ALLOW`/`DENY` (DENY 우선)
  - `cascadeYn` — 그룹 주체일 때 하위 트리 사용자 전파 여부
  - `[startTime, endTime)` 반열림 구간
  - `condCount` — 비정규화된 연결 조건 수

- **퍼미션-주체 조건 (AmPermSubjectCond)**
  - `permSubjectOid` + `condType`(`IP`/`TIME`/`DEVICE`/`CUSTOM`) + `condOid` + `condName`

- **퍼미션 해시 (AmPermHash) + 해시 ↔ 퍼미션 매핑 (AmPermHashList)**
  - `AmPermHash`: `hashCode`/`hashName` — 여러 퍼미션을 묶은 라벨
  - `AmPermHashList`: `hashOid` + `permOid` + `@ManyToOne`(`amPerm`) — 다대다 해소

- **엔티티 해시 (AmEntityHash) — 도메인 엔티티 ↔ 퍼미션 해시 매핑**
  - `entityType`(예: `CMS_ARTICLE`, `HR_USER`) + `entityTitle` + `permHashOid`

- **외부 시스템 캐시 어댑터 (AmModelCache)**
  - `cacheOid`/`cacheType`/`cacheId`/`cacheData`(JSON 4000자) + `validTime`

- **외부 노출 인터페이스 (InterService 1종)**
  - AmModelInterService — `listRoles(compOid, userOid)` / `listPerms(compOid, userOid)` / `listMenus(compOid, userOid)` (Solid Cache 적재·조회)

- **권한 모델 캐시 (Authority Model Cache)**
  - `amRoleSolidCache` — `AmConst.CacheKey.ROLE_LIST_PREFIX = "AM_ROLE_LIST:"` + userOid
  - `amPermSolidCache` — `AmConst.CacheKey.PERM_LIST_PREFIX = "AM_PERM_LIST:"` + userOid
  - `amMenuSolidCache` — `AmConst.CacheKey.MENU_LIST_PREFIX = "AM_MENU_LIST:"` + userOid
  - AmCacheInvalidationService — prefix 기반 정밀 evict + fallback 전체 evict (`clear()`)

- **이벤트 리스너 (Am*EventListener)**
  - AmRoleEventListener / AmResourceEventListener / AmPermEventListener
  - AmRolePermEventListener / AmRoleSubjectEventListener / AmPermSubjectEventListener
  - AmPermSubjectCondEventListener / AmPermHashEventListener / AmPermHashListEventListener
  - AmEntityHashEventListener
  - 모든 리스너는 `addEventHistory(event)` → `ShareHistory` 기록 + `invalidateCache(event)` → 권한 캐시 evict

- **표준 MSA 모듈 셋 (14종)**
  - now-am-cmm, now-am-service/`-default`, now-am-inter/`-inter-default`
  - now-am-persistence/`-jpa`/`-rest`/`-rest-controller`
  - now-am-graphql-service/`-default`/`-default-controller`
  - now-am-webmvc/`-now-am-webmvc-server`

- **GraphQL 도메인 API**
  - 엔티티별 `get/list/listWithPage/count/countAll` Query
  - 엔티티별 `add/edit/remove` Mutation + `AmResource` 전용 `changeParentOrder`/`changeUseYn`
  - 통합 진입점: `now-am-webmvc-server/src/main/resources/source/graphql/mvc.Am*.graphqls`

- **도메인 이벤트 (`targetType` 매핑)**
  - `AmRole`: `ADD`/`EDIT`/`REMOVE`
  - `AmResource`: `ADD`/`EDIT`/`REMOVE`/`PATH_CHANGE`/`USE_YN_CHANGE`
  - `AmPerm`: `ADD`/`EDIT`/`REMOVE`
  - `AmRolePerm`: `ADD`/`EDIT`/`REMOVE`
  - `AmRoleSubject`: `ADD`/`EDIT`/`REMOVE`
  - `AmPermSubject`: `ADD`/`EDIT`/`REMOVE`
  - `AmPermSubjectCond`: `ADD`/`EDIT`/`REMOVE`
  - `AmPermHash`: `ADD`/`EDIT`/`REMOVE`
  - `AmPermHashList`: `ADD`/`REMOVE` (AbstractInsertEntity 기반)
  - `AmEntityHash`: `ADD`/`EDIT`/`REMOVE`
  - `AmModelCache`: `ADD`/`EDIT`/`REMOVE`

### 제외 범위 (Out-of-Scope)

- **인증/세션/토큰 발급 자체** — `now-login` 도메인의 책임이며, `now-am`은 사용자별 권한 스냅샷만 제공한다.
- **사용자/부서 마스터 자체** — `now-hr` 도메인의 책임이며, `now-am`은 `userOid`/`groupOid` 같은 식별자만 보관한다. 사용자-회사/사용자-부서 관계는 보관하지 않는다.
- **회사(테넌트) 원천 데이터** — `now-corp` 책임이며, `now-am`은 `compOid`/`clientOid`를 식별자로만 받아 사용한다.
- **콘텐츠/AI 자원 자체** — `now-cms`/`now-ai` 책임이며 `now-am`과 분리한다. (`AmEntityHash.entityType`을 통해 권한 부착은 가능하지만 콘텐츠 자체는 보관하지 않음)
- **UI/화면 템플릿** — now-cm-webui의 공통 템플릿과 도메인 화면은 각 도메인 책임이며, `now-am` 자체 관리 화면이 필요한 경우 도메인 화면에서 별도 구현한다.
- **권한 변경 이력 자체의 영속화** — `now-share`의 `ShareHistory`/ShareEventHistoryInterService를 통해 기록된다. `now-am`은 도메인 이벤트 발행까지만 책임진다.
- **외부 시스템 캐시(`AmModelCache`) 데이터의 진실 공급원** — `AmModelCache`는 외부 시스템이 적재하는 캐시 어댑터일 뿐, 그 데이터를 생성하는 것은 다른 도메인의 책임이다.
- **배치/동기화 파이프라인** — `now-sync`/`now-ncf` 책임이며, `now-am`은 원본만 제공한다.
- **다중 tenant 스키마 분리** — 1차 범위에서는 표준 단일 스키마 사용. 필요 시 `persistence-jpa-entity`/`-entity-schema` 모듈을 추가하는 2차 범위로 분리.

### 향후 확장 기능 (Future Enhancements)

- `permAction`/`permScope`/`resType` enum 정식 도입 (현재 DTO에 자유 문자열 보관)
- GraphQL `securitLevel` 오타 정정
- `AmPerm.resDomain` 정합성 보강 (GraphQL에만 존재, DTO 미정의)
- 자동 캐시 evict 일관성 강화 (현재 일부 케이스에서 fallback 전체 evict로 떨어지는 정밀 evict 정책)
- GraphQL Subscription / RSocket 기반 실시간 권한 변경 알림
- 다중 회사(tenant) 스키마 분리(`persistence-jpa-entity` / `persistence-jpa-entity-schema`)
- 권한 평가 비동기 사전 계산 (사용자 권한이 매우 많은 회사를 위한 비동기 워밍 정책)

## 기능 요구사항

> 요구사항 ID는 `now-am` 도메인에서 `FR-` 접두사로 관리한다. 본 PRD는 1.0.0 기준의 초기 ID만 부여하며, 상세 설계/테스트에서 동일 ID를 참조한다.

### 기능 요구사항 목록

| ID | 기능 영역 | 요구사항 | 우선순위 | 상태 |
|---|---|---|---|---|
| FR-001 | 역할 | `AmRole`을 GraphQL `get/list/listWithPage/count/countAll/add/edit/remove`로 CRUD 조회 가능해야 한다. `roleId`/`roleCate`/`delegateYn`/`securityLevel`/`groupOid`를 지원한다. | Must | Draft |
| FR-002 | 퍼미션 | `AmPerm`을 GraphQL로 CRUD 조회 가능해야 한다. `permCode`/`permAction`/`permScope`/`resType`/`clientOid`/`extId`를 지원한다. | Must | Draft |
| FR-003 | 리소스 | `AmResource`를 트리 구조로 CRUD 가능해야 한다. `resType`(`MENU`/`PAGE`/`API`/`BUTTON`), `clientOid`, `ownerUserOid`/`ownerGroupOid`, `permHashOid`를 지원한다. | Must | Draft |
| FR-004 | 매핑 | `AmRolePerm`(역할 ↔ 퍼미션 매핑)을 GraphQL로 CRUD 가능해야 한다. `roleOid` + `permOid` 단위로 매핑하며 `@ManyToOne` lazy 조회를 지원한다. | Must | Draft |
| FR-005 | 매핑 | `AmRoleSubject`(역할 ↔ 주체 매핑)은 `(comp_oid, role_oid, subject_type, subject_oid)` 4-tuple 유니크를 강제하고, `[startTime, endTime)` 반열림 기간을 지원해야 한다. | Must | Draft |
| FR-006 | 매핑 | `AmPermSubject`(퍼미션 ↔ 주체 직접 매핑)은 `effectType`(`ALLOW`/`DENY`)을 보관하고, 동일 `(subject, perm)`에 `ALLOW`/`DENY`가 모두 있어도 `DENY`가 우선 적용되어야 한다. | Must | Draft |
| FR-007 | 매핑 | `AmPermSubject.cascadeYn='Y'` 인 경우 그룹 주체에 대해 그룹의 하위 트리 사용자에게도 매핑이 전파되어야 한다(`cascadeYn='N'`이면 그룹 자체로 매핑된 사용자만). | Should | Draft |
| FR-008 | 매핑 | `AmPermSubjectCond`(퍼미션-주체 조건)는 `condType`(`IP`/`TIME`/`DEVICE`/`CUSTOM`) + `condOid` + `condName`을 보관하고, 권한 평가 시 모든 조건 통과 시에만 매핑이 적용되어야 한다. | Should | Draft |
| FR-009 | 해시 | `AmPermHash`(퍼미션 해시)와 `AmPermHashList`(해시 ↔ 퍼미션 매핑)로 다대다 퍼미션 묶음을 정의하고, `AmResource.permHashOid`/`AmEntityHash.permHashOid`에 부착 가능해야 한다. | Must | Draft |
| FR-010 | 해시 | `AmEntityHash`(엔티티 해시)는 `entityType`(예: `CMS_ARTICLE`, `HR_USER`)에 매핑되는 퍼미션 해시를 보관하여 다른 도메인의 row 단위 권한 부착을 가능하게 한다. | Should | Draft |
| FR-011 | 캐시 어댑터 | `AmModelCache`(외부 시스템 캐시 어댑터)는 `cacheOid`/`cacheType`/`cacheId`/`cacheData`(JSON 4000자)/`validTime`을 보관하여 외부 시스템이 `now-am`에 적재한 캐시 데이터를 보관할 수 있어야 한다. | Could | Draft |
| FR-012 | InterService | AmModelInterService.listRoles(compOid, userOid)는 사용자 본인의 `AmRoleSubject(subjectType=USER)`와 사용자가 속한 그룹의 `AmRoleSubject(subjectType=GROUP)`를 합산해 활성(`[startTime, endTime)`) 매핑만 반환하고, 결과는 `AM_ROLE_LIST:<userOid>` Solid Cache 키로 캐시되어야 한다. | Must | Draft |
| FR-013 | InterService | AmModelInterService.listPerms(compOid, userOid)는 (1) `listRoles` 결과 → `AmRolePerm` → `AmPerm` 경로, (2) `AmPermSubject` 직접 매핑 경로, (3) `AmResource`/`AmEntityHash`의 `permHashOid`를 통한 PermHash 경로 3가지를 합산하고, `DENY` 우선 정책으로 `permCode` 목록을 반환해야 한다. 결과는 `AM_PERM_LIST:<userOid>` Solid Cache 키로 캐시되어야 한다. | Must | Draft |
| FR-014 | InterService | AmModelInterService.listMenus(compOid, userOid)는 `listPerms` 결과의 `permCode`에 매칭되는 `AmResource(resType='MENU', useYn=Y)`를 트리로 구성해 `CmPathNode` 목록으로 반환해야 한다. 결과는 `AM_MENU_LIST:<userOid>` Solid Cache 키로 캐시되어야 한다. | Must | Draft |
| FR-015 | 캐시 evict | AmCacheInvalidationService는 4종 무효화(`invalidateRoleListCache`/`invalidatePermListCache`/`invalidateMenuListCache`/`invalidateAllAuthorityCaches`)과 사용자 단위 정밀 무효화(`*ByUserOids`)를 제공해야 한다. prefix 기반 `remove()` 또는 전체 `clear()`로 동작한다. | Must | Draft |
| FR-016 | 이벤트 + evict | `Am*EventListener`는 도메인 이벤트 수신 후 (1) `addEventHistory` → `ShareHistory` 기록, (2) `invalidateCache` → 영향 사용자 역산 후 권한 캐시 evict, 역산 실패 시 fallback 전체 evict을 수행해야 한다. | Must | Draft |
| FR-017 | 역산 | AmRoleSubjectEventListener.resolveAffectedUserOids는 `subjectType=USER`이면 `[subjectOid]`, `subjectType=GROUP`이면 AmRoleSubjectService.listUserOidsByGroupOid(compOid, subjectOid) 결과(그룹 소속 사용자 전체)를 반환해야 한다. | Must | Draft |
| FR-018 | 리소스 트리 | `AmResource.changeParentOrder`는 부모 lock + `depthOffset` 보정 + 자식 `fullPath`/`nodeDepth` 일괄 갱신을 보장하고 `PATH_CHANGE` 이벤트를 발행해야 한다. | Must | Draft |
| FR-019 | 리소스 트리 | `AmResource.changeUseYn`은 자기 자신과 하위 트리의 `itemStatus`를 토글하고 `USE_YN_CHANGE` 이벤트를 발행해야 한다. | Must | Draft |
| FR-020 | 이벤트 | 모든 변경은 `AbstractEvent` 기반 `Event` 클래스를 통해 발행되어야 하며, `targetType`은 `"AmRole"`/`"AmResource"`/`"AmPerm"`/`"AmRolePerm"`/`"AmRoleSubject"`/`"AmPermSubject"`/`"AmPermSubjectCond"`/`"AmPermHash"`/`"AmPermHashList"`/`"AmEntityHash"`/`"AmModelCache"` 중 하나여야 한다. | Must | Draft |
| FR-021 | InterService 격리 | 외부 도메인은 AmModelInterService 인터페이스로만 `now-am` 자원에 접근해야 하며, 내부 구현(JPA/RestClient) 또는 내부 `*Service`에 직접 의존하지 않는다. | Must | Draft |
| FR-022 | GraphQL 정합성 | GraphQL 스키마의 `securitLevel` 오타는 백엔드 매핑 책임으로 임시 호환되나, 추후 `securityLevel` 정정 시 마이그레이션 정책이 마련되어야 한다. | Could | Draft |
| FR-023 | GraphQL 통합 | now-am-webmvc-server는 `source/graphql/mvc.Am*.graphqls` + `mvc.Am*.scheme.graphqls`를 통합 조립해야 한다. | Must | Draft |
| FR-024 | GraphQL 입력 | 모든 엔티티 Query는 `SearchParam`(columnList/needPage/offset/limit/page/size/sortList) 공통 입력을 지원해야 한다. | Should | Draft |
| FR-025 | 표준 모듈 | 표준 MSA 14모듈 셋이 모두 존재하고 Gradle 빌드가 성공해야 한다. | Must | Draft |
| FR-026 | fallback | `Am*EventListener.invalidateCache`는 `resolveAffectedUserOids` 결과가 null/empty이거나 메서드 호출 중 예외가 발생하면 catch 블록에서 `invalidateAllAuthorityCaches*` (전체 evict)을 호출해야 한다. | Must | Draft |
| FR-027 | 권한 평가 일관성 | AmPermService.listPermByUser/AmResourceService.listMenuByPerms는 Role 경로 + 직접 매핑 + PermHash 경로 3계층 합산 + DENY 우선 정책을 명확히 구현하고 단위 테스트로 보장해야 한다. | Must | Draft |

**우선순위 기준 (MoSCoW)**
- **Must:** 반드시 구현해야 하는 기능
- **Should:** 중요하지만 필수는 아닌 기능
- **Could:** 여건에 따라 구현할 기능
- **Won't:** 이번 범위에서 구현하지 않을 기능

### 기능별 상세 요구사항

#### FR-006: 3계층 권한 합산 + DENY 우선 정책 (대표 상세 예시)

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-006 (FR-013, FR-027과 연관) |
| **기능명** | AmPermService.listPermByUser — 3계층 권한 합산 + DENY 우선 |
| **설명** | 사용자 권한 평가 시 (1) Role 경로, (2) 직접 매핑 경로, (3) PermHash 경로를 합산하고, `effectType='DENY'`가 `'ALLOW'`보다 우선하도록 `permCode` 목록을 반환한다. |
| **목적** | "이 사용자가 이 작업을 할 수 있는가?"에 일관된 답을 보장한다. |
| **우선순위** | Must |
| **관련 사용자** | Authority Administrator, Domain Developer |
| **관련 Use Case** | UC-001, UC-005, UC-006 |
| **선행 조건** | 사용자 미존재 시 빈 리스트. `compOid`/`userOid` 식별 가능. |
| **입력** | `compOid`, `userOid` |
| **출력** | `List<String> permCodes` (DENY 매칭 permCode 제외) |
| **처리 규칙** | BR-001: DENY 우선. BR-002: 3계층 합산. BR-003: 활성 매핑만 (`[startTime, endTime)` + `itemStatus=ENABLED`). BR-004: PermHash 경로는 `AmResource.permHashOid`/`AmEntityHash.permHashOid`에 부착된 모든 해시의 `AmPermHashList` permCode를 합산. |
| **예외 처리** | 사용자 미존재 → 빈 리스트. 캐시 적중 시 즉시 반환. |
| **관련 요구사항** | FR-005(매핑), FR-009(해시), FR-013(listPerms), FR-027(권한 평가 일관성). |

**상세 동작**
1. AmModelInterService.listPerms(compOid, userOid) 호출.
2. `AM_PERM_LIST:<userOid>` 캐시 조회. hit이면 즉시 반환.
3. miss이면 AmPermService.listPermByUser 호출:
   - **Step 1 (Role 경로)**: `listRoles(compOid, userOid)` → roleOid 목록 → `AmRolePerm` → permOid → `AmPerm` → `permCode` set.
   - **Step 2 (직접 매핑)**: `AmPermSubject(subjectType=USER, subjectOid=userOid)` 조회 → permOid + effectType. cascadeYn=GROUP이면 사용자가 속한 그룹의 매핑도 합산.
   - **Step 3 (PermHash 경로)**: `AmResource.permHashOid` 또는 `AmEntityHash.permHashOid`에 부착된 모든 `AmPermHashList.permOid` → `AmPerm` → `permCode` set.
4. DENY 우선 적용: Step 2의 `effectType='DENY'` permCode를 결과 set에서 제외.
5. JSON 직렬화 → `amPermSolidCache.put(...)`.
6. 결과 `List<String>` 반환.

**비즈니스 규칙 (Business Rules)**
- BR-001: 동일 `(subject, perm)`에 `ALLOW`와 `DENY`가 모두 있으면 `DENY` 우선. 결과 permCode 목록에서 제외.
- BR-002: 3계층 권한(Role/직접/PermHash)은 모두 합산. 한 경로에서만 매칭되어도 결과에 포함.
- BR-003: `AmRoleSubject`/`AmPermSubject`의 `[startTime, endTime)` 반열림 구간에 포함되는 매핑만 활성. `endTime`이 null이면 무기한.
- BR-004: `cascadeYn='Y'`인 그룹 매핑은 그룹의 하위 트리 사용자에게 전파. `cascadeYn='N'`이면 그룹 자체로 매핑된 사용자만.
- BR-005: `AmPermSubjectCond`가 연결된 매핑은 권한 평가 시 모든 조건 통과 시에만 적용. 평가 측은 `condType`/`condOid` 기반으로 IP/TIME/DEVICE 등 조건을 평가.

**인수 기준 (Acceptance Criteria)**
- [ ] AC-001: 사용자 U1에게 Role R1이 부여되어 있고, R1은 Perm P1을 포함할 때, `listPerms(U1)` 결과에 `P1.permCode`가 포함된다.
- [ ] AC-002: AC-001 상태에서 `AmPermSubject(U1, P1, effectType=DENY)`가 추가되면, `listPerms(U1)` 결과에서 `P1.permCode`가 제외된다.
- [ ] AC-003: 사용자 U1에게 PermHash H1이 부착된 리소스 R1이 보이고, H1이 P2를 포함할 때, U1이 R1에 접근 가능하면 `listPerms(U1)` 결과에 `P2.permCode`가 포함된다.
- [ ] AC-004: 사용자 U1이 `AmRoleSubject(subjectType=GROUP, subjectOid=G1)`로 G1에 매핑되어 있고, G1에 사용자 5명 소속 시, G1 매핑 추가/수정 시 AmRoleSubjectEventListener가 5명 모두 권한 캐시 evict한다.
- [ ] AC-005: `cascadeYn='N'`인 그룹 매핑은 그룹에 직접 매핑된 사용자 본인에게만 적용된다. 그룹의 다른 사용자에게는 전파되지 않는다.
- [ ] AC-006: `AmRoleSubject(startTime=T_future, endTime=null)`인 미래 예약 매핑은 `listPerms` 결과에 포함되지 않는다 (시간 미도래).
- [ ] AC-007: `AmRoleSubject(startTime=T_past, endTime=T_past1)`인 과거 만료 매핑은 `listPerms` 결과에 포함되지 않는다 (`endTime <= now`).

> FR-001 ~ FR-027 중 본 절은 FR-006을 대표 상세 예시로 다룬다. 다른 Must/Should 항목의 상세 동작/BR/AC는 본 PRD 1.0.0에서 "FR-006과 동일한 형식으로 작성 예정" 상태로 둔다. 우선순위가 `Must`인 항목의 추적 ID/요약/관련 UC는 §13.2에서 보장한다.

## 데이터 요구사항

> 상세 DB 스키마는 `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/entity/*.java`와 `now-am/now-am-webmvc-server/doc/sql/*.dbml.txt`에 정의되어 있다. 본 섹션은 PRD 관점의 데이터 요구사항을 다룬다.

### 주요 데이터 객체

| 데이터 객체 | 설명 | 주요 속성 |
|---|---|---|
| `AmRole` | 역할 정의 | `oid, compOid, groupOid, roleId, roleName, roleCate, delegateYn, securityLevel, roleNote, itemStatus, ...` |
| `AmResource` | 트리형 보호 대상 리소스 | `oid, parentOid, compOid, clientOid, resType, resId, ownerUserOid, ownerGroupOid, permHashOid, resName, resUrl, resIcon, resI18n, fullPath, sortOrder, useYn, ...` |
| `AmPerm` | 퍼미션 정의 | `oid, compOid, groupOid, clientOid, resType, permAction, permScope, permName, permCode, permNote, extId, firstStr, secondStr, thirdStr, ...` |
| `AmRolePerm` | 역할 ↔ 퍼미션 매핑 (M:N 해소) | `oid, compOid, roleOid, permOid, insertUser, insertTime, updateUser, updateTime, ...` |
| `AmRoleSubject` | 역할 ↔ 주체(USER/GROUP) 매핑 (시간 제약) | `oid, compOid, roleOid, subjectType, subjectOid, subjectName, startTime, endTime, ...` + unique `(comp_oid, role_oid, subject_type, subject_oid)` |
| `AmPermSubject` | 퍼미션 ↔ 주체 직접 매핑 (ALLOW/DENY) | `oid, compOid, permOid, subjectType, effectType, subjectOid, subjectName, cascadeYn, condCount, startTime, endTime, ...` |
| `AmPermSubjectCond` | 퍼미션-주체 매핑의 조건 | `oid, permSubjectOid, condType, condOid, condName, ...` |
| `AmPermHash` | 퍼미션 해시 그룹 | `oid, compOid, hashCode, hashName, ...` |
| `AmPermHashList` | 해시 ↔ 퍼미션 매핑 (M:N 해소) | `oid, compOid, hashOid, permOid, ...` |
| `AmEntityHash` | 도메인 엔티티 ↔ 퍼미션 해시 매핑 | `oid, compOid, entityType, entityTitle, permHashOid, ...` |
| `AmModelCache` | 외부 시스템 캐시 어댑터 (DBML만 존재) | `oid, cacheOid, cacheType, cacheId, cacheNote, cacheData, validTime, insertTime, updateTime` |

### 데이터 처리 요구사항

- **DR-001:** `AmRole`/`AmResource`/`AmPerm`/`AmRolePerm`/`AmRoleSubject`/`AmPermSubject`/`AmPermSubjectCond`/`AmPermHash`/`AmPermHashList`/`AmEntityHash`는 모두 `compOid`를 가지며, 회사(`compOid`) 단위로 분리 저장·조회되어야 한다. `AmResource`는 추가로 `clientOid`로 멀티 클라이언트 분리.
- **DR-002:** `AmRoleSubject.subjectType`은 `AmConst.SubjectType.USER`/`GROUP`, `AmPermSubject.effectType`은 `ALLOW`/`DENY`, `AmPermSubject.cascadeYn`은 `Y`/`N`, `AmResource.resType`은 `MENU`/`PAGE`/`API`/`BUTTON` enum 문자열을 따른다. 임의 문자열 금지.
- **DR-003:** `AmRoleSubject`는 `(comp_oid, role_oid, subject_type, subject_oid)` 4-tuple에 대해 Unique 제약을 가지며, 같은 (role, subject) 조합의 중복 매핑을 DB 레벨에서 차단한다.
- **DR-004:** 시간 제약 필드(`AmRoleSubject.startTime`/`endTime`, `AmPermSubject.startTime`/`endTime`)는 epoch millis(Long). `endTime`이 null이면 무기한(`CmConst.Date.END_TIME`로 보정). 권한 평가는 `[startTime, endTime)` 반열림 구간에 포함되는 매핑만 활성으로 본다.
- **DR-005:** 모든 변경은 soft-remove(`itemStatus=DISABLED` 또는 `itemStatus=REMOVED`) 정책을 따른다. row 하드 삭제 금지.
- **DR-006:** 캐시 적재/조회 정책:
  - 권한 모델 캐시(`amRoleSolidCache`/`amPermSolidCache`/`amMenuSolidCache`)는 사용자 OID 단위로 `AmConst.CacheKey.*_PREFIX + userOid` 키 사용.
  - `AmModelCache`는 외부 시스템이 적재하는 JSON 캐시 데이터 어댑터로, 사용자 권한 모델 캐시와 별개. 다른 도구/키 규약/TTL.
- **DR-007:** 영향 사용자 역산 — AmRoleSubjectEventListener.resolveAffectedUserOids는 `subjectType=USER`이면 `[subjectOid]`, `subjectType=GROUP`이면 `listUserOidsByGroupOid`로 그룹 소속 사용자 전체를 반환.

### 데이터 무결성 및 일관성

- **DI-001 (멀티테넌시):** 모든 row가 `compOid`를 보유하여 row 단위 멀티테넌시 분리가 보장된다. `AmResource`는 `clientOid`로 멀티 클라이언트 분리 추가 보장.
- **DI-002 (트리 정합성):** `AmResource`는 자기참조 트리(`parentOid` → `oid`)이며, `parentOid` 변경 시 `depthOffset` 계산으로 자식의 `fullPath`/`nodeDepth`가 일괄 갱신된다(`updateChildrenPath`).
- **DI-003 (시간 제약):** `AmRoleSubject`/`AmPermSubject`의 `[startTime, endTime)` 반열림 구간 모델. 미래 예약 매핑(`startTime > now`)은 활성 평가에서 제외, 과거 만료 매핑(`endTime <= now`)도 제외. 같은 (subject, role/perm) 안에서 기간 겹침은 정합성 무결성 검사로 운영 DB 차원에서 차단.
- **DI-004 (Unique 제약):** `AmRoleSubject`의 `(comp_oid, role_oid, subject_type, subject_oid)` 4-tuple 유니크.
- **DI-005 (캐시 정합성):** 권한 변경 → `Am*EventListener` → 권한 모델 캐시 evict(영향 사용자 정밀 또는 fallback 전체). 역산 실패 시 catch 블록에서 fallback 전체 evict 호출이 보장된다.
- **DI-006 (소프트 삭제):** 모든 row는 `itemStatus`로 활성/비활성/삭제를 표현하며, row 하드 삭제는 금지. 이력/참조 무결성 보호.

### 데이터 보존 및 삭제 정책

- **DP-001 (논리 삭제):** 모든 엔티티는 soft-delete(`itemStatus=REMOVED`/`DISABLED`) 정책을 따른다. row 하드 삭제 금지.
- **DP-002 (이력 보존):** 모든 변경은 `Am*Event`로 발행되어 `now-share.ShareHistory`(`targetType=AmRole`/`AmResource`/...)에 영구 보존된다.
- **DP-003 (캐시 만료):** 권한 모델 캐시 TTL은 `now.soild.cache.am.*.seconds` 설정으로 관리. TTL 경과 후 다음 호출 시 DB 재조회 + 캐시 재적재.
- **DP-004 (AmModelCache):** `cacheData`는 `VARCHAR(4000)`으로 JSON 직렬화. `validTime`이 0이면 무기한, 그 외 epoch millis 만료 시각. 만료 후 외부 시스템이 갱신하지 않으면 stale 가능.
- **DP-005 (개인정보):** `AmRoleSubject.subjectName`/`AmPermSubject.subjectName`은 표시명(스냅샷)이며, `subjectOid`의 진실 공급원은 `now-hr.HrUser`/`HrGroup`. 캐시/이력에서 subjectName이 노출되어도 진실은 `now-hr`.
- **DP-006 (백업/복구):** DB 백업/복구 정책은 통합 서버(now-mvc-server) 운영 정책에 따름. `now-am` 도메인 자체에는 별도 백업 정책 없음.

## 인터페이스 및 연동 요구사항

### 외부 시스템 연동

| ID | 연동 시스템 | 목적 | 연동 방식 |
|---|---|---|---|
| IR-001 | `now-login` (인증) | 로그인 성공 후 사용자 권한 스냅샷 수신 | AmModelInterService.listRoles/listPerms/listMenus 호출 |
| IR-002 | `now-hr` (인사) | 사용자(`HrUser.oid`)/그룹(`HrGroup.oid`) 식별자 일치 보장 | 식별자 일치만, 인터페이스 의존 없음 |
| IR-003 | `now-corp` (회사) | 회사 식별자(`compOid`)/클라이언트 식별자(`clientOid`) 수신 | `compOid`/`clientOid` 매개변수, 인터페이스 의존 없음 |
| IR-004 | `now-share` (변경 이력) | `Am*Event`를 `ShareHistory`로 영속화 | `EventPublisher` → ShareEventHistoryInterService (in-process) |
| IR-005 | `now-cms` / `now-ai` / `now-ct` (콘텐츠·AI·클라이언트) | 자사 도메인 객체에 권한 부착 (PermHash, EntityHash) | `AmEntityHash.entityType` 매핑, `AmResource.permHashOid` 부착 |
| IR-006 | now-mvc-server (통합 서버) | now-am-webmvc-server를 단일 Spring Boot 진입점으로 조립 | Gradle `implementation` 의존 |
| IR-007 | 외부 시스템 (third-party) | `AmModelCache` 테이블에 캐시 데이터 적재 | REST/Rsocket `addAmModelCache` |

### API 요구사항

- **API-001 (GraphQL Query):** 모든 엔티티(`AmRole`/`AmResource`/`AmPerm`/`AmRolePerm`/`AmRoleSubject`/`AmPermSubject`/`AmPermSubjectCond`/`AmPermHash`/`AmPermHashList`/`AmEntityHash`/`AmModelCache`)에 대해 `get(oid)`, `list(searchParam)`, `listWithPage(searchParam)`, `count(searchParam)`, `countAll` 5종 Query를 제공한다.
- **API-002 (GraphQL Mutation):** 모든 엔티티에 대해 `add(input)`, `edit(input)`, `remove(oid)` 3종 Mutation을 제공한다. `AmResource` 추가로 `changeParentOrder(oid, parentOid, preOid)`, `changeUseYn(oid, useYn)` Mutation을 제공한다.
- **API-003 (InterService):** AmModelInterService는 `listRoles(compOid, userOid)`, `listPerms(compOid, userOid)`, `listMenus(compOid, userOid)` 3종 메서드를 외부에 노출한다. 반환 타입은 `List<String>` (roles/perms), `List<CmPathNode>` (menus).
- **API-004 (REST):** now-am-persistence-rest-controller를 통해 원격 Repository REST Controller를 제공하여 MSA 모드에서 다른 서버의 `Am*RestRepository` 호출에 응답한다. (CRUD 표준 endpoints)
- **API-005 (GraphQL 입력):** `SearchParam` 공통 입력(`columnList`, `needPage`, `offset`, `limit`, `page`, `size`, `sortList`)을 모든 List/Count Query에서 지원한다.
- **API-006 (GraphQL 오퍼레이션 명명):** `addAmRole`/`editAmRole`/`removeAmRole`/`getAmRole`/`listAmRole` 등 `{verb}{Entity}` 패턴을 따른다.

### 연동 처리 정책

- **인증/권한 확인:** AmModelInterService 호출 시 `compOid`/`userOid`의 진실성은 `now-hr`/`now-corp`에 위임. `now-am`은 식별자만 신뢰.
- **요청/응답 검증:** 모든 GraphQL Mutation은 enum/length 검증을 `Default*Service` 내부에서 수행. 외부 입력은 `Am*Input` (가변) → `Am*.DTO` (불변) 변환.
- **오류 처리:** 도메인 표준 오류 코드(`DATA_VALIDATE_ERROR` 등) + 필드명을 응답에 포함. `TYPE_MISMATCH`는 트리 부모-자식 타입 불일치 시.
- **중복 요청 처리:** Unique 제약(`AmRoleSubject` 4-tuple) 위반 시 409. 다른 row의 unique 제약은 DTO에 명시되지 않으나 `oid` PK 유니크는 항상 보장.
- **타임아웃/장애:** 권한 모델 캐시 miss → DB 조회 → 캐시 재적재. DB 장애 시 캐시 evict만 성공하고 다음 호출에서 예외.
- **데이터 일관성:** 권한 변경 → `Am*EventListener` AFTER_COMMIT 단계에서 권한 모델 캐시 evict. 영향 사용자 정밀 evict 실패/역산 실패 시 fallback 전체 evict.
- **트랜잭션 경계:** Mutation의 도메인 로직은 `@Transactional` 안에서 실행. `Am*EventListener.on()`은 `Propagation.REQUIRES_NEW` + `TransactionPhase.AFTER_COMMIT`으로 메인 트랜잭션 커밋 후 별도 트랜잭션에서 실행.
- **캐시 일관성:** 캐시 키 prefix(`AmConst.CacheKey.*_PREFIX`) 표준화. 영향 사용자 역산 후 `remove(prefix+userOid)` 정밀 evict, 실패/예외 시 `clear()` 전체 evict.

## 비기능 요구사항

> 비기능 요구사항은 가능한 한 측정 가능한 기준으로 작성한다.

### 성능 (Performance)

| ID | 요구사항 | 목표 | 측정 기준 |
|---|---|---|---|
| NFR-001 | GraphQL 단건 조회 응답 시간 | p95 ≤ 100ms (단일 JVM, H2 기준) | JMH/부하 테스트 |
| NFR-002 | AmModelInterService.listRoles/listPerms/listMenus 캐시 적중 시 | DB 조회 0회, 응답 ≤ 50ms | 캐시 hit-ratio 모니터링 |
| NFR-003 | `Am*EventListener.invalidateCache` 영향 사용자 100명 처리 | ≤ 500ms | 부하 테스트 |

### 확장성 (Scalability)

- **NFR-004:** 표준 MSA 모듈 셋(`cmm`/`service`/`inter`/`persistence`/`graphql-service`/`webmvc`) 분리로 모듈별 독립 확장. JPA ↔ RestClient 어댑터 교체가 가능하도록 인터페이스 기반.
- **NFR-005:** 사용자 권한 row가 매우 많아져도 권한 모델 캐시 적중률이 95% 이상 유지되도록 캐시 키 prefix 표준화 및 캐시 적재/evict 정책 강제.
- **NFR-006:** `AmResource` 트리 깊이 10레벨, row 수 10만 이상에서도 `changeParentOrder`/`changeUseYn`이 트랜잭션 타임아웃(30s) 내 완료. 필요 시 비동기 일괄 갱신 검토.

### 안정성 및 가용성 (Reliability & Availability)

- **NFR-007:** 권한 모델 캐시 무효화는 모든 도메인 Mutation의 AFTER_COMMIT 단계에서 자동 발행되어 일관성 보장. `Am*EventListener.on()`은 `@Async` + `Propagation.REQUIRES_NEW`로 메인 트랜잭션과 분리.
- **NFR-008:** 캐시 evict 실패/역산 실패 시 fallback 전체 evict(`invalidateAllAuthorityCaches*`)로 stale을 방지한다.
- **NFR-009:** 모든 권한 변경은 `ShareHistory`에 자동 영속화되어 감사 추적 및 데이터 유실 방지.
- **NFR-010:** 도메인 불변량(Unique 제약, 시간 제약, DENY 우선, 3계층 합산)은 `*Service` 내부 검증 + DB Unique 제약 이중 방어.

### 보안 (Security)

- **NFR-011:** AmModelInterService만 외부 노출. 내부 `*Service`/`*JPARepository` 직접 의존 금지.
- **NFR-012:** 모든 권한 변경은 `ShareHistory`(`targetType=Am*`)로 감사 추적되어 사후 감사 가능.
- **NFR-013:** `AmModelCache.cacheData`는 외부 시스템이 적재하는 JSON 데이터로, `now-am`은 데이터를 생성/검증하지 않음. 외부 시스템 측에서 인증/권한 책임.
- **NFR-014:** `compOid` 단위 row 분리로 멀티테넌시 데이터 누설 방지. `AmResource.clientOid` 단위로 멀티 클라이언트 분리.
- **NFR-015:** `delegateYn`은 역할 위임 가능 여부 플래그로, 실제 위임 흐름 정책은 별도 슬롯 (현재 1차 범위 외).

### 유지보수성 (Maintainability)

- **NFR-016:** 모든 엔티티는 `DTO`(불변) + `Input`(가변) + `Event`(`AbstractEvent`) 패턴을 따른다. 도메인 어휘는 `GLOSSARY`로 고정.
- **NFR-017:** 단위 테스트로 3계층 권한 합산 + DENY 우선 + 시간 제약 + 영향 사용자 역산 + fallback evict 시나리오가 커버되어야 한다.
- **NFR-018:** 캐시 키 prefix는 `AmConst.CacheKey`에 등록. 매직 스트링 금지.
- **NFR-019:** `itemStatus` 비교는 `CmConst.ItemStatus` 상수만 사용. `"Y"`, `"ENABLED"` 같은 리터럴 비교 금지.

### 관측 가능성 (Observability)

- **NFR-020:** `Am*EventListener.invalidateCache`의 영향 사용자 수, evict 결과, fallback 호출 여부를 로그/메트릭으로 관측 가능해야 한다.
- **NFR-021:** 권한 모델 캐시(`amRoleSolidCache`/`amPermSolidCache`/`amMenuSolidCache`)의 hit-ratio, size, TTL 만료를 메트릭으로 수집.
- **NFR-022:** 모든 `Am*Event` 발행 시 `targetType`/`targetOid`/`eventType`을 구조화 로그로 남긴다.
- **NFR-023:** GraphQL 응답 시간, Mutation 처리 시간을 GraphQL 메트릭으로 수집.
- **NFR-024:** 도메인 예외(`DATA_VALIDATE_ERROR`, `TYPE_MISMATCH`, 도메인 정책 위반)는 표준 오류 코드 + 필드명으로 응답에 포함.

## 사용자 인터페이스 요구사항

> `now-am`은 백엔드 권한 관리 도메인이며, 자체 UI는 제공하지 않는다. 권한/리소스 관리 UI는 도메인 화면(예: now-admin-webmvc)에서 별도 구현되며, 본 섹션은 `now-am`이 노출하는 API 관점의 UI 통합 요구사항을 간략히 다룬다.

### 주요 화면 (권한 관리 콘솔 통합 시)

| 화면 ID | 화면명 | 주요 기능 |
|---|---|---|
| UI-001 | 역할 목록 | `AmRole` GraphQL Query `listAmRole(searchParam)` 페이징, 필터 |
| UI-002 | 역할 등록/편집 | `addAmRole`/`editAmRole` Mutation, `roleId`/`roleCate`/`delegateYn`/`securityLevel` 입력 폼 |
| UI-003 | 리소스 트리 | `AmResource` GraphQL Query `listAmResource` 트리 렌더링, `resType` 필터 |
| UI-004 | 퍼미션 매핑 | `AmPerm` + `AmRolePerm` 매핑, `permCode` 검색 |
| UI-005 | 역할-주체 매핑 | `AmRoleSubject` 매핑, USER/GROUP 선택, `[startTime, endTime)` 입력 |
| UI-006 | 메뉴 관리 | `AmResource(resType='MENU')` 트리 + `permHashOid` 부착 |

### 사용자 경험 요구사항

- 입력 검증 및 오류 표시: 표준 오류 코드(`DATA_VALIDATE_ERROR`, `TYPE_MISMATCH`) + 필드명을 사용자에게 표시
- 로딩 및 처리 상태 표시: Mutation 후 `Am*Event` 발행 결과(영향 사용자 수, evict 결과) 표시
- 트리 시각화: `AmResource` 트리는 `fullPath`/`nodeDepth` 기반 위계 표현, `resType`별 아이콘 구분

### 화면 설계 문서

- 별도 와이어프레임/디자인 문서 없음 (백엔드 도메인)

## 시스템 동작 및 상태 요구사항

### 주요 처리 흐름

**흐름 1: 사용자 권한 평가 (로그인 후)**
1. 다른 도메인이 AmModelInterService.listRoles/listPerms/listMenus(compOid, userOid) 호출.
2. 권한 모델 캐시(`AM_*_LIST:<userOid>`) hit → 즉시 반환.
3. miss → DB 조회 (3계층 권한 합산) + JSON 직렬화 + 캐시 적재.
4. 결과 반환.

**흐름 2: 권한 변경 + 자동 캐시 evict**
1. 관리자가 GraphQL Mutation(`amRoleSubjectAdd` 등) 호출.
2. `Default*Service.add()` → 도메인 검증 → row 영속화.
3. `Am*Event(ADD)` 발행.
4. 트랜잭션 커밋.
5. `Am*EventListener.on(ADD)` (AFTER_COMMIT, REQUIRES_NEW):
   - `addEventHistory` → `ShareHistory` 기록.
   - `invalidateCache` → `resolveAffectedUserOids` → 영향 사용자 권한 캐시 evict (또는 fallback 전체 evict).

**흐름 3: 외부 시스템 캐시 어댑터 (AmModelCache)**
1. 외부 시스템이 REST/Rsocket으로 `addAmModelCache` 호출.
2. `AmModelCache` row 영속화.
3. `AmModelCache.Event(ADD)` 발행 → `ShareHistory` 기록.
4. 권한 모델 캐시와 무관.

### 상태 정의

| 상태 | 설명 | 진입 조건 | 종료 조건 |
|---|---|---|---|
| `READY` | 캐시 미적재 또는 TTL 만료 | 캐시 miss | 캐시 적재 |
| `CACHED` | 권한 모델 캐시 적재됨 | 캐시 put | TTL 만료 또는 evict |
| `EVENT_PUBLISHED` | 도메인 이벤트 발행됨 | Mutation 완료 | Listener 처리 완료 |
| `LISTENER_PROCESSED` | `addEventHistory` + `invalidateCache` 완료 | `on(event)` 호출 | 캐시 evict 완료 |
| `EVICTED_BY_USER` | 영향 사용자 정밀 evict 완료 | `resolveAffectedUserOids` 결과 있음 | `remove(prefix+userOid)` 완료 |
| `EVICTED_ALL` | fallback 전체 evict 완료 | `resolveAffectedUserOids` null/empty/예외 | `clear()` 완료 |

### 상태 전이 규칙

- 허용: `READY → CACHED` (캐시 적재), `CACHED → EVICTED_BY_USER` (정밀 evict), `CACHED → EVICTED_ALL` (fallback evict), `CACHED → READY` (TTL 만료)
- 금지: `EVICTED_BY_USER → CACHED` (자동 복원 안 됨, 다음 호출 시 재적재), `READY → LISTENER_PROCESSED` (Listener는 CACHED 상태에서만 의미)
- 실패 처리: `invalidateCache` 예외 → catch 블록 → `EVICTED_ALL` 보장
- 재시도/복구: 권한 모델 캐시는 다음 호출 시 자동 재적재되므로 명시적 재시도 불필요. `ShareHistory` 발행 실패 시 알림 + 운영 개입.

### 예외 및 장애 처리

| 상황 | 기대 동작 |
|---|---|
| 잘못된 요청 (enum 외 값, length 초과) | `error.code=DATA_VALIDATE_ERROR` + 필드명, 400 |
| 권한 없음 (InterService 호출 시 식별자 불일치) | `now-am`은 식별자만 신뢰. `now-hr`/`now-corp`에 위임. |
| 외부 시스템 장애 (DB 일시 장애) | 캐시 적재 skip, 예외. 다음 호출에서 재시도. |
| 처리 중 오류 (`Am*EventListener.invalidateCache` 예외) | catch 블록 → fallback 전체 evict (`invalidateAllAuthorityCaches*`) |
| 중복 요청 (Unique 제약 위반) | 도메인 표준 409. `AmRoleSubject` 4-tuple 유니크. |
| 역산 실패 (예: `listUserOidsByGroupOid` 예외) | catch → fallback 전체 evict. |
| 캐시 TTL 만료 | 다음 호출 시 DB 재조회 + 캐시 재적재. |

## 제약 사항 및 의존성

### 기술적 제약

- JDK 25 / Spring Boot / GraphQL(`spring-boot-starter-graphql`) / Spring Data JPA / RestClient / QueryDSL 스택을 따른다.
- 표준 MSA 14모듈명을 벗어나는 신규 모듈 추가는 금지한다.
- 캐시는 `now-cm`의 CmSolidCache 추상화를 사용한다. 자체 캐시 구현 금지.
- 도메인 이벤트는 `now-cm`의 `AbstractEvent` + AbstractEventListener 패턴을 따른다.

### 외부 의존성

| 의존 대상 | 설명 | 영향 |
|---|---|---|
| `now-cm` (공통 기반) | `CmmDTO`/`CmmTree`/`CmConst`/AbstractEntity/AbstractEditEntity/AbstractInsertEntity/AbstractTreeEntity/CmSolidCache/`CmPathNode`/`JsonUtil`/`IdGenerator`/`AbstractEvent`/AbstractEventListener/EventHistoryService | `now-cm` 변경은 모든 `now-am-*` 모듈에 영향 |
| `now-inter` (공통 인터페이스) | AmModelInterService 시그니처 표준 | 컨슈머 마이그레이션 동반 |
| `now-share` (변경 이력) | `Am*Event` → `ShareHistory` 영속화 | ShareEventHistoryInterService 변경 영향 |
| `now-hr` (인사) | `subjectOid`이 `HrUser.oid`/`HrGroup.oid`와 일치해야 | `now-hr` 식별자 정책 변경 시 마이그레이션 |
| `now-corp` (회사) | `compOid`/`clientOid` 일치 필요 | 식별자 정책 영향 |
| `now-login` (인증) | 로그인 후 AmModelInterService 호출 | 호출 시점/순서 협의 필요 |
| now-mvc-server (통합 서버) | now-am-webmvc-server 조립 | 부트 정책 변경 영향 |
| 운영 DB (통합 서버) | JPA `spring-boot-starter-data-jpa` | DB 스키마/엔진 정책 |

### 전제 조건 (Assumptions)

- `now-hr`의 `HrUser.oid`/`HrGroup.oid`가 안정적으로 운영되어 `AmRoleSubject`/`AmPermSubject`의 `subjectOid` 매핑이 유효하다.
- `now-corp`의 `compOid`/`clientOid`가 안정적으로 운영되어 `Am*Entity` row의 테넌트/클라이언트 식별이 가능하다.
- `now-share`의 `ShareHistory` 인프라가 동작하여 모든 `Am*Event`가 영속화된다.
- 외부 도메인은 AmModelInterService만 호출하며, 내부 JPA Entity/Repository에 직접 의존하지 않는다.
- 권한 모델 캐시 TTL(`now.soild.cache.am.*.seconds`)이 운영 환경에서 적절히 설정된다.
- DB는 UTF-8 + 동시성 제약을 지원한다 (H2 개발, 운영 DB는 통합 서버 정책).
- `AmModelCache` 데이터를 적재하는 외부 시스템이 자체 인증/권한 책임을 가진다.

## 요구사항 우선순위 및 릴리스 계획

### MVP 범위

최초 릴리스에 반드시 포함되어야 하는 기능이다.

- [x] FR-001 (AmRole CRUD)
- [x] FR-002 (AmPerm CRUD)
- [x] FR-003 (AmResource 트리 CRUD)
- [x] FR-004 (AmRolePerm 매핑)
- [x] FR-005 (AmRoleSubject 매핑 + 시간 제약)
- [x] FR-006 (AmPermSubject 직접 매핑 + DENY 우선)
- [x] FR-009 (AmPermHash/AmPermHashList 다대다)
- [x] FR-012 (listRoles InterService)
- [x] FR-013 (listPerms InterService + 3계층 합산)
- [x] FR-014 (listMenus InterService)
- [x] FR-015 (AmCacheInvalidationService)
- [x] FR-016 (Am*EventListener 자동 evict)
- [x] FR-017 (영향 사용자 역산)
- [x] FR-018 (changeParentOrder)
- [x] FR-019 (changeUseYn)
- [x] FR-020 (AbstractEvent 발행)
- [x] FR-021 (InterService 격리)
- [x] FR-023 (GraphQL 통합)
- [x] FR-025 (표준 MSA 14모듈 셋)
- [x] FR-026 (fallback evict)
- [x] FR-027 (3계층 권한 평가 일관성)

### 릴리스별 기능

| Release | 주요 기능 | 목표 |
|---|---|---|
| MVP (Phase 1~3, 2025-12 ~ 2026-06) | 표준 MSA 14모듈 골격, AmRole/AmResource/AmPerm/AmRolePerm/AmRoleSubject/AmPermSubject CRUD, 3계층 권한 합산 + DENY 우선 | 최소 기능 검증 |
| v1.0 (Phase 4, 2026-09) | AmPermHash/AmPermHashList/AmEntityHash, AmPermSubjectCond, changeParentOrder/changeUseYn, 영향 사용자 역산 + fallback | 정식 서비스 |
| v1.1 (Phase 5, 2026-12) | AmModelCache 외부 시스템 어댑터, AmCacheInvalidationService 정밀/전체 evict 정책, now-mvc-server 조립 | 통합 배포 |
| v2.0 (향후) | permAction/permScope/resType enum 정식 도입, GraphQL securitLevel 오타 정정, AmPerm.resDomain 정합성, 자동 캐시 evict 강화, Subscription/RSocket | 고도화 |

## 검증 및 인수 기준

### 요구사항 검증 방법

| 검증 유형 | 목적 |
|---|---|
| Unit Test | 개별 기능 검증 (Service/Validator/Listener 단위) |
| Integration Test | 모듈 간 연동 검증 (InterService + Cache + Event 통합) |
| API Test | GraphQL/REST API 인터페이스 검증 (mvc.Am*.graphqls 통합) |
| Performance Test | NFR-001~003 성능 목표 검증 |
| Security Test | InterService 격리, 멀티테넌시 분리, 권한 격리 검증 |
| Acceptance Test | 사용자 요구사항(UN-001~016) 충족 검증 |

### 요구사항 추적성 (Traceability)

| 요구사항 ID | 관련 Use Case | 인수 기준 | 테스트 ID |
|---|---|---|---|
| FR-001 | UC-002 | AC-001: AmRole CRUD 정상 동작 | TC-AM-001 |
| FR-002 | UC-003 | AC-002: AmPerm CRUD 정상 동작 | TC-AM-002 |
| FR-003 | UC-007 | AC-003: AmResource 트리 CRUD + changeParentOrder/changeUseYn | TC-AM-003 |
| FR-004 | UC-003 | AC-004: AmRolePerm 매핑 정상 동작 | TC-AM-004 |
| FR-005 | UC-004 | AC-005: AmRoleSubject 4-tuple 유니크 + 시간 제약 | TC-AM-005 |
| FR-006 | UC-005 | AC-001~007: 3계층 합산 + DENY 우선 | TC-AM-006 |
| FR-007 | UC-005 | AC-008: cascadeYn='Y' 그룹 전파 | TC-AM-007 |
| FR-008 | UC-005 | AC-009: AmPermSubjectCond 조건부 적용 | TC-AM-008 |
| FR-009 | UC-006 | AC-010: AmPermHash + AmPermHashList 다대다 | TC-AM-009 |
| FR-010 | UC-006 | AC-011: AmEntityHash 부착 | TC-AM-010 |
| FR-011 | UC-010 | AC-012: AmModelCache 적재/조회 | TC-AM-011 |
| FR-012 | UC-001 | AC-013: listRoles 캐시 적재/조회 | TC-AM-012 |
| FR-013 | UC-001, UC-005 | AC-014: listPerms 3계층 + DENY 우선 | TC-AM-013 |
| FR-014 | UC-008 | AC-015: listMenus 트리 구성 + 캐시 적재 | TC-AM-014 |
| FR-015 | UC-009 | AC-016: AmCacheInvalidationService 4종 + ByUserOids | TC-AM-015 |
| FR-016 | UC-009 | AC-017: EventListener 자동 evict | TC-AM-016 |
| FR-017 | UC-004, UC-009 | AC-018: 영향 사용자 역산 (USER/GROUP) | TC-AM-017 |
| FR-018 | UC-007 | AC-019: changeParentOrder fullPath/nodeDepth 갱신 | TC-AM-018 |
| FR-019 | UC-007 | AC-020: changeUseYn 자기+하위 일괄 | TC-AM-019 |
| FR-020 | UC-002~010 | AC-021: AbstractEvent 11종 targetType 매핑 | TC-AM-020 |
| FR-021 | - | AC-022: 외부 도메인이 InterService만 호출 | TC-AM-021 |
| FR-023 | - | AC-023: mvc.Am*.graphqls 통합 조립 | TC-AM-022 |
| FR-025 | - | AC-024: 표준 MSA 14모듈 빌드 성공 | TC-AM-023 |
| FR-026 | UC-009 | AC-025: fallback 전체 evict (역산 null/empty/예외) | TC-AM-024 |
| FR-027 | UC-001, UC-005 | AC-001~007, 014: 3계층 권한 평가 일관성 | TC-AM-025 |
| NFR-001 | - | 응답 p95 ≤ 100ms (단일 JVM, H2) | PT-AM-001 |
| NFR-002 | - | 캐시 적중 시 DB 0회, ≤ 50ms | PT-AM-002 |
| NFR-026 | - | 영향 사용자 100명 evict ≤ 500ms | PT-AM-003 |
| UN-001~016 | UC-001~012 | 사용자 요구사항 16개 충족 | UAT-AM-001 |

### 완료 기준 (Definition of Done)

- [ ] 모든 Must 요구사항 구현 완료 (FR-001~006, 009, 012~021, 023, 025~027)
- [ ] 모든 필수 인수 기준 충족 (AC-001~025)
- [ ] 단위 테스트 + 통합 테스트 + API 테스트 통과
- [ ] NFR-001~003 성능 기준 충족
- [ ] InterService 격리 + 멀티테넌시 분리 보안 기준 충족
- [ ] 관련 문서 최신화 (`01-Overview`, 권한 용어집)
- [ ] 통합 서버(now-mvc-server) 조립 시 정상 기동 확인
- [ ] 릴리스 승인 완료

## 미결 사항 및 주요 결정

### 미결 사항 (Open Questions)

| ID | 내용 | 담당자 | 상태 |
|---|---|---|---|
| Q-001 | `permAction`/`permScope`/`resType` enum을 DTO에 정식 도입할지(자유 문자열 → enum 강제) | Platform Architect | Open |
| Q-002 | GraphQL `securitLevel` 오타를 정정하면서 마이그레이션 정책(클라이언트 측 버전 분기) | Platform Architect | Open |
| Q-003 | `AmPerm.resDomain` 필드를 DTO에 정식 편입할지, GraphQL 측에서 제거할지 | Platform Architect | Open |
| Q-004 | 자동 캐시 evict 정밀화 — `AmResource.changeUseYn`이 자신 + 하위 트리 일괄 비활성화 시 영향 사용자 정밀 evict 가능 여부 | Platform Architect | Open |
| Q-005 | `AmModelCache` 진실 공급원이 어느 도메인인지 운영 문서화 필요 | Platform Architect | Open |
| Q-006 | `cascadeYn='Y'`의 그룹 트리 전파 깊이 한도 (트리가 깊을 때 성능 영향) | Platform Architect | Open |
| Q-007 | `delegateYn` 활성화 시 실제 위임 흐름(`delegatorUserOid` 등) 정책 슬롯의 구체적 형태 | Platform Architect | Open |
| Q-008 | `AmRoleSubject` 매핑 추가/수정 시 `AmRole` 자체의 권한 캐시 evict도 함께 발행할지 (현재 Role 자체 변경은 모든 사용자 영향) | Platform Architect | Open |

### 주요 결정 사항 (Decisions)

| ID | 결정 내용 | 결정일 | 관련 문서 |
|---|---|---|---|
| D-001 | 3계층 권한 합산 + DENY 우선 정책 채택 | 2025-12-05 | 권한 판정 검증 |
| D-002 | 권한 모델 캐시 키 prefix `AM_ROLE_LIST:`/`AM_PERM_LIST:`/`AM_MENU_LIST:` 표준화 | 2025-12-25 | `AmConst.CacheKey`, GLOSSARY §3.6 |
| D-003 | 영향 사용자 역산 + fallback 전체 evict 정책 채택 | 2026-06-20 | `Am*EventListener.resolveAffectedUserOids` + `invalidateCache` catch 블록 |
| D-004 | AmModelCache ↔ 권한 모델 캐시 명시적 분리 | 2025-12-27 | GLOSSARY §3.6, §3.7 |
| D-005 | `AmResource` 트리 lifecycle `changeParentOrder`/`changeUseYn` 표준화 | 2025-12-21 | DefaultAmResourceService |
| D-006 | 11종 엔티티 + 1종 캐시 어댑터(`AmModelCache`)로 도메인 범위 확정 | 2025-12-27 | GLOSSARY §2 |
| D-007 | `now-am` 표준 MSA 14모듈 셋 채택 | 2025-12-01 | `module-structure` |

## 권한 적용의 세부 조건

- 관리자는 권한 관리 프로젝트(`now-am`)에서 퍼미션, 역할, 리소스, 권한 묶음, 역할-권한, 역할-대상, 퍼미션 대상, 퍼미션 대상 조건을 관리할 수 있어야 한다.
- 시스템은 퍼미션과 역할을 사용자 단위로 조회하여 인증 이후 인가 판단에 사용할 수 있어야 한다.
- 시스템은 리소스별 접근 가능 퍼미션을 해시 기반으로 묶어 저장하고, 동일한 퍼미션 조합을 재사용해야 한다.
- 시스템은 사용자가 가진 퍼미션 목록으로 접근 가능한 메뉴 리소스를 산출할 수 있어야 한다.
- 관리자 화면은 GraphQL API를 통해 각 권한 도메인 객체의 목록 조회, 상세 조회, 입력, 수정, 삭제 기능을 제공해야 한다.
- `now-am`은 공통 아키텍처 가이드에 따라 인터페이스, 기본 구현, 저장소 SPI, JPA 어댑터, GraphQL/API 계층을 분리해야 한다.

## 도메인 모델

### 퍼미션(AmPerm)

퍼미션은 리소스 유형, 동작, 범위 조합으로 정의되는 최소 권한 단위다.

표시 및 관리 정보:
- `clientOid`: 클라이언트 식별자
- `resType`: 리소스 유형
- `permAction`: 권한 동작
- `permScope`: 권한 범위
- `permName`: 권한명
- `permCode`: 권한 코드
- `permNote`: 권한 설명
- `useYn`: 사용 여부
- 등록/수정자 및 등록/수정 시각

구현 요구사항:
- 신규 퍼미션 등록 시 식별자가 없으면 시스템이 OID를 생성해야 한다.
- `permCode`는 `resType`, `permAction`, `permScope`를 `:`로 연결해 생성해야 한다.
- 퍼미션 수정 시 세 구성값 중 하나라도 변경되면 `permCode`를 다시 계산해야 한다.
- 전체 사용자별 퍼미션 목록과 특정 사용자 퍼미션 목록을 제공해야 한다.

### 역할(AmRole)

역할은 여러 퍼미션을 사용자 또는 그룹에 부여하기 위한 권한 묶음이다.

표시 및 관리 정보:
- `groupOid`: 그룹 식별자
- `roleId`: 역할 ID
- `roleName`: 역할명
- `roleCate`: 역할 분류
- `delegateYn`: 위임 가능 여부
- `roleNote`: 역할 설명
- `securityLevel`: 보안 레벨
- `useYn`: 사용 여부
- 등록/수정자 및 등록/수정 시각

구현 요구사항:
- 역할 등록, 수정, 삭제 시 역할 이벤트가 발행되어야 한다.
- 역할 변경 이벤트는 이력 서비스에 변경 전/후 값을 기록할 수 있어야 한다.
- 전체 사용자별 역할 목록과 특정 사용자 역할 목록을 제공해야 한다.

### 역할-권한(AmRolePerm)

역할-권한은 특정 역할에 퍼미션을 부여하는 매핑이다.

관리 정보:
- `roleOid`: 역할 식별자
- `permOid`: 퍼미션 식별자
- `startTime`, `endTime`: 권한 유효 기간
- `useYn`: 사용 여부
- 조회 편의를 위한 `permName`, `permCode`

### 역할-대상(AmRoleSubject)

역할-대상은 사용자, 그룹 등 대상에게 역할을 부여하는 매핑이다.

관리 정보:
- `roleOid`: 역할 식별자
- `subjectType`: 대상 유형
- `subjectOid`: 대상 식별자
- `startTime`, `endTime`: 역할 부여 유효 기간
- `useYn`: 사용 여부
- 조회 편의를 위한 `roleName`, `roleId`, `subjectName`, `subjectId`
- `subjectType`이 `USER`이면 사용자 역할 엔티티로, 그 외 값은 그룹 역할 엔티티로 저장·조회되어야 한다.

### 퍼미션 대상(AmPermSubject)

퍼미션 대상은 특정 퍼미션이 적용되는 대상과 전파 여부를 표현한다.

관리 정보:
- `permOid`: 퍼미션 식별자
- `subjectType`: 대상 유형
- `subjectOid`: 대상 식별자
- `subjectName`: 대상명
- `cascadeYn`: 하위 대상 전파 여부
- `condCount`: 조건 수

### 퍼미션 대상 조건(AmPermSubjectCond)

퍼미션 대상 조건은 퍼미션 대상에 부가 조건을 연결한다.

관리 정보:
- `permSubjectOid`: 퍼미션 대상 식별자
- `condType`: 조건 유형
- `condOid`: 조건 식별자
- `condName`: 조건명

구현 요구사항:
- 조건 추가 또는 삭제 후 해당 퍼미션 대상의 `condCount`를 갱신해야 한다.
- 조건 이벤트는 트랜잭션 커밋 이후 비동기로 처리되어야 한다.
- `subjectType`이 `ATTR`인 퍼미션 대상은 등록 시 자신의 OID를 `subjectOid`로 설정해 속성형 대상을 자기참조로 관리해야 한다.

### 퍼미션 해시(AmPermHash, AmPermHashList)

퍼미션 해시는 리소스에 연결된 퍼미션 목록을 중복 없이 관리하기 위한 권한 조합 식별자다.

관리 정보:
- `AmPermHash`: `hashCode`, `hashName`, `permLsit`
- `AmPermHashList`: `hashOid`, `permOid`, 조회용 `permName`, `permCode`

구현 요구사항:
- 퍼미션 목록은 정렬 후 문자열로 결합하고 SHA-256 해시 및 Base64 URL 인코딩으로 `hashCode`를 생성해야 한다.
- 동일한 `hashCode`가 이미 존재하면 기존 퍼미션 해시를 재사용해야 한다.
- 신규 해시 생성 시 포함된 퍼미션 목록을 `AmPermHashList`로 저장해야 한다.
- 해시 식별자로 포함 퍼미션 목록을 조회할 수 있어야 한다.

### 리소스(AmResource)

리소스는 메뉴, 화면, API 등 접근 제어 대상이며 트리 구조로 관리된다.

표시 및 관리 정보:
- `parentOid`: 상위 리소스 식별자
- `clientOid`: 클라이언트 식별자
- `resType`: 리소스 유형
- `resId`: 리소스 ID
- `ownerUserOid`, `ownerGroupOid`: 소유 사용자/그룹
- `permHashOid`: 연결된 퍼미션 해시
- `resName`, `resUrl`, `resIcon`, `resI18n`: 표시 정보
- `fullPath`, `sortOrder`: 트리 경로 및 정렬
- `useYn`: 사용 여부

구현 요구사항:
- 리소스 등록 시 OID, `fullPath`, `sortOrder`를 자동 산정해야 한다.
- 상위 리소스가 있으면 상위 `fullPath`를 기준으로 하위 경로를 구성해야 한다.
- 부모 또는 정렬 순서 변경 시 형제 리소스 정렬값을 조정하고 경로 변경 이벤트를 발행해야 한다.
- 리소스 삭제는 물리 삭제가 아니라 `useYn = N` 처리로 수행되어야 한다.
- 리소스 비활성화 시 자기 자신과 하위 리소스의 사용 여부를 함께 변경해야 한다.
- 리소스 활성화 시 비활성 상위 리소스가 있으면 자기 자신만 활성화하지 않아야 한다.
- 리소스에 퍼미션 목록을 추가하면 기존 퍼미션과 병합하여 새 퍼미션 해시를 연결해야 한다.
- 리소스에서 퍼미션을 삭제하면 남은 퍼미션 목록 기준으로 새 퍼미션 해시를 연결하거나 빈 값으로 변경해야 한다.
- 리소스의 현재 퍼미션 목록은 `permHashOid` 기준으로 조회해야 한다.
- 퍼미션 목록 또는 클라이언트+퍼미션 목록으로 접근 가능한 메뉴 리소스를 조회할 수 있어야 한다.

## GraphQL API 요구사항

각 GraphQL 도메인은 기본적으로 다음 Query를 제공해야 한다.

- `get(oid: String!)`: 단건 조회
- `list(searchParam: SearchParam)`: 목록 조회
- `listWithPage(searchParam: SearchParam)`: 페이징 목록 조회
- `count(searchParam: SearchParam)`: 조건별 건수 조회
- `countAll`: 전체 건수 조회

각 GraphQL 도메인은 기본적으로 다음 Mutation을 제공해야 한다.

- `add(input: ...Input)`: 등록
- `edit(input: ...Input)`: 수정
- `remove(oid: String!)`: 삭제 또는 삭제 처리

현재 공개한 루트 필드와 담당 컨트롤러는 권한 필드 표를 따른다. 퍼미션 해시의 도메인 모델과 공개되는 해시 목록 스키마를 구분한다.

`amResource`는 추가로 다음 API를 제공해야 한다.

- `listPerms(oid: String!, searchParam: SearchParam)`: 리소스에 연결된 퍼미션 목록 조회
- `changeParentOrder(oid: String!, parentOid: String!, preOid: String)`: 리소스 부모/정렬 변경
- `changeUseYn(oid: String!, useYn: String!)`: 리소스 사용 여부 변경
- `addPermList(oid: String!, permList: [String]!)`: 리소스에 퍼미션 목록 추가
- `removePerm(oid: String!, permOid: String!)`: 리소스에서 퍼미션 제거

## REST 저장소 이력

AM의 REST 클라이언트 어댑터와 저장소 컨트롤러는 커밋 `66e981a3b`에서 제거됐다. 현재 관리 서버의 저장소 구현은 JPA다. 과거 REST 연산 목록은 `git show 66e981a3b^:now-am/now-am-persistence-rest-controller`로 제거 직전 소스를 찾아 확인할 수 있다. REST 재도입은 별도 요구사항 결정이 필요하다.

## 관리자 화면 요구사항

역할 화면은 서버 템플릿 매핑 → 역할 템플릿 → 페이지 JS와 역할 그리드 설정에서 추적한다. 아래 표는 관리 기능 요구사항이다. 각 항목의 독립 화면 제공 여부와 동작은 매핑 및 해당 페이지에서 확인한다.

| 화면 | 주요 표시 필드 | 필수 관리 기능 |
| --- | --- | --- |
| 권한(AmPerm) | `clientOid`, `resType`, `permAction`, `permScope`, `permName`, `permCode`, `permNote`, `useYn` | 목록, 필터, 상세, 입력, 수정, 삭제 |
| 권한 해시(AmPermHash) | `hashCode`, `hashName` | 목록, 상세, 입력, 수정, 삭제 |
| 권한 해시 목록(AmPermHashList) | `hashOid`, `permOid`, `permName`, `permCode` | 목록, 상세, 입력, 수정, 삭제 |
| 퍼미션 대상(AmPermSubject) | `permOid`, `subjectType`, `subjectOid`, `cascadeYn`, `condCount` | 목록, 상세, 입력, 수정, 삭제 |
| 퍼미션 대상 조건(AmPermSubjectCond) | `permSubjectOid`, `condType`, `condOid` | 목록, 상세, 입력, 수정, 삭제 |
| 리소스(AmResource) | `parentOid`, `clientOid`, `resType`, `resId`, `permHashOid`, `resName`, `resUrl`, `fullPath`, `sortOrder`, `useYn` | 목록, 필터, 상세, 입력, 수정, 삭제 |
| 역할(AmRole) | `groupOid`, `roleId`, `roleName`, `roleCate`, `delegateYn`, `securityLevel`, `useYn` | 목록, 필터, 상세, 입력, 수정, 삭제 |
| 역할-권한(AmRolePerm) | `roleOid`, `permOid`, `startTime`, `endTime`, `useYn` | 목록, 상세, 입력, 수정, 삭제 |
| 역할-대상(AmRoleSubject) | `roleOid`, `subjectType`, `subjectOid`, `startTime`, `endTime`, `useYn` | 목록, 상세, 입력, 수정, 삭제 |

## 데이터 및 관계 요구사항

- 하나의 역할은 여러 퍼미션과 연결될 수 있다.
- 하나의 역할은 여러 대상에게 부여될 수 있다.
- 역할 대상은 `USER`와 `GROUP` 유형에 따라 서로 다른 JPA 엔티티로 저장될 수 있다.
- 하나의 퍼미션은 여러 대상 및 조건과 연결될 수 있다.
- 하나의 리소스는 하나의 `permHashOid`를 통해 여러 퍼미션 조합과 연결된다.
- 같은 퍼미션 조합은 동일한 퍼미션 해시를 재사용한다.
- 리소스는 `parentOid`, `fullPath`, `sortOrder`를 통해 트리 구조를 유지한다.
- 모든 주요 도메인 객체는 `useYn`, 등록자/등록시각, 수정자/수정시각 등 운영 메타데이터를 보유한다.

## 비기능 및 아키텍처 요구사항

- 서비스 인터페이스는 공통 DTO에 의존하고, 서비스 기본 구현은 저장소 SPI에 의존한다. JPA 구현체 선택은 관리자 서버의 조립 책임이다.
- GraphQL 서비스는 비즈니스 서비스 인터페이스를 호출해야 하며, 컨트롤러는 GraphQL 진입점 역할만 수행해야 한다.
- 이벤트 후처리는 트랜잭션 커밋 이후 비동기로 처리되어야 한다.
- 리소스 삭제는 하위 리소스와 권한 관계에 영향을 주므로 실제 삭제보다 사용 여부 변경을 우선해야 한다.
- 사용자별 역할/권한 조회 결과는 인가 판단에 사용되므로 일관된 사용자 식별자(`userOid`) 기준으로 제공되어야 한다.
