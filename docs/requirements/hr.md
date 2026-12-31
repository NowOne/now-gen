---
type: Requirements
title: "인사 도메인 요구"
description: "인사 도메인의 제품 범위와 조직 및 인사 관리 기능, 이관 시점의 수락 조건을 정리한다."
tags: [요구사항, 인사, 도메인]
---
# 인사 · 도메인 요구

[요구 색인](README.md) · [구현 패턴](../design/patterns.md) · [검증](../review/checks.md)

`now-hr` · 이관 시점의 범위와 검증 조건이다. 설계안·보류·과거 판정은 현행 구현의 증거로 사용하지 않는다.

## 제품 범위

### 포함 범위 (In-Scope)

이번 범위는 `now-hr` 도메인의 표준 MSA 14모듈 셋과 5종 핵심 엔티티, 그리고 이를 외부에 노출하는 2종 InterService 제공에 집중한다.

- **사용자 (HrUser) — 업무 사용자**
  - `userId`/`userName`/`userAlias`/`familyName`/`givenName`/`middleName`
  - `userStatus`(`UserStatusType`: `INIT`/`CHANGE_PW`/`ACTIVE`/`REJECT`/`SLEEPER`/`LEAVE`/`OUT`)
  - `division`(`UserDivisionType`: `EMPLOYEE`/`CONTRACTOR`/`SYSTEM`)
  - `deptOid` — 현재 대표 부서 OID 스냅샷 (진실 공급원은 `HrGroupUser(orgYn=Y)`)
  - 연락처 평문/암호문/해시 동시 보관: `userEmail`/`userEmailEnc`/`handPhone`/`handPhoneEnc`/`personalEmail`/`personalEmailEnc`/`homePhone`/`homePhoneEnc`
  - 검증 필드: `emailVfYn`/`phoneVfYn`
  - 직위/직책/직급: `positionOid`/`dutyOid`/`gradeOid`(OID + 이름 캐시)
  - `syncYn`/`syncSource`/`delUserId` — 외부 동기화 + 삭제 추적

- **그룹 (HrGroup) — 트리형 사용자 집합**
  - `groupType`(`GroupType`: `DEPT`/`VG`)
  - `groupId`/`groupName`/`ownerOid`/`groupNote`
  - `parentOid`/`fullPath`/`nodeDepth`/`sortOrder` — `CmmTree` 상속, DEPT만 계층 의미
  - VG의 세부 목적은 `HrGroupMeta.vgPurpose`로 표현

- **사용자-그룹 관계 (HrGroupUser) — 소속/대표/예약**
  - `orgYn = Y` (대표 부서) — 사용자 1명당 정확히 1개, 기간 영구(`START_TIME`~`END_TIME`)
  - `orgYn = N` (일반 관계) — `[startTime, endTime)` 반열림 구간, 동일 (user, group) 겹침 금지
  - `joinTime` — 최초 합류 시각(불변)
  - `jobOid`/`jobCode`/`jobName` — 직무
  - `sortOrder`/`otherNote`

- **메타 확장 속성**
  - `HrUserMeta` — 사용자당 `(metaType, metaValue, metaName)` 1:N. `PLANNED_DEPT`/`MANAGEMENT_DEPT` 표준 키 보유
  - `HrGroupMeta` — 그룹당 `(metaType, metaValue, typeOid, metaName)` 1:N. VG 세부 목적 등

- **사용자 상태 전이 서비스 (HrUserStatusService)**
  - `confirmAdmission(userOid, payloadDeptOid, updateUser)` — `EMPLOYEE INIT → ACTIVE` 전이, `PLANNED_DEPT` 메타 제거 + 대표 부서 관계(`orgYn=Y`) 승격
  - `resign(userOid, updateUser)` — 활성 사용자 → `OUT`, `cleanupForOut`로 일반 관계 종료/무효화
  - `cleanupForOut(userOid, outTime, updateUser)` — 시작된 일반 관계는 `endTime=outTime`으로 종료, 미래 예약은 `itemStatus=DISABLED`로 무효화 + `FUTURE_RESERVED_RELATION_INVALIDATED` 이벤트 발행

- **부서 lifecycle (HrGroupService)**
  - `add`/`edit`/`remove`/`getByGroupId`/`repairDeptFullPath`
  - `changeParentOrder(oid, parentOid, preOid)` — 부모 lock + `depthOffset` 보정 + `PATH_CHANGE` 이벤트
  - `changeUseYn(oid, useYn)` — 자신 + 하위 DEPT 일괄 비활성화, `USE_YN_CHANGE` 이벤트
  - HrGroupValidator가 DEPT/VG의 삭제·비활성화 정책 강제

- **대표 부서 lifecycle (HrGroupUserService)**
  - `add` 시 이미 활성 대표 부서가 있으면 자동 무효화
  - `edit`에서 `orgYn=Y` 변경 시 `REPRESENTATIVE_DEPT_CHANGE` 이벤트 발행
  - `remove`는 row 삭제 대신 `itemStatus=DISABLED`로 무효화
  - `terminateAdditionalGroupRelation(groupUserOid, endTime, actorUserOid)` — 일반 관계 종료
  - `getUserCount(groupType)` — 그룹별 사용자 수 집계
  - `groupList(groupType, userOid)` — 사용자에 속한 그룹 목록

- **외부 노출 인터페이스 (InterService 2종)**
  - HrUserInfoInterService — `get(oid)`/`getByUserId(userId)`/`add(dto)`/`listNames(oidList)` (캐시 + 복호화 후처리)
  - HrGroupInterService — `listDept(compOid)`/`listVuGroup(compOid)`/`listGroupUser(compOid, groupOid)`/`listNames(oidList)` (메타 결합 + 캐시)

- **표준 MSA 모듈 셋 (14종)**
  - now-hr-cmm, now-hr-service/`-default`, now-hr-inter/`-default`
  - now-hr-persistence/`-jpa`/`-rest`/`-rest-controller`
  - now-hr-graphql-service/`-default`/`-default-controller`
  - now-hr-webmvc/`-webmvc-server`

- **GraphQL 도메인 API**
  - 엔티티별 `get/list/listWithPage/count/countAll` Query
  - 엔티티별 `add/edit/remove` Mutation + 도메인 특수 메서드 (`changeUseYn`, `changeParentOrder`, `terminateAdditionalGroupRelation`, `cleanupForOut`)
  - 통합 진입점: `now-hr-webmvc-server/src/main/resources/graphqlall/`(`root.schema.graphqls`, `common.graphqls`)

- **도메인 이벤트 (`targetType` 매핑)**
  - `HrUser`: `ADD`/`EDIT`/`REMOVE`/`ROLLBACK`
  - `HrGroup`: `ADD`/`EDIT`/`REMOVE`/`PATH_CHANGE`/`USE_YN_CHANGE`
  - `HrGroupUser`: `ADD`/`EDIT`/`REMOVE`/`REPRESENTATIVE_DEPT_CHANGE`/`FUTURE_RESERVED_RELATION_INVALIDATED`
  - `HrUserMeta`/`HrGroupMeta`: `ADD`/`EDIT`/`REMOVE`

### 제외 범위 (Out-of-Scope)

- **인증/세션/토큰 발급 자체** — `now-login` 도메인의 책임이며, `now-hr`는 사용자 상태와 그룹 소속만 다룬다.
- **회사/법인/클라이언트 원천 데이터** — `now-corp`/`now-ct` 책임이며, `now-hr`는 `compOid`를 식별자로만 받아 사용한다.
- **역할·메뉴·접근 권한 모델** — `now-am` 책임이며, `now-hr`는 "이 사용자가 어떤 그룹에 속하는가"만 보장한다.
- **콘텐츠·AI 자원** — `now-cms`/`now-ai` 책임이며 `now-hr`와 분리한다.
- **UI/화면 템플릿** — now-cm-webui의 공통 템플릿과 도메인 화면은 각 도메인 책임이며, `now-hr` 자체 관리 화면이 필요한 경우 도메인 화면에서 별도 구현한다.
- **부서/사용자 변경 이력 자체의 영속화** — `now-share`의 `ShareHistory`/ShareEventHistoryInterService를 통해 기록된다. `now-hr`는 도메인 이벤트 발행까지만 책임진다.
- **배치/동기화 파이프라인** — `now-sync`/`now-ncf` 책임이며, `now-hr`는 원본만 제공한다.
- **다중 tenant 스키마 분리** — 1차 범위에서는 표준 단일 스키마 사용. 필요 시 `persistence-jpa-entity`/`-entity-schema` 모듈을 추가하는 2차 범위로 분리.

### 향후 확장 기능 (Future Enhancements)

- GraphQL Subscription / RSocket 기반 실시간 알림 (현재 RSocket 패턴은 DTO에 일부 흔적만 남아있음)
- 다중 회사(tenant) 스키마 분리(`persistence-jpa-entity` / `persistence-jpa-entity-schema`)
- `REPRESENTATIVE_DEPT_CHANGE` / `FUTURE_RESERVED_RELATION_INVALIDATED` 이벤트의 WebHook / 메시지 큐 발행(권한부터 현재는 in-process 이벤트)
- 계정 휴면/재활성화 정책 자동화(`SLEEPER` → `ACTIVE` 전이를 HrUserStatusService 메서드로 표준화)
- 기간 겹침 사전 경고 UI(관리자 UI에서 같은 (user, group) 일반 관계의 겹침 위험을 사전 표시)
- 부서 트리 변경의 비동기 fullpath 재계산(트랜잭션 외부)

## 기능 요구사항

> 요구사항 ID는 `now-hr` 도메인에서 `FR-` 접두사로 관리한다. 본 PRD는 1.0.0 기준의 초기 ID만 부여하며, 상세 설계/테스트에서 동일 ID를 참조한다.

### 기능 요구사항 목록

| ID | 기능 영역 | 요구사항 | 우선순위 | 상태 |
|---|---|---|---|---|
| FR-001 | 사용자 | `HrUser`를 GraphQL `get/list/listWithPage/count/countAll/add/edit/remove`로 CRUD 조회 가능해야 한다. `userStatus`/`division`은 `UserStatusType`/`UserDivisionType` enum을 따른다. | Must | Draft |
| FR-002 | 사용자 | HrUserValidator가 `division`/`userStatus` enum 외 값, `SYSTEM + INIT` 조합을 거절해야 한다. | Must | Draft |
| FR-003 | 사용자 | `division=SYSTEM` 사용자 등록 시 시스템 부서(`HrConst.Group.SYSTEM_DEPT`)에 `orgYn=N` 일반 관계가 자동 생성되어야 한다. | Must | Draft |
| FR-004 | 그룹 | `HrGroup`을 트리 구조로 관리하고 `groupType`(`DEPT`/`VG`)에 따라 lifecycle 정책을 다르게 적용해야 한다. | Must | Draft |
| FR-005 | 그룹 | HrGroupService.changeParentOrder는 부모 lock + `groupType` 일치 + `depthOffset` 보정 + 자식 `fullPath`/`nodeDepth` 일괄 갱신을 보장하고 `PATH_CHANGE` 이벤트를 발행해야 한다. | Must | Draft |
| FR-006 | 그룹 | HrGroupService.remove/`changeUseYn`은 DEPT에 대해 하위 부서 존재, 활성 대표 부서(자기 자신/하위 트리) 사용 중일 때 거절해야 한다. | Must | Draft |
| FR-007 | 그룹 | HrGroupValidator는 VG 삭제 시 활성 그룹 사용자 존재 시 거절해야 하며, 비활성화는 사용자 존재와 무관하게 허용해야 한다. | Must | Draft |
| FR-008 | 관계 | `HrGroupUser`는 `orgYn=Y`(대표 부서)와 `orgYn=N`(일반 관계) 두 의미를 모두 표현하고, `add/edit/terminateAdditionalGroupRelation/remove/cleanupForOut`로 변경 가능해야 한다. | Must | Draft |
| FR-009 | 관계 | 사용자 1명당 활성 `orgYn=Y` 관계는 정확히 1개여야 한다. `add`/`edit` 경로에서 기존 대표 부서가 있으면 자동 무효화되어야 한다. | Must | Draft |
| FR-010 | 관계 | `orgYn=N` 일반 관계는 `[startTime, endTime)` 반열림 구간으로 표현되며, 동일 (user, group) 안에서 기간이 겹치는 관계가 존재해서는 안 된다(`validateNoPeriodOverlap`). | Must | Draft |
| FR-011 | 관계 | HrGroupUserValidator는 `orgYn=Y` 시 사용자 미존재/`SYSTEM` 사용자, 그룹 미존재/비활성/`VG`를 거절하고, `orgYn=N` 시 `startTime` 누락과 `startTime >= endTime`을 거절해야 한다. | Must | Draft |
| FR-012 | 관계 | HrGroupUserService.remove는 row 삭제 대신 `itemStatus=DISABLED`로 무효화해야 한다. | Must | Draft |
| FR-013 | 상태 전이 | HrUserStatusService.confirmAdmission은 `EMPLOYEE INIT` 사용자를 `ACTIVE`로 전환하고, `payloadDeptOid` 또는 `PLANNED_DEPT` 메타 값을 후보 부서로 사용해 `orgYn=Y` 대표 부서 관계를 생성(기존 대표 부서 자동 무효화)하며, `PLANNED_DEPT` 메타를 제거해야 한다. | Must | Draft |
| FR-014 | 상태 전이 | HrUserStatusService.resign은 사용자를 `OUT`으로 전환하고 `cleanupForOut`로 시작된 일반 관계는 `endTime=outTime`으로 종료, 미래 예약(`startTime > outTime`)은 `itemStatus=DISABLED`로 무효화하며 `FUTURE_RESERVED_RELATION_INVALIDATED` 이벤트를 발행해야 한다. | Must | Draft |
| FR-015 | 상태 전이 | `OUT` 사용자를 다시 다른 상태로 변경하려는 `HrUser.edit` 시도는 거절되어야 하며, 재입사는 새 `HrUser` 생성을 통해서만 가능해야 한다. | Must | Draft |
| FR-016 | 상태 전이 | HrUserStatusService의 전이는 `@Transactional`로 보호되어야 한다. | Must | Draft |
| FR-017 | 메타 | `HrUserMeta`는 `PLANNED_DEPT`/`MANAGEMENT_DEPT` `metaType`에 대해 값이 활성 `DEPT` OID임을 검증해야 한다. | Must | Draft |
| FR-018 | 메타 | `HrUserMeta`/`HrGroupMeta`는 "현재 확장 속성"만 보관하고, 과거 이력 자체는 도메인 이벤트로만 추적되어야 한다. | Must | Draft |
| FR-019 | InterService | HrUserInfoInterService.get/getByUserId는 `hrUserCache`와 `idToOidCache`를 사용하고 `isOrigin=true`에서만 평문 연락처를 복호화해 반환해야 한다. | Must | Draft |
| FR-020 | InterService | HrGroupInterService.listDept/listVuGroup은 `compOid` 단위로 캐시(`HR_DEPT_LIST:`/`HR_VUGROUP_LIST:` prefix)하고 `HrGroupMeta`를 결합해 반환해야 한다. | Must | Draft |
| FR-021 | InterService | `Hr*InterService.listNames(oidList)`는 `Map<oid, name>` 형태로 일괄 매핑을 제공해야 한다. | Must | Draft |
| FR-022 | InterService | 외부 도메인은 HrUserInfoInterService/HrGroupInterService 인터페이스로만 `now-hr` 자원에 접근해야 하며, 내부 `*Service`나 JPA Entity/Repository에 직접 의존하지 않는다. | Must | Draft |
| FR-023 | GraphQL | now-hr-webmvc-server는 `graphqlall/root.schema.graphqls` + `common.graphqls` + 도메인별 `*.graphqls`를 통합 조립해야 한다. | Must | Draft |
| FR-024 | GraphQL | 모든 엔티티 Query는 `SearchParam`(columnList/needPage/offset/limit/page/size/sortList) 공통 입력을 지원해야 한다. | Should | Draft |
| FR-025 | 이벤트 | 모든 변경은 `AbstractEvent` 기반 `Event` 클래스를 통해 발행되어야 하며, `targetType`은 `"HrUser"`/`"HrGroup"`/`"HrGroupUser"`/`"HrUserMeta"`/`"HrGroupMeta"` 중 하나여야 한다. | Must | Draft |
| FR-026 | 이벤트 | `HrGroupUser.REPRESENTATIVE_DEPT_CHANGE` 이벤트는 `data`에 `actorUserOid`/`sourceType`/`changeReason`을 동봉해야 한다. | Should | Draft |
| FR-027 | 이벤트 | `HrGroupUser.FUTURE_RESERVED_RELATION_INVALIDATED` 이벤트는 `data`에 `actorUserOid`/`outTime`을 동봉해야 한다. | Should | Draft |
| FR-028 | 표준 모듈 | 표준 MSA 14모듈 셋이 모두 존재하고 Gradle 빌드가 성공해야 한다. | Must | Draft |
| FR-029 | 비밀번호 변경 플래그 | `HrUser.userStatus=CHANGE_PW`인 사용자는 `userStatus.valid=true`로 시스템 사용 가능 상태이지만, 보안/로그인 흐름에서 추가 처리가 필요하다. 도메인 외부에서 정책을 평가한다. | Could | Draft |

**우선순위 기준 (MoSCoW)**
- **Must:** 반드시 구현해야 하는 기능
- **Should:** 중요하지만 필수는 아닌 기능
- **Could:** 여건에 따라 구현할 기능
- **Won't:** 이번 범위에서 구현하지 않을 기능

### 기능별 상세 요구사항

#### FR-009: 사용자 1명당 대표 부서 1개 (대표 상세 예시)

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-009 |
| **기능명** | 사용자 1명당 대표 부서(`orgYn=Y`) 1개 보장 |
| **설명** | 사용자 1명당 활성 `orgYn=Y` `HrGroupUser`가 정확히 1개여야 한다. `add`/`edit`에서 기존 대표 부서가 있으면 자동 무효화 후 신규/변경 row를 저장한다. |
| **목적** | "이 사용자의 부서는 무엇인가"라는 질문에 일관된 답을 보장하고, 권한·결재·보고 라인의 비결정성을 제거한다. |
| **우선순위** | Must |
| **관련 사용자** | HR Administrator, Domain Developer |
| **관련 Use Case** | UC-002, UC-006 |
| **선행 조건** | 사용자 미존재 거절; 대상 그룹이 활성 `DEPT`; `SYSTEM` 사용자는 대표 부서 관계 불가(HrGroupUserValidator). |
| **입력** | `HrGroupUserInput{userOid, groupOid, orgYn="Y", insertUser, updateUser}` 또는 `editHrGroupUserInput{oid, orgYn="Y", groupOid, updateUser}` |
| **출력** | 저장된 `HrGroupUser.DTO` (필요 시 `previousRepresentativeDept`/`savedRepresentativeDept`/`actorUserOid`를 `data`에 동봉한 `REPRESENTATIVE_DEPT_CHANGE` 이벤트) |
| **처리 규칙** | BR-001: 사용자 1명당 활성 `orgYn=Y` ≤ 1. BR-002: `orgYn=Y` 관계는 `startTime=START_TIME`, `endTime=END_TIME` 영구. BR-003: `SYSTEM` 사용자는 대표 부서 관계 불가. |
| **예외 처리** | 사용자 미존재/`SYSTEM` → 거절; 그룹 미존재/비활성/`VG` → 거절. |
| **관련 요구사항** | FR-008(관계), FR-011(검증), FR-026(이벤트). |

**상세 동작**
1. `addHrGroupUser(input orgYn=Y, ...)` 호출.
2. HrGroupUserValidator.validateRepresentativeDept 실행:
   - `HrUser` 미존재 또는 `SYSTEM` 사용자이면 `error.code=DATA_VALIDATE_ERROR` + `userOid`.
   - `HrGroup` 미존재/비활성/`VG`이면 `error.code=DATA_VALIDATE_ERROR` + `groupOid`.
3. `hasRepresentativeDept(dto)`로 동일 사용자 활성 `orgYn=Y` 존재 여부 확인.
4. 존재하면 `repository.invalidateCurrentRepresentativeDept(userOid)`로 모두 `DISABLED` 처리.
5. `normalizeAddPeriod`에서 `orgYn=Y` → `startTime=START_TIME`, `endTime=END_TIME` 보정.
6. `oid` 미지정이면 `IdGenerator`로 신규 oid 발급.
7. `super.add`로 row 등록. `HrGroupUser.Event(ADD)` 발행.

**기본 흐름 (대표 부서 변경)**
1. `editHrGroupUser(input orgYn=Y, groupOid=G2, ...)` 호출.
2. HrGroupUserValidator.validateRepresentativeDept 실행.
3. `normalizeEditPeriod`로 `orgYn=Y` 보정.
4. `currentRepresentativeDept(userOid)` 조회 → `G1`.
5. `G2 ≠ G1`이면 `repository.invalidateCurrentRepresentativeDept(userOid)` 호출.
6. `super.edit(dto)` 호출.
7. `G2 ≠ G1`이면 `publishRepresentativeDeptChangeEvent(G1, savedDTO, updateUser, "SERVICE", reason)` 호출 → `data`: `actorUserOid`/`sourceType`/`changeReason`.

**비즈니스 규칙 (Business Rules)**
- BR-001: 사용자 1명당 활성 `orgYn=Y` ≤ 1 (정확히 1개 또는 0개). `INIT`/거절/이력 상태에 따라 0개도 허용.
- BR-002: `orgYn=Y` 관계는 `startTime=START_TIME`, `endTime=END_TIME` 영구.
- BR-003: `SYSTEM` 사용자는 `orgYn=Y` 대표 부서 관계 불가.
- BR-004: `orgYn=Y` → `orgYn=Y` 변경 시 `REPRESENTATIVE_DEPT_CHANGE` 이벤트 발행.

**인수 기준 (Acceptance Criteria)**
- [ ] AC-001: 동일 사용자(`EMPLOYEE INIT`)로 `addHrGroupUser(orgYn=Y, groupOid=G1)` 호출 시 row 1개가 생성되고 활성 `orgYn=Y`가 정확히 1개이다.
- [ ] AC-002: AC-001 상태에서 `addHrGroupUser(orgYn=Y, groupOid=G2)` 호출 시 `G1`은 `itemStatus=DISABLED`로 무효화되고 `G2`가 신규 생성된다.
- [ ] AC-003: `SYSTEM` 사용자에 대해 `addHrGroupUser(orgYn=Y, ...)` 호출 시 거절된다.
- [ ] AC-004: `addHrGroupUser(orgYn=Y, groupOid=VG)` 호출 시 거절된다.
- [ ] AC-005: `editHrGroupUser(orgYn=Y, groupOid=G2)`로 `G1 → G2` 변경 시 `REPRESENTATIVE_DEPT_CHANGE` 이벤트가 `data`와 함께 발행된다.
- [ ] AC-006: `editHrGroupUser(orgYn=Y, groupOid=G1)`로 동일 그룹 재편집 시 `REPRESENTATIVE_DEPT_CHANGE` 이벤트가 발행되지 않는다.

> FR-001 ~ FR-029 중 본 절은 FR-009를 대표 상세 예시로 다룬다. 다른 Must/Should 항목의 상세 동작/BR/AC는 본 PRD 1.0.0에서 “FR-009와 동일한 형식으로 작성 예정” 상태로 둔다. 우선순위가 `Must`인 항목의 추적 ID/요약/관련 UC는 §13.2에서 보장한다.

## 데이터 요구사항

> 상세 DB 스키마는 `now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/*.java`에 정의되어 있다. 본 섹션은 PRD 관점의 데이터 요구사항을 다룬다.

### 주요 데이터 객체

| 데이터 객체 | 설명 | 주요 속성 |
|---|---|---|
| `HrUser` | 업무 사용자 (Workforce User) | `oid, compOid, userId, userStatus, division, deptOid, userName, familyName, givenName, middleName, userAlias, userEmail, userEmailEnc, handPhone, handPhoneEnc, emailVfYn, phoneVfYn, userGender, birthDay, personalEmail, personalEmailEnc, homePhone, homePhoneEnc, positionOid, positionName, gradeOid, gradeName, dutyOid, dutyName, userPicture, userLocale, userNote, syncYn, syncSource, delUserId, ...` |
| `HrGroup` | 트리형 사용자 집합 (DEPT/VG) | `oid, compOid, groupType, groupId, groupName, ownerOid, groupNote, parentOid, fullPath, nodeDepth, syncYn, syncSource, itemStatus, ...` |
| `HrGroupUser` | 사용자-그룹 관계 (대표/일반) | `oid, compOid, groupOid, userOid, jobOid, jobCode, jobName, orgYn, sortOrder, otherNote, joinTime, startTime, endTime, syncYn, syncSource, itemStatus, ...` |
| `HrUserMeta` | 사용자 확장 속성 (현재) | `oid, userOid, metaType, metaValue, metaName, itemStatus, ...` |
| `HrGroupMeta` | 그룹 확장 속성 (현재) | `oid, groupOid, metaType, metaValue, typeOid, metaName, itemStatus, ...` |

### 데이터 처리 요구사항

- **DR-001:** `HrUser`/`HrGroup`/`HrGroupUser`/`HrUserMeta`/`HrGroupMeta`는 모두 `compOid`를 가지며, 회사(`compOid`) 단위로 분리 저장·조회되어야 한다.
- **DR-002:** `HrUser.userStatus`는 `UserStatusType`, `HrUser.division`은 `UserDivisionType`, `HrGroup.groupType`은 `GroupType` enum 문자열을 따른다.
- **DR-003:** `HrUser.deptOid`은 현재 대표 부서 OID 스냅샷이며, 진실 공급원은 `HrGroupUser(orgYn=Y, itemStatus=ENABLED)`. `confirmAdmission`/`cleanupForOut` 경로에서 동기화된다.
- **DR-004:** `HrGroup`은 `CmmTree`의 `parentOid`/`fullPath`/`nodeDepth` 일관성을 트랜잭션 내에서 보장해야 한다. 부모 변경 시 `depthOffset`으로 자식 일괄 갱신.
- **DR-005:** `HrGroupUser(orgYn=Y)`는 사용자 1명당 활성 1개. `HrGroupUser(orgYn=N)`은 동일 (user, group) 내에서 `[startTime, endTime)` 반열림 구간 겹침 금지.
- **DR-006:** `HrGroupUser.startTime`이 `null` 또는 `START_TIME`이면 `DateUtil.currentTime()`으로 보정. `endTime`이 `null` 또는 `START_TIME`이면 `END_TIME`(무기한)으로 보정. 대표 부서(`orgYn=Y`)는 항상 `[START_TIME, END_TIME)`.
- **DR-007:** `HrUserMeta`의 `metaType=PLANNED_DEPT`/`MANAGEMENT_DEPT`는 값이 활성 `DEPT` OID임을 보장한다.
- **DR-008:** `HrUser`의 `userEmail`/`handPhone`/`personalEmail`/`homePhone`은 평문 + Enc + Hash 컬럼을 보유한다. 평문은 `isOrigin=true` 호출에서만 노출.

### 데이터 무결성 및 일관성

- `HrUser.oid`/`HrGroup.oid`/`HrGroupUser.oid`/`HrUserMeta.oid`/`HrGroupMeta.oid`는 50자 이내 문자열 PK.
- `HrGroupUser`: `(userOid, groupOid, orgYn, itemStatus, [startTime, endTime))`이 한 행의 논리키. `(userOid, orgYn="Y", itemStatus="ENABLED")` 조합은 1개 이하.
- `HrGroup`은 `CmmTree` 트리 무결성(부모 존재, 순환 참조 금지).
- 트랜잭션 내에서 "원본 row 갱신 + Event 발행 + HR_DEPT_LIST/HR_VUGROUP_LIST 캐시 evict 트리거"가 원자적으로 처리되어야 한다(캐시 evict는 FR-019/FR-020에 따라 후속 처리 가능).
- 동시성: `HrGroupUser(orgYn=Y)` 추가/변경은 동일 사용자 row에 대한 동시성을 row-level 락 또는 `select for update`로 직렬화.

### 데이터 보존 및 삭제 정책

- 보존 기간: `HrUser` row는 회원 탈퇴(`OUT`) 후에도 남는다(deleted user oid가 다른 테이블과 연관 관계를 위해). `delUserId`로 삭제 추적.
- 논리 삭제/물리 삭제: `HrGroupUser.remove`는 row 삭제 대신 `itemStatus=DISABLED`. `HrGroup.remove`도 `itemStatus=DISABLED`. 일반 row 변경은 soft delete 우선.
- 백업/복구: now-mvc-server의 통합 DB 백업 정책에 따름. `now-hr` 자체는 백업 정책을 별도 두지 않는다.
- 민감 정보: 사용자 연락처 평문/암호문/해시 동시 보관. 평문은 `isOrigin=true` 호출에서만 복호화되어 노출.

## 인터페이스 및 연동 요구사항

### 외부 시스템 연동

| ID | 연동 시스템 | 목적 | 연동 방식 |
|---|---|---|---|
| IR-001 | `now-cm` | 공통 베이스(`CmmDTO`, `CmmTree`), `UserStatusType`/`UserDivisionType`/`GroupType` enum, CmSolidCache, `StaticKeyCryptor` | Gradle `api`/`implementation` 의존 |
| IR-002 | `now-inter` | 공통 InterService 베이스(컨슈머가 의존하는 표준 시그니처) | Gradle `api` 의존 |
| IR-003 | `now-share` | `Hr*Event`를 받아 `ShareHistory`로 영속화 (대표 부서 변경, 부서 트리 변경, 메타 변경, 예약 관계 무효화 등) | `EventPublisher` → ShareEventHistoryInterService |
| IR-004 | now-mvc-server | now-hr-webmvc-server를 단일 Spring Boot 진입점으로 조립 | Gradle `implementation` 의존 (now-admin-mvc-server 등) |
| IR-005 | `now-corp` / `now-ct` | 회사/클라이언트 식별자(`compOid`/`clientOid`) 수신 | `compOid` 매개변수, 인터페이스 의존 없음 (식별자만) |
| IR-006 | `now-login` / `now-am` | 인증/인가 흐름에서 사용자·부서 정보 조회 | HrUserInfoInterService/HrGroupInterService 호출 |
| IR-007 | `now-cms` / `now-ai` | 콘텐츠·AI 처리에서 사용자/부서 참조 | `Hr*InterService` 호출 (읽기 전용) |
| IR-008 | 운영 DB (통합 서버) | `HrUser`/`HrGroup`/`HrGroupUser`/`HrUserMeta`/`HrGroupMeta` 원본 영속 | JPA(`spring-boot-starter-data-jpa`) |

### API 요구사항

- **API-001 (GraphQL Query):** 엔티티별 `getXxx(oid)` / `listXxx(searchParam)` / `listWithPageXxx(searchParam)` / `countXxx(searchParam)` / `countAllXxx` 제공.
- **API-002 (GraphQL Mutation):** 엔티티별 `addXxx(input)` / `editXxx(input)` / `removeXxx(oid)` 제공. HrGroupService.changeUseYn / `changeParentOrder`, HrGroupUserService.terminateAdditionalGroupRelation / `cleanupForOut` 등 도메인 특수 Mutation 제공.
- **API-003 (REST Persistence):** now-hr-persistence-rest로 단일 JVM 외부에서 호출 가능한 REST 컨트롤러(now-hr-persistence-rest-controller) 제공.
- **API-004 (InterService):** 2종 InterService(HrUserInfoInterService, HrGroupInterService)를 통해 다른 도메인에서 호출 가능. 시그니처 안정성 보장(메이저 버전 시 호환성 정책 별도).
- **API-005 (페이징/검색 표준):** `SearchParam`/`Sort`/`SearchColumn` 공통 입력으로 모든 엔티티의 페이지/정렬/조건 검색 지원.

### 연동 처리 정책

- **인증/권한:** now-hr-webmvc-server GraphQL 게이트웨이는 `now-login`/`now-am` 정책에 따름. 사용자 연락처 평문은 `isOrigin=true` 호출 경로에서만 노출.
- **요청/응답 검증:** 모든 GraphQL Mutation은 `*Input` 검증을 Service 단에서 수행.
- **오류 처리:** 표준 에러 포맷(`{valid:false, errorMap:{code,message}}`)을 사용. GraphQL은 표준 GraphQL Error 포맷.
- **중복 요청:** `HrGroupUser(orgYn=Y)` 추가/변경은 사용자 1명당 활성 1개 불변량을 row-level 락 + Validator로 보조 검출.
- **타임아웃/장애:** now-hr-persistence-rest로 외부 호출 시 타임아웃/재시도 정책은 `now-inter` 정책에 따름.
- **데이터 일관성:** 캐시 evict는 FR-019/FR-020(원본 트랜잭션 내부 후속 처리) 정책에 따름. 사용자/부서 변경 시 캐시 무효화 누락 방지를 위해 캐시 키 prefix(`HrConst.CacheKey`)를 표준화한다.

## 비기능 요구사항

### 성능 (Performance)

| ID | 요구사항 | 목표 | 측정 기준 |
|---|---|---|---|
| NFR-001 | 단건 GraphQL 조회 응답 시간 | p95 ≤ 100ms (단일 JVM, H2, 캐시 적중) | 캐시 적중 단건 `getXxx` 측정 |
| NFR-002 | 페이지 GraphQL 조회 응답 시간 | p95 ≤ 300ms (페이지 크기 20, H2) | `listWithPageXxx` 측정 |
| NFR-003 | 사용자 캐시 적중 시 응답 시간 | p95 ≤ 10ms | `hrUserCache` 적중 시 HrUserInfoInterService.get 측정 |
| NFR-004 | 부서/VG 목록 캐시 적중 시 응답 시간 | p95 ≤ 10ms | HrGroupInterService.listDept 측정 |

### 확장성 (Scalability)

- **NFR-005:** JPA 어댑터와 RestClient 어댑터를 교체 가능하도록 Repository 인터페이스를 추상화한다.
- **NFR-006:** L1 캐시는 Caffeine 사이즈 정책으로 메모리 사용량을 통제한다(기본 10,000 entries, 운영 시 조정).
- **NFR-007:** 신규 엔티티 추가 시 표준 MSA 모듈명(`*-cmm`/`*-service`/`*-inter`/...)을 따르며, 14모듈 외 신규 모듈 도입은 금지한다.
- **NFR-008:** 부서/VG 목록 캐시는 `compOid` 단위로 분리되어 회사 수 증가에 따른 캐시 키 분산을 허용한다.

### 안정성 및 가용성 (Reliability & Availability)

- **NFR-009:** now-hr-webmvc-server는 무중단 배포/롤링 업데이트를 지원한다(통합 서버 정책에 따름).
- **NFR-010:** 캐시(L1/L2) 장애는 DB 조회를 통해 fallback하며, 응답 실패로 이어지지 않아야 한다.
- **NFR-011:** 도메인 불변량(1명 1대표, 기간 겹침 금지, 부서 lifecycle 정책 위반) 검증은 Validator + Service에서 트랜잭션 내에서 보장한다.

### 보안 (Security)

- **NFR-012:** `HrUser`의 이메일·연락처 평문은 `isOrigin=true` 호출에서만 노출. 평문/암호문/해시 컬럼을 함께 보관하고 HrUserInfoInterService.decryptOrigin이 후처리 책임.
- **NFR-013:** `SYSTEM` 사용자에 대해 `orgYn=Y` 대표 부서 관계 생성 시도는 거절되어야 한다(보안·정책).
- **NFR-014:** 모든 도메인 변경은 `Hr*Event`를 통해 발행되며, `targetType`이 그대로 `ShareHistory.targetType`으로 흘러가 `actorUserOid`/`actorClientIp`/`actorUserAgent`/`sessionId`/`requestId`가 함께 기록되어 감사 추적이 가능해야 한다.

### 유지보수성 (Maintainability)

- **NFR-015:** `now-hr` 모듈은 `구조 가이드`의 표준 MSA 14모듈 명명 규칙을 따른다.
- **NFR-016:** 모든 엔티티는 `DTO`(불변) + `Input`(가변) + `Event`(`AbstractEvent`) + `Id` 4종 클래스 패턴을 따른다.
- **NFR-017:** 빌드는 `./gradlew :now-hr:now-hr-webmvc-server:build`로 수행 가능해야 한다.
- **NFR-018:** 도메인 어휘는 인사 용어집에 정의하고 사용처에서 연결한다.

### 관측 가능성 (Observability)

- **NFR-019:** 모든 GraphQL 요청은 `requestId`/`sessionId`를 로그에 포함한다.
- **NFR-020:** 도메인 이벤트 발행 카운트(`targetType`별)는 메트릭으로 노출되어 운영 대시보드에서 조회 가능해야 한다.
- **NFR-021:** 캐시 적중률(`hrUserCache`/`idToOidCache`/`HR_DEPT_LIST`/`HR_VUGROUP_LIST`)은 메트릭으로 노출된다.
- **NFR-022:** 부서 lifecycle 거절(`childDept`/`currentRepresentativeDept`/`currentRepresentativeDeptInTree`/`vgGroupUser`) 카운트는 운영 알림 대상이다.

## 사용자 인터페이스 요구사항

> `now-hr`는 백엔드 도메인이므로 자체 관리 UI는 1차 범위에서 제공하지 않는다. 본 섹션은 향후 관리 UI가 추가될 때를 위한 가이드이다.

### 주요 화면

| 화면 ID | 화면명 | 주요 기능 |
|---|---|---|
| UI-001 | (향후) 사용자 관리 화면 | `HrUser` 등록/입사 확정/검색 (도메인 표준 now-cm-webui 기반) |
| UI-002 | (향후) 부서/그룹 관리 화면 | `HrGroup` 트리 편집/이동/비활성화, VG 자동 생성 |
| UI-003 | (향후) 사용자-그룹 관계 화면 | `HrGroupUser` 등록/종료, 겸직/예약 관계의 기간 편집 |
| UI-004 | (향후) 도메인 이벤트 조회 화면 | `Hr*Event` 발행 로그, `REPRESENTATIVE_DEPT_CHANGE`/`FUTURE_RESERVED_RELATION_INVALIDATED` 조회 |

### 사용자 경험 요구사항

- 도메인 표준 템플릿(now-cm-webui)을 그대로 사용하며, 화면 골격은 도메인 표준 패턴을 따른다.
- 입력 검증 오류는 도메인 표준 오류 표시 패턴(`errorMap`)으로 일관되게 표시한다.
- 도메인 특수 오류 코드(`childDept`/`currentRepresentativeDept`/`periodOverlap`/`rehireCreatesNewHrUser` 등)는 화면에서 의미가 분명한 한국어 안내문으로 표시한다.

### 화면 설계 문서

- 1차 범위에서는 별도 Wireframe/UI Design/Prototype 문서 없음. 향후 UI-001~004가 확정되면 WebUI 구조와 연동하여 별도 문서 추가.

## 시스템 동작 및 상태 요구사항

### 주요 처리 흐름

**흐름 A: 신규 사용자 등록 + Event 발행 + (SYSTEM 시) 시스템 부서 관계 생성**

1. HR 관리자가 GraphQL `addHrUser(input)` 호출.
2. now-hr-graphql-service-default-controller가 HrUserGqlService로 라우팅.
3. DefaultHrUserService.add가 HrUserValidator.validate → enum 보정 + oid 입력.
5. HrUserEntity 영속화.
7. `division=SYSTEM`이면 HrGroupUserService.add(orgYn=N, groupOid=SYSTEM_DEPT, ...) 호출.
8. `HrUser.Event(ADD, savedDTO, dto)` 발행 → `ShareHistory(targetType="HrUser", actionType=ADD)` 기록.
9. now-hr-graphql-service-default가 결과를 GraphQL 응답으로 반환.

**흐름 B: 입사 확정 (INIT → ACTIVE)**

1. HR 관리자가 `confirmAdmission(userOid, payloadDeptOid, updateUser)` 호출.
2. 사용자 조회 + `EMPLOYEE`/`CONTRACTOR` + `INIT` 검증.
3. HrUserMetaService.get(userOid, PLANNED_DEPT)로 입사 예정 부서 조회.
4. `payloadDeptOid` ↔ `plannedDeptOid` 불일치 검사.
5. 후보 부서가 활성 `DEPT`인지 검증.
6. `HrUser`를 `userStatus=ACTIVE`, `itemStatus=ENABLED`, `deptOid=candidateDeptOid`로 갱신.
7. HrGroupUserService.add(orgYn=Y, groupOid=candidateDeptOid, ...) 호출 → 기존 활성 `orgYn=Y`가 있으면 `invalidateCurrentRepresentativeDept`로 자동 무효화.
8. HrUserMetaService.remove(PLANNED_DEPT)로 메타 제거.
9. 갱신된 `HrUser.DTO` 반환.

**흐름 C: 퇴사 + 일반 관계 정리**

1. HR 관리자가 `resign(userOid, updateUser)` 호출.
2. 사용자 조회. 이미 `OUT`이면 즉시 반환.
3. HrGroupUserService.cleanupForOut(userOid, outTime=now, updateUser) 호출.
4. 일반(`orgYn=N`) 활성 관계를 순회:
   - `startTime <= outTime < effectiveEndTime` (이미 시작) → `endTime=outTime`으로 **종료**(`terminateRelation`).
   - `startTime > outTime` (미래 예약) → `itemStatus=DISABLED`로 **무효화**(`invalidateRelation`) + `FUTURE_RESERVED_RELATION_INVALIDATED` 이벤트 발행.
5. `HrUser.userStatus=OUT`으로 변경. row는 남긴다.

**흐름 D: 대표 부서 변경 이벤트 발행**

1. HR 관리자가 `editHrGroupUser(input orgYn=Y, groupOid=G2, ...)` 호출. 기존 대표 부서가 `G1`이었다고 가정.
2. HrGroupUserValidator.validateRepresentativeDept 실행.
3. `normalizeEditPeriod`로 보정.
4. `currentRepresentativeDept(userOid)` 조회 → `G1`.
5. `G2 ≠ G1`이면 `repository.invalidateCurrentRepresentativeDept(userOid)` 호출.
6. `super.edit(dto)` 호출.
7. `G2 ≠ G1`이면 `publishRepresentativeDeptChangeEvent(G1, savedDTO, updateUser, "SERVICE", reason)` → `data`: `actorUserOid`/`sourceType`/`changeReason`.

**흐름 E: 부서 캐시 조회**

1. 호출 측이 HrGroupInterService.listDept(compOid) 호출.
2. `HrConst.CacheKey.DEPT_LIST_PREFIX + compOid` 키로 Solid Cache hit 시도.
3. miss면 HrGroupService.list(groupType=DEPT, itemStatus=ENABLED) 조회 + HrGroupMetaService.list(groupOid IN ...)로 메타 결합.
4. JSON 직렬화 후 캐시 적재 (`now.soild.cache.hr.dept.list.seconds`, 기본 300초).
5. 결과 반환.

### 상태 정의

| 상태 | 설명 | 진입 조건 | 종료 조건 |
|---|---|---|---|
| `INIT` | 사용자 초기화/승인 전 | 신규 등록 또는 입사/가입 대기 | `confirmAdmission`(`ACTIVE`) / 거절(`REJECT`) |
| `CHANGE_PW` | 비밀번호 변경 필요 | 시스템 사용 가능. 보안/로그인 흐름 추가 처리 필요. | 비밀번호 변경 후 `ACTIVE` |
| `ACTIVE` | 정상 활성 | `confirmAdmission` / 상태 복원 | `LEAVE` / `SLEEPER` / `REJECT` / `OUT` |
| `REJECT` | 거절 | 회원 요청 거절 | 영구(시스템 사용 불가) |
| `SLEEPER` | 휴면 | 장기 미사용 등 정책에 의해 | 정책에 따라 재활성화 |
| `LEAVE` | 휴직 | 휴직 처리 | `ACTIVE` 복귀 / `OUT` |
| `OUT` | 회원 탈퇴/퇴사 | `resign` | 영구(재입사는 새 `HrUser`) |
| `REPRESENTATIVE_DEPT_SET` | 대표 부서 활성 (`orgYn=Y`, `itemStatus=ENABLED`) | `confirmAdmission` / `addHrGroupUser` | `edit`/`cleanupForOut`/`resign` |
| `ADDITIONAL_RELATION_ACTIVE` | 일반 관계 활성 (`orgYn=N`, `itemStatus=ENABLED`, `[startTime, endTime)` 포함) | `addHrGroupUser(orgYn=N)` | `endTime` 도달 / `invalidate` |
| `CACHED_HR_USER` | 사용자 캐시 적재 | HrUserInfoInterService.get 성공 | TTL 만료 또는 evict |
| `CACHED_DEPT_LIST` / `CACHED_VUGROUP_LIST` | 부서/VG 목록 캐시 적재 | `listDept`/`listVuGroup` 성공 | TTL 만료 또는 evict |

### 상태 전이 규칙

- 허용: `INIT → ACTIVE`(`confirmAdmission`), 임의 상태 → `OUT`(`resign`), `OUT`은 영구(재입사 시 새 `HrUser`).
- 허용: `ACTIVE ↔ LEAVE` / `ACTIVE ↔ SLEEPER` / `CHANGE_PW → ACTIVE` (도메인 외부 정책).
- 허용: `HrGroupUser(orgYn=Y, ACTIVE)` ↔ `DISABLED`(`add`/`edit`/`cleanupForOut`/`resign`).
- 허용: `HrGroupUser(orgYn=N, ACTIVE)` ↔ `DISABLED`(미래 예약 무효화) 또는 `endTime`으로 종료.
- 금지: `OUT → ACTIVE`를 동일 `HrUser`로 되돌리는 행위(`rehireCreatesNewHrUser`로 거절).
- 금지: `SYSTEM` 사용자에 `orgYn=Y` 대표 부서 관계 생성(HrGroupUserValidator).
- 금지: `orgYn=Y`/`orgYn=N` 혼합 row 삭제(`remove`는 `itemStatus=DISABLED`로 무효화).
- 실패 시: `confirmAdmission`/`resign` 실패는 트랜잭션 롤백, 사용자에게 오류 코드 반환.
- 재시도: 캐시 evict 실패는 재시도하지 않고 후속 보정 작업으로 분리(통합 서버 정책).

### 예외 및 장애 처리

| 상황 | 기대 동작 |
|---|---|
| 잘못된 GraphQL 입력 | `errorMap` 형식 400 응답 |
| 권한 없는 호출 | GraphQL Error(`UNAUTHORIZED`) |
| 외부 마이크로서비스(`-rest`) 장애 | 타임아웃 후 5xx + 재시도 정책(`now-inter`) |
| `SYSTEM + INIT` 조합 등록 시도 | `error.code=systemInitUser` |
| `EMPLOYEE INIT → ACTIVE`를 `HrUser.edit`로 시도 | `error.code=employeeAdmissionConfirmation` |
| `OUT` 사용자 재활성화 시도 | `error.code=rehireCreatesNewHrUser` |
| 후보 부서(`payloadDeptOid`/`plannedDeptOid`) 불일치 | `error.code=plannedDept` |
| 후보 부서 미존재/비활성/`VG` | `error.code=representativeDepartmentCandidate` |
| `orgYn=Y` 사용자 미존재/`SYSTEM` | `error.code=DATA_VALIDATE_ERROR` + `userOid` |
| `orgYn=Y` 그룹 미존재/비활성/`VG` | `error.code=DATA_VALIDATE_ERROR` + `groupOid` |
| `orgYn=N` `startTime` 누락 | `error.code=DATA_VALIDATE_ERROR` + `startTime` |
| `orgYn=N` `startTime >= endTime` | `error.code=DATA_VALIDATE_ERROR` + `period` |
| 동일 (user, group) `orgYn=N` 기간 겹침 | `error.code=periodOverlap` |
| DEPT 삭제 시 하위 부서 존재 | `error.code=childDept` |
| DEPT 삭제 시 대표 부서 사용 중 | `error.code=currentRepresentativeDept` |
| DEPT 비활성화 시 자기/하위 트리 대표 부서 사용 중 | `error.code=currentRepresentativeDept`/`currentRepresentativeDeptInTree` |
| VG 삭제 시 그룹 사용자 존재 | `error.code=vgGroupUser` |
| 부서 부모 `groupType` 불일치 | `error.code=TYPE_MISMATCH` + `groupType` |
| 캐시(L1/L2) 장애 | DB 결과로 fallback, 경고 로그 + 메트릭 |

## 제약 사항 및 의존성

### 기술적 제약

- JDK 25 / Spring Boot / GraphQL / Spring Data JPA / RestClient / QueryDSL 스택 사용.
- 표준 MSA 14모듈 명명 규칙(`구조 가이드`)을 따른다.
- `now-cm`의 `CmmDTO`/`CmmTree`/`UserStatusType`/`UserDivisionType`/`GroupType`/CmSolidCache/`StaticKeyCryptor`/`AbstractEvent` 베이스를 사용한다.
- Lombok + Jakarta Annotation 사용.
- H2(개발/테스트), 운영 DB는 통합 서버(now-mvc-server) 정책에 따름.

### 외부 의존성

| 의존 대상 | 설명 | 영향 |
|---|---|---|
| `now-cm` | 공통 베이스 (DTO/Enum/Cache/암호화) | 베이스 변경 시 `now-hr-*` 전체 재컴파일 |
| `now-inter` | 공통 인터페이스 | InterService 시그니처 안정성 영향 |
| `now-share` | 변경 이력 | `Hr*Event`를 `ShareHistory`로 영속화하는 흐름 영향 |
| now-mvc-server | 통합 서버 | bootJar 조립/배포 단위 영향 |
| 운영 DB | `HrUser`/`HrGroup`/`HrGroupUser` 등 원본 | DB 스키마/백업 정책 영향 |
| `now-login`/`now-am` | 인증/인가 | HrUserInfoInterService/HrGroupInterService 정책 합의 필요 |
| `now-corp`/`now-ct` | 회사/클라이언트 | `compOid` 식별자만 수신(쓰기 없음) |

### 전제 조건 (Assumptions)

- 다른 도메인은 HrUserInfoInterService/HrGroupInterService를 통해 `now-hr`에 접근하며, JPA Entity/Repository에 직접 의존하지 않는다.
- `UserStatusType`/`UserDivisionType`/`GroupType` enum의 canonical 값은 `now-cm`에서 관리하며, `now-hr`는 이를 그대로 사용한다.
- GraphQL 스키마 통합 디렉토리(`graphqlall/`)는 now-hr-webmvc-server 단독 부트에 충분하다.
- 캐시 무효화는 그룹/prefix 단위 evict로 충분히 대응 가능하다.
- `now-share`의 ShareEventHistoryInterService가 `Hr*Event`를 받아 `ShareHistory`로 영속화할 수 있어야, 대표 부서 변경/예약 무효화 등의 감사 추적이 완성된다.

## 요구사항 우선순위 및 릴리스 계획

### MVP 범위

- [ ] FR-001 `HrUser` CRUD/조회
- [ ] FR-002 HrUserValidator enum 검증 + `SYSTEM + INIT` 거절
- [ ] FR-003 `SYSTEM` 사용자 등록 시 시스템 부서 관계 자동 생성
- [ ] FR-004 `HrGroup` 트리 관리 + `groupType` lifecycle 정책
- [ ] FR-005 HrGroupService.changeParentOrder + `PATH_CHANGE`
- [ ] FR-006 HrGroupService.remove/`changeUseYn` DEPT 정책
- [ ] FR-007 HrGroupValidator VG 정책
- [ ] FR-008 `HrGroupUser` 관계 모델
- [ ] FR-009 사용자 1명당 대표 부서 1개 (대표 부서 lifecycle)
- [ ] FR-010 `orgYn=N` 일반 관계 `[startTime, endTime)` 기간 검증
- [ ] FR-011 HrGroupUserValidator 검증
- [ ] FR-012 HrGroupUserService.remove 무효화
- [ ] FR-013 `confirmAdmission` (`INIT → ACTIVE`) 전이
- [ ] FR-014 `resign` + `cleanupForOut`
- [ ] FR-015 `OUT` 재입사 정책(새 `HrUser` 강제)
- [ ] FR-016 HrUserStatusService `@Transactional`
- [ ] FR-017 `HrUserMeta` 활성 부서 참조 검증
- [ ] FR-019 HrUserInfoInterService 캐시 + 복호화
- [ ] FR-020 HrGroupInterService 부서/VG 목록 캐시
- [ ] FR-021 `Hr*InterService.listNames`
- [ ] FR-022 외부 도메인은 InterService만 사용
- [ ] FR-023 GraphQL 스키마 통합
- [ ] FR-028 표준 MSA 14모듈 셋 빌드 성공

### 릴리스별 기능

| Release | 주요 기능 | 목표 |
|---|---|---|
| MVP | FR-001/002/003/004/005/006/007/008/009/010/011/012/013/014/015/016/017/019/020/021/022/023/028 | 표준 MSA 셋 + 5종 핵심 엔티티 + 사용자/그룹/관계 lifecycle + 상태 전이 + 캐시/검증 1차 통합 |
| v1.0 | + FR-018 (메타 이력 정책 명문화) + FR-024 (페이징/검색 표준 강화) + FR-025/026/027 (이벤트 동봉화) | 운영 환경 배포, 감사 추적 강화 |
| v1.1 | + FR-029 (`CHANGE_PW` 정책 명문화) + NFR-006 (Caffeine 사이즈 조정) | 운영 캐시 사이즈 정책, 비밀번호 변경 플래그 도메인 표준화 |
| v2.0 | 다중 tenant 스키마 분리(`persistence-jpa-entity`/`-entity-schema`) + GraphQL Subscription/RSocket | 고도화 |

## 검증 및 인수 기준

### 요구사항 검증 방법

| 검증 유형 | 목적 |
|---|---|
| Unit Test | Service/Repository/Validator 단위 로직 검증(`DefaultHr*Service`, `*Validator`) |
| Integration Test | GraphQL/REST 엔드투엔드 검증 (`@SpringBootTest`) |
| API Test | GraphQL Schema 호환성, `SearchParam`/`Sort` 입력 검증 |
| Performance Test | NFR-001~004 측정 |
| Security Test | 사용자 연락처 평문 마스킹(`isOrigin=true` 외 비노출), SYSTEM 사용자 대표 부서 거절 |
| Acceptance Test | UC-001~012 시나리오 인수 |

### 요구사항 추적성 (Traceability)

| 요구사항 ID | 관련 Use Case | 인수 기준 | 테스트 ID |
|---|---|---|---|
| FR-001 | UC-001 | `HrUser` GraphQL CRUD/조회 동작 | TC-001 |
| FR-002 | UC-001 | `SYSTEM + INIT` 거절 + enum 검증 | TC-002 |
| FR-003 | UC-001 | `SYSTEM` 등록 시 시스템 부서 관계 자동 생성 | TC-003 |
| FR-004 | UC-004 | `HrGroup` 트리 관리 + `groupType` lifecycle | TC-004 |
| FR-005 | UC-005 | 부모 변경 시 자식 `fullPath`/`nodeDepth` 일관 + `PATH_CHANGE` | TC-005 |
| FR-006 | UC-004 | DEPT 삭제/비활성화 시 거절 정책 | TC-006 |
| FR-007 | UC-004 | VG 삭제 거절 / 비활성화 허용 | TC-007 |
| FR-008 | UC-006/UC-007 | `HrGroupUser` 관계 모델 | TC-008 |
| FR-009 | UC-006 | AC-001 ~ AC-006 (FR-009 상세) | TC-009 |
| FR-010 | UC-007 | `[startTime, endTime)` 기간 겹침 금지 | TC-010 |
| FR-011 | UC-006/UC-007 | HrGroupUserValidator 검증 | TC-011 |
| FR-012 | UC-006 | `remove` 시 무효화 | TC-012 |
| FR-013 | UC-002 | `INIT → ACTIVE` + `PLANNED_DEPT` 제거 + 대표 부서 관계 승격 | TC-013 |
| FR-014 | UC-003 | `resign` + `cleanupForOut` 시작/미래 케이스 + `FUTURE_RESERVED_RELATION_INVALIDATED` | TC-014 |
| FR-015 | UC-003 | `OUT` 재활성화 거절(`rehireCreatesNewHrUser`) | TC-015 |
| FR-016 | UC-002/UC-003 | `@Transactional` 일관성 | TC-016 |
| FR-017 | UC-009 | `PLANNED_DEPT`/`MANAGEMENT_DEPT` 활성 부서 검증 | TC-017 |
| FR-018 | UC-009 | 메타는 현재 확장 속성만, 이력은 이벤트 | TC-018 |
| FR-019 | UC-010 | `hrUserCache` + `idToOidCache` + `isOrigin=true` 복호화 | TC-019 |
| FR-020 | UC-011 | `HR_DEPT_LIST`/`HR_VUGROUP_LIST` 캐시 적재 + 메타 결합 | TC-020 |
| FR-021 | UC-012 | `listNames` oid → name 매핑 | TC-021 |
| FR-022 | UC-001~012 | 외부 도메인이 InterService만 호출 | TC-022 |
| FR-023 | UC-001~012 | `graphqlall/` 통합으로 모든 도메인 스키마 노출 | TC-023 |
| FR-024 | UC-001~012 | `SearchParam`/`Sort` 표준 입력 | TC-024 |
| FR-025 | UC-001~012 | `targetType` 매핑 일관 | TC-025 |
| FR-026 | UC-006 | `REPRESENTATIVE_DEPT_CHANGE` `data` 동봉 | TC-026 |
| FR-027 | UC-003 | `FUTURE_RESERVED_RELATION_INVALIDATED` `data` 동봉 | TC-027 |
| FR-028 | UC-001~012 | 표준 MSA 14모듈 빌드 성공 | TC-028 |
| NFR-001 | - | p95 ≤ 100ms (단일 JVM, H2, 캐시 적중) | PT-001 |
| NFR-002 | - | p95 ≤ 300ms (페이지 크기 20, H2) | PT-002 |
| NFR-003 | - | 사용자 캐시 적중 p95 ≤ 10ms | PT-003 |
| NFR-012 | - | 사용자 연락처 평문 `isOrigin=true` 외 비노출 | ST-001 |
| NFR-013 | - | `SYSTEM` 사용자 대표 부서 거절 | ST-002 |
| NFR-014 | - | 변경 이력에 actor 정보 포함 | ST-003 |

### 완료 기준 (Definition of Done)

- [ ] 모든 Must 요구사항(FR-001 ~ FR-003, FR-004 ~ FR-018 Must/Should, FR-019 ~ FR-023, FR-025, FR-028) 구현 완료
- [ ] MVP 범위(§12.1) 모든 항목 체크
- [ ] 모든 인수 기준(§13.2) 충족
- [ ] 단위/통합/API 테스트 통과
- [ ] 성능/보안 기준 충족(NFR-001~004, NFR-012~014)
- [ ] now-mvc-server 통합 서버 조립 시 정상 기동 + 핵심 GraphQL Query/Mutation 응답 확인
- [ ] 문서 최신화(`업무 지도`, `업무 지도`, 본 PRD)
- [ ] 릴리스 승인 완료

## 미결 사항 및 주요 결정

### 미결 사항 (Open Questions)

| ID | 내용 | 담당자 | 상태 |
|---|---|---|---|
| Q-001 | FR-005 부서 트리 `fullPath`/`nodeDepth` 일괄 갱신의 동기/비동기 정책(트랜잭션 내부 vs 커밋 후 후속 처리) | Platform Architect | Open |
| Q-002 | NFR-006 Caffeine 사이즈 기본값(10,000) 운영 시 최적값 | Platform Ops | Open |
| Q-003 | HrUserInfoInterService.get L1 캐시(`hrUserCache`) 만료 정책(TTL vs 명시 evict) | Platform Architect | Open |
| Q-004 | `FR-029` `CHANGE_PW` 정책(`now-login`/`now-am` 책임 경계 명문화) | Platform Security | Open |
| Q-005 | `REPRESENTATIVE_DEPT_CHANGE`/`FUTURE_RESERVED_RELATION_INVALIDATED` 이벤트의 외부(WebHook/메시지 큐) 발행 범위 | Platform Architect | Open |
| Q-006 | `OUT` 후 `delUserId` 보존 기간(즉시 anonymize vs N일 보존) | Platform Security | Open |
| Q-007 | `vgPurpose` 등 VG 표준 메타 키의 canonical 값/표시명 | Platform PM | Open |

### 주요 결정 사항 (Decisions)

| ID | 결정 내용 | 결정일 | 관련 문서 |
|---|---|---|---|
| D-001 | `now-hr`는 표준 MSA 14모듈 셋(`구조 가이드`)을 따른다. | 2025-09-01 | `module-structure` |
| D-002 | 사용자 1명당 활성 `orgYn=Y` 대표 부서 관계는 정확히 1개로 강제한다. | 2025-12-12 | `now-hr/GLOSSARY` |
| D-003 | `orgYn=N` 일반 관계는 `[startTime, endTime)` 반열림 구간으로 겹침을 금지한다. | 2025-12-12 | `now-hr/GLOSSARY` |
| D-004 | `OUT` 사용자의 재활성화는 거절하고 재입사는 새 `HrUser` 생성을 통해서만 허용한다. | 2025-12-12 | `now-hr/GLOSSARY` |
| D-005 | `SYSTEM` 사용자는 대표 부서(`orgYn=Y`) 관계를 가질 수 없으며, 시스템 부서에 `orgYn=N` 일반 관계로만 가입한다. | 2025-12-12 | `now-hr/GLOSSARY` |
| D-006 | DEPT 삭제/비활성화는 하위 부서 존재 + 대표 부서(자기/하위 트리) 사용 중일 때 거절하고, VG 비활성화는 사용자 존재와 무관하게 허용한다. | 2025-12-12 | `now-hr/GLOSSARY` |
| D-007 | 사용자 연락처는 평문 + Enc + Hash 컬럼을 함께 보관하고, 평문은 `isOrigin=true` 호출에서만 노출한다. | 2025-12-12 | `now-hr/GLOSSARY` |
| D-008 | GraphQL 스키마 통합은 `now-hr-webmvc-server/src/main/resources/graphqlall/`로 한다. | 2026-06-30 | `architecture` |
| D-009 | `HrGroupUser` 관계 row의 삭제는 `remove`에서 `itemStatus=DISABLED`로 무효화한다(hard delete 아님). | 2025-12-12 | `now-hr/GLOSSARY` |
| D-010 | `HrUserMeta`/`HrGroupMeta`는 "현재 확장 속성"만 보관하며, 과거 이력은 도메인 이벤트로 추적한다. | 2025-12-12 | `now-hr/GLOSSARY` |
