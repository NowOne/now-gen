---
type: Design
title: "CMS와 HR의 공통 전자결재"
description: "업무별 변경안과 공통 승인 절차의 경계, 저장 구조, 처리 순서 및 검증 기준을 정의한다."
tags: [승인, 전자결재, CMS, HR]
---
# CMS와 HR의 공통 전자결재

**2027-01-01 · 공통 모듈과 CMS·HR 연동**

[승인 요구 REQ-141~154](../requirements/product-07.md) · [#32 수락 조건](https://github.com/NowOne/now-gen/issues/32) · [기존 업무 규칙](business.md) · [모듈 구성](architecture.md)

한 회사의 결재자는 같은 승인함에서 HR 변경과 CMS 발행 요청을 보고 결정할 수 있다. 공통 모듈은 **누가 어떤 버전에 대해 어떤 결정을 내렸는지** 기록한다. 변경안의 내용과 실제 반영은 해당 업무가 관리한다. 따라서 CMS의 예약 발행은 승인된 뒤에도 공개 전일 수 있다.

공통 Java API에서 결재선, 결정, 실행, 기한, 증빙과 통합 승인함을 제공한다. HR 프로필 별칭 변경과 CMS 공식 콘텐츠 발행을 회사별로 선택할 수 있다. 범용 워크플로는 별도 선택 모듈로, 기안 양식 편집·문서번호·직인 등 전문 전자결재는 별도 솔루션으로 둔다.

## 공통 모듈 단독 사용

실행 앱에 `now-approval-application`과 `now-approval-persistence-jpa`를 조립한다. Spring이 `DefaultApprovalService`와 `JpaApprovalRepository`를 찾고 JPA가 `com.nowone.approval.persistence.jpa`의 엔티티 일곱 개를 관리하도록 한다. 같은 트랜잭션 관리자, `IdGenerator`, `securityLoggedInfoService`, `CmAccessChecker`와 회사별 스키마 연결이 필요하다. 시각은 기본 UTC이며 시험에서는 `Clock`을 주입한다. [DBML](../../database/dbml/approval.dbml)은 회사별로 적용한다. 기존 설치는 신규 필수 컬럼과 유일 제약을 이관한 뒤 사용한다.

1. 업무마다 고유 이름을 가진 [ApprovalService.Action](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalService.java) 빈을 하나 등록한다. `checkScope`에서 허용한 회사와 스키마를 대조한다. `prepare`는 같은 트랜잭션에서 대상 원본을 잠그고 신청 권한을 확인한 뒤 변경안을 요청 OID로 저장한다. 원본 편집 경로도 같은 잠금을 획득하고 `checkEditable`을 호출한다. 전체 변경과 필드 변경 간의 경합은 이 원본 잠금으로 직렬화한다.
2. [ApprovalPlan](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalPlan.java)에 규칙 버전, 상위 요구와 회사에 허용한 선택지, 결재선, 반영 방식, 증빙, 변경 단위와 편집 잠금을 지정한다. `MANDATORY`는 낮출 수 없다. 조건·후보·실행 조건이 달라지면 규칙 버전도 변경한다. `independentField`의 빈 문자열은 대상 전체다. 서로 독립적인 변경에만 다른 필드명을 쓴다.
3. `resolve`는 현재 소속을 기준으로 후보를 해석하고 `canReview`는 개인의 결재 권한을 확인한다. 신청자와 중복 후보는 제외한다. `mayRequest`, `current`에서 당사자 권한과 원본 버전을 다시 확인하고 실제 쓰기에서도 동일 버전을 조건으로 사용한다. `readable`, `preview`, `evidence`로 열람 범위와 보존할 내용을 제한한다.
4. 실행 앱의 작업자가 신뢰하는 회사 문맥을 설정한 뒤 [ApprovalJobs](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalJobs.java)의 `run(limit)`을 주기적으로 호출한다. 한 번에 1~500건을 처리한다. 외부 결과 대기는 `execute`에서 null을 반환하고, 신뢰한 업무 연동부가 시도 OID로 `recordResult`를 호출한다. 5분 이상 실행 중이면 다음 점검에서 실패로 전환한다. 재시도 시 시도 OID만 바뀐다. 외부 시스템은 고정된 실행 키로 중복 반영을 방지해야 한다.
5. 단계별 기한 경과 시 만료·통지·관리자 보고·재배정 중 지정한 동작을 수행한다. 통지 실패 후에도 해당 단계가 진행 중이면 다음 작업에서 동일 이벤트 ID로 다시 전송하므로 수신부에서도 중복을 제거한다. 이미 끝난 단계는 재전송 없이 `NOTICE_SKIPPED` 이력을 한 번 기록한다. 수동 실행은 신청자의 호출을 기다리고 예약 실행은 지정 시각까지 대기한다. 재배정 후보는 신청자와 기존 배정을 제외하고도 정족수와 거부권 조건을 충족할 수 있어야 한다. 실패는 작업 호출자에게 전달한다.

[독립 시험](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java)은 설치와 호출 예시다. `./gradlew :now-approval-application:test --rerun`으로 실행한다. 실제 업무 모듈과 관리자 서버 없이 두 회사 스키마와 두 시험용 업무를 조립한다.

## 관리자 전자결재 메뉴

관리자 서버를 `./gradlew -Papproval=true :now-admin-mvc-server:bootJar`로 조립하면 공통 결재와 CMS·HR 연동 모듈을 함께 설치한다. 기존 `-PprofileApproval=true`는 HR 연동과 공통 모듈만 설치한다. 회사별 업무 설정이 없으면 기존 심사와 프로필 동작을 유지한다. 모듈이 없는 설치에서는 설치 안내를 표시한다.

- 메뉴 **전자결재 → 결재함**의 주소는 `/adm/approval-inbox`, 뷰는 `admin/adminApprovalInbox`다. [화면 선언](../../ui/runtime/src/data/screens.json)의 `Grid_ApprovalInbox`를 [결재함](../../ui/runtime/src/domain/ApprovalInbox.tsx)에서 렌더링한다.
- 기존 DB에서는 관리자 메뉴에 전자결재 그룹과 결재함을 등록하고 대상 관리자에게 해당 메뉴 접근권을 지정한다. 신규 설치는 H2와 PostgreSQL 초기 자료에 두 항목이 포함된다. 회사별 결재 테이블과 결재자 지정은 별도로 준비한다.
- 결재 대기·내 신청·처리 이력에서 행을 선택하면 미리보기, 결재선, 기한, 증빙, 결정 및 반영 이력을 조회한다. 신청은 업무에서 시작한다. 반려·회수·철회·취소·역처리는 사유가 필요하다. 수동 반영과 실패 재시도도 현재 허용된 경우에만 표시한다. 역처리는 업무가 `canCompensate`로 허용한 경우에만 제공한다.
- [관리자 API](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/ApprovalInboxController.java)는 `/adm/api/approval` 아래의 `list`, `detail`, `command`로 POST 요청을 받는다. 관리자 역할과 메뉴 권한, 등록 업무, 결재 당사자와 요청 버전을 검사한다. 업무 처리 결과는 캐시하지 않는다. 목록에서 권한이 없는 요청은 제외한다.

## 공통 운영 설정

**전자결재 → 결재 설정**(`/adm/approval-settings`)은 ADMIN 역할과 해당 메뉴 권한이 필요하다. 결재함과 별도로 권한을 부여한다. 기존 설치에는 메뉴와 회사별 `now_approval_rule` 테이블을 추가한다. 회사 식별 컬럼은 사용하지 않는다.

업무의 `Action.defaults(company)`가 반환한 기준만 관리 대상이다. 예를 들어 `return ApprovalPlan.single("reviewerOid");`는 한 명의 승인을 기본값으로 지정한다. 관리 대상을 등록하지 않으면 설정 목록이 비어 있다. 기존 `plan`을 재정의했다면 요청별 기준과 설정용 기준의 버전을 일치시킨다. 상위 기준과 허용 목록 안에서 승인 적용 여부를 선택한다. 강제 승인은 해제할 수 없다. 조건부 판정 및 사용자 정의 집계는 업무 구현을 사용한다.

- 순차 단계, 단계 내 병렬 후보, 정족수·반려 기준과 기한을 편집한다. 후보는 사용자·역할·그룹·관리자 식별자로 지정한다. 신청 시 업무가 후보를 사용자로 해석하고 실제 권한을 검사한다.
- 저장·복원 시 변경 차수가 증가한다. 최근 20건에서 이전 결재선을 불러와 새 변경으로 저장할 수 있다. 동시 변경은 HTTP 409로 거부한다. 기존 요청의 결재선은 유지하며 반영 전에 현재 기준을 다시 검사한다. 기준 불일치로 반영이 차단되면 설정을 확인한 뒤 재신청한다.
- `/adm/api/approval/settings/list`와 `/adm/api/approval/settings/save`는 POST 전용이다. 응답을 캐시하지 않는다.

### 기한 및 예약 처리

기본값은 비활성이다. 관리자 서버의 공통 결재 조립 시 아래 예시에서 회사 OID와 스키마를 실제 값으로 바꾼다. 별도 실행 앱에서는 Spring 예약 처리도 활성화한다.

```properties
now.approval.worker.enabled=true
now.approval.worker.tenants=companyA=PUBLIC,companyB=TENANT_B
now.approval.worker.limit=100
now.approval.worker.delay-ms=60000
```

회사와 스키마를 중복 없이 지정한다. 한 회사의 오류는 다음 회사의 처리를 막지 않는다. 실행을 마친 후 1초~24시간 간격으로 기한과 반영 대기를 점검한다. 회사별 처리량은 1~500건이다. 단일 회사에서 `JobScheduler.Managed`를 제공하면 `now.approval.worker.managed=true`로 `approval.process`를 등록하고 관리자 예약에서 주기를 정할 수 있다. 이때 자체 반복 호출은 중지된다. 외부에서 직접 `ApprovalJobs.run`을 호출할 때도 내장 작업과 중복 예약하지 않는다.

재배정 등 개별 처리가 실패하면 해당 트랜잭션을 취소하고, 별도 트랜잭션에서 실패 건의 다음 조회 시각만 현재 시각으로 옮긴다. 먼저 기한이 지난 다른 요청이 다음 점검에서 앞선다. 결재 기한은 바꾸지 않는다. 조회 이후 버전이나 처리 시각이 바뀐 건은 덮어쓰지 않는다. 실패한 건은 다음 점검에서 다시 시도하므로 대체 결재자 권한 등 실패 원인을 해소해야 한다.

결재 처리 중 예외가 발생해도 회사 문맥과 실제 연결 스키마를 다시 확인한 후 알림 재전송을 시도한다. 검증할 수 없으면 해당 회사의 전송을 건너뛴다. 결재와 전송이 함께 실패하면 결재 오류를 유지하고 전송 오류를 함께 기록한다. 별도 구현에서 `ApprovalJobs.verifyScope()`는 회사 문맥과 연결 스키마를 검증하고, `ApprovalRepository.defer`는 조회 당시 요청 버전과 처리 예정 시각이 같은 건만 갱신해야 한다.

### 공통 알림함

관리자 앱의 `notice-jpa` 프로필에는 [알림 DB와 잠금 초기 행](../requirements/product-04.md#선택한-솔루션에-알림함을-연결하는-방법)와 수신자 조회가 필요하다. 독립 앱은 `NoticeCenter`를 주입한다. 배정 알림은 수신 확인을 요청한다. `Action.noticeAckDueAt`의 기본값은 기한 없음이다. 업무가 확인 기한을 지정하면 [Notice 작업자](../requirements/product-04.md#req-068--확인)가 미확인 보고를 처리한다. 결재 기한과 승인·반영 결과는 알림 확인으로 바뀌지 않는다. 결재 배정, 기한 통지·보고·재배정, 최종 결정 및 반영 결과를 알림함에 전달한다. 승인과 동시에 반영하면 요청자에게 반영 결과만 전달한다. 업무 원문·자유 입력 사유는 제외한다. 알림 등록은 업무 트랜잭션에 참여하며 작업자는 전송 대기도 처리한다. 알림함을 설치하지 않으면 기한 통지는 기존 `Action.notify` 구현이 담당한다. 해당 구현도 없으면 기한 통지가 실패하므로 통지를 사용하는 업무에는 수신부를 준비한다.

## #32 설치와 사용

관리자 서버를 `./gradlew -PprofileApproval=true :now-admin-mvc-server:bootJar`로 조립한다. 기본 배포는 그대로다. 대상 회사의 스키마에 [공통 결재 DBML](../../database/dbml/approval.dbml)의 테이블 7개와 [HR 변경안](../../database/dbml/hr.dbml)의 `now_hr_profile_change`를 준비한다. DBML은 모델 설명이며 서버에서 운영 테이블을 자동 생성하지 않는다.

회사 OID가 A인 예다. `tenant_a`는 로그인 세션에 연결된 실제 스키마 ID, `u2`는 같은 회사의 활성 결재자 OID로 바꾼다. 회사마다 고유한 스키마를 지정한다. 설정값은 JDBC 연결의 실제 스키마 이름과 대소문자까지 같아야 한다. 스키마를 확인할 수 없거나 로그인 회사·설정·접속 스키마가 일치하지 않으면 거절한다. 결재자는 `/adm/hr-dept-user` 접근 권한이 필요하다. 신청자는 활성 사용자 본인이며 별칭 수정 권한이 SELF 또는 BOTH여야 한다.

```properties
ssx.profile.A.userAlias.approval=true
ssx.profile.A.userAlias.access=BOTH
ssx.profile.A.userAlias.schema=tenant_a
ssx.profile.A.userAlias.reviewer=u2
```

로그인 세션과 기존 서버의 요청 위조 방지 설정을 그대로 사용한다. 기본 경로는 `/adm/api/hr/profile/alias-approvals`다. 요청자는 응답의 `oid`를 결재자에게 전달한다. 별칭 신청은 기존 API를 사용한다. 공통 알림함 사용 조건은 위 운영 설정을 따른다.

| 호출 | JSON 예시와 결과 |
|---|---|
| 기본 경로에 POST | `{"alias":"새별칭","key":"req-1"}` → 요청 OID와 `PENDING`, 버전 0. 기존 별칭 유지 |
| `/{oid}`에 GET | 신청자와 권한이 유효한 지정 결재자에게만 상태·버전·신청자 OID·제안 별칭을 반환. 캐시 금지 |
| `/{oid}/decision`에 POST | `{"version":0,"status":"APPROVED","key":"vote-1"}` → `APPROVED`, 버전 1. HR에서 같은 트랜잭션으로 반영 |
| 같은 결정 경로에 POST | 승인 대신 `{"version":0,"status":"REJECTED","reason":"표기 확인 필요","key":"vote-2"}` → `REJECTED`, 버전 1. 기존 별칭 유지 |

별칭은 공백뿐인 문자열을 제외한 최대 200자다. 재전송 키는 영문·숫자·밑줄·붙임표로 1~64자다. 신청은 회사·동작·신청자, 결정은 해당 요청 안에서 같은 키와 내용으로 재전송하면 현재 상태를 돌려준다. 같은 키로 내용을 바꾸거나 확정 결과를 뒤집을 수 없다. 요청 형식 오류는 400, 접근 거절·만료된 원본·결정 충돌은 상세 정보 없이 403을 반환한다. 별칭과 반려 사유가 민감할 수 있으므로 원문을 로그에 남기지 않는다.

#32는 아래 공통 구조에 한 단계와 지정 결재자 한 명을 등록한다. 신청·결정 이력과 반영 결과를 각각 저장한다. 별칭 변경안은 요청과 같은 OID를 쓰며 기준 버전은 HR 수정 시각이다. 별칭은 기본 한 단계이며 관리자가 허용된 후보로 결재선을 변경해도 최종 승인과 함께 즉시 반영한다. 현재는 별칭 전용 승인 제공자 한 개를 조립하므로 별도 `HrProfileApproval` 구현이 있는 앱에서는 제공자를 한 개로 통합한 뒤 설치한다.

## 모듈 경계와 설치

```mermaid
flowchart TD
    APP[실행 앱] --> H[HR 결재 연동]
    APP --> C[CMS 결재 연동]
    H --> HR[HR 프로필 서비스]
    C --> CMS[CMS 심사 서비스]
    H --> API[공통 승인 계약]
    C --> API
    APP --> S[공통 승인 서비스]
    S --> API
    S --> R[승인 저장소 계약]
    J[JPA 저장소 구현] --> R
```

화살표는 소스 의존 방향이다. 실행 앱이 필요한 구현을 선택해 Spring DI로 조립한다. 공통 서비스는 HR·CMS 클래스나 테이블을 참조하지 않는다.

| 위치 | 책임 |
|---|---|
| `components/approval/api` | 요청·결정·조회 인터페이스, 요청 참조와 상태. 상호 연동에 필요한 공개 타입만 노출 |
| `components/approval/application` | 회사·권한 확인, 결정 가능 여부, 상태 전이와 이력 기록 |
| `components/approval/persistence`, `persistence-jpa` | 회사 문맥 안에서 원장 조회·잠금·저장. 구현체는 실행 앱이 선택 |
| [HR 연동](../../components/organization/approval/build.gradle) · [CMS 연동](../../components/content/approval/build.gradle) | 해당 업무의 공개 계약과 승인 API에만 의존. 업무별 신청, 결정 후 처리, 상세 조회를 연결 |
| 승인함 | 공통 서비스가 목록과 상세 조회를 제공한다. 관리자 화면은 공통 결재 전용 HTTP API로 연결한다. 업무별 상세 권한을 확인하고 허용된 요약과 이동 경로만 반환 |

HR 단독 설치에서는 기존 필드 설정을 유지한다. 승인이 필수인데 제공자가 없으면 저장을 거부한다. CMS 단독은 기존 심사를 유지한다. 공통 모듈 설치만으로 기존 업무를 일괄 전환하지 않는다. 회사와 업무 동작별로 경로를 선택하고 한 요청에는 최초 경로 하나만 사용한다. 공통 경로 장애 시 기존 경로로 우회하지 않는다. 전환 시 진행 중인 요청은 기존 경로로 끝내고, 제거 전에는 진행 중인 공통 요청을 처리하거나 회수한다.

## 공통 계약

아래 호출은 서버 내부 서비스 계약이다. 회사·스키마·실제 행위자는 인증된 서버 문맥에서 구한다. 사용자 입력으로 실행 함수, 승인자 권한, 회사 또는 임의 업무명을 받지 않는다. 업무 연동부가 등록된 동작을 선택하고 원본을 읽어 참조를 만든다.

| 호출 | 입력 | 결과와 검사 |
|---|---|---|
| `request` | 동작, 대상 OID, 변경안 참조, 기준 버전, 재전송 키 | 업무 수정·신청 권한과 승인자 후보를 확인하고 요청 OID와 상태 반환 |
| `decide` | 요청 OID, 확인한 요청 버전, 승인 또는 반려, 사유, 재전송 키 | 현재 단계의 후보 및 현행 권한 확인. 자기 승인 금지. 반려 사유 필수. 결정과 다음 상태 반환 |
| `get` | 요청 OID | 해당 회사에서 열람이 허용된 요청의 절차와 반영 상태만 반환. 업무 내용은 별도 조회 |
| `withdraw` | 요청 OID, 요청 버전, 사유 | 요청자가 결정 전 대기 건만 회수 |
| `inbox`, `detail` | 대기·신청·처리 구분 및 페이지 또는 요청 OID | 현행 권한으로 필터링한 목록과 단계별 결정·증빙·실행 이력 |
| `revoke`, `cancel`, `compensate` | 요청 OID, 요청 버전, 사유 | 승인자의 철회, 신청자의 반영 취소, 성공 후 역처리를 구분 |
| `execute` | 요청 OID, 요청 버전 | 신청자의 수동 실행 또는 실패한 시도의 재시도 |
| `external` | 요청 OID, 실행 상태, 업무 예약 참조 | 업무가 소유하는 예약의 성공·실패·재시도를 업무 트랜잭션에 함께 기록 |
| `recordResult` | 요청 OID, 반영 시도 식별자, 결과, 업무 결과 참조 | 비동기 처리용 내부 호출. 해당 업무만 기록하며 일반 사용자에게 노출하지 않음 |

요청 권한과 결정 권한은 별도로 확인한다. 첫 구성은 업무가 지정한 다른 사용자 한 명에게만 결정을 허용한다. 후보가 없으면 신청을 거절한다. 다단계 결재선에서는 역할·그룹·관리자를 사용자로 해석하고 중복 사용자를 한 번만 센다. 순차 단계는 앞 단계 충족 후 열고 병렬 단계는 서로 다른 후보의 유효 결정을 집계한다. 한 명·전원·지정 인원·그룹별·비율·사용자 정의 조건을 지원한다. 반려는 한 명·승인 불가·지정 수·거부권·사용자 정의로 구분한다. 반려 조건이 충족되면 남은 단계는 닫는다. 기한 경과로 자동 승인하지 않는다.

## 저장 구조

[회사별 스키마](persistence.md) 안에서 키의 유일성을 보장한다. 회사 식별 컬럼을 두지 않는다. 공통 테이블 사이의 다섯 관계는 외래 키로 검사한다. 업무 테이블은 요청 OID로 연결하고 공통 원장에서 업무로 물리 외래 키를 걸지 않는다.

```mermaid
erDiagram
    now_approval_request ||--o{ now_approval_step : "결재 순서"
    now_approval_step ||--|{ now_approval_reviewer : "담당자 배정"
    now_approval_reviewer ||--o{ now_approval_decision : "결정"
    now_approval_request ||--|{ now_approval_history : "절차 기록"
    now_approval_request ||--o{ now_approval_execution : "반영 시도"
    now_approval_request ||..o| now_hr_profile_change : "HR 변경안 참조"
```

| 테이블 | 저장 내용 | 제약과 처리 |
|---|---|---|
| `now_approval_request` | 동작, 대상, 기준 버전, 규칙 버전, 신청자, 신청 키, 상태, 요청 버전 | 동작·신청자·신청 키 유일. 결정 전 요청을 잠그고 요청 버전으로 동시 변경 검사 |
| `now_approval_step` | 순번, 승인 조건과 인원, 반려 조건, 단계 상태, 기한 | 요청·순번 유일. #32는 1단계, 승인 한 명 또는 반려 한 명 |
| `now_approval_reviewer` | 결재자, 배정 상태와 시각 | 단계·사용자 유일. 지정 결재자와 현행 권한 확인 |
| `now_approval_decision` | 배정 OID, 실제 행위자, 결정, 사유, 결정 키, 확인한 버전, 시각 | 배정·결정 키 유일. 같은 배정·행위자·요청 버전의 중복 결정 방지 |
| `now_approval_history` | 사건 순서, 종류, 행위자, 관련 행 OID와 시각 | 요청·순번 유일. 승인 시 REQUESTED → APPROVED → APPLIED, 반려 시 REQUESTED → REJECTED |
| `now_approval_rule` | 업무별 결재 설정, 기준 버전, 변경 차수, 변경자와 시각 | 업무명과 변경 차수 유일. 기본값 복원도 새 행에 기록 |
| `now_approval_execution` | 처리 키, 시도 번호, 방식, 상태, 예약·시작·종료 시각, 결과 참조와 오류 코드 | 요청·시도 번호 유일. 반려 건에는 실행 행이 없다. #32는 즉시 반영 한 번만 지원 |
| `now_hr_profile_change` | 사용자 OID와 로그인 ID, 필드명, 기준 수정 시각, 제안 값, 반영 시각 | 신청당 한 필드. #32는 userAlias만 허용한다. 다른 필드는 별도 검증과 보관 기준을 정한 뒤 추가한다. |

요청·단계·배정의 상태 전이, 결정·이력 추가, HR 원본 수정과 실행 성공 기록은 한 트랜잭션이다. 실패 시 처리 중이던 결정과 실행 이력까지 롤백한다. 반려는 사유를 결정에 기록하고 원본과 변경안의 반영 시각은 유지한다. CMS가 연동될 때는 콘텐츠 OID, 작업 리비전, 예약과 심사 이력을 기존 CMS에서 참조한다.

기준 버전은 원본 변경을 감지하고 요청 버전은 동시 결정을 감지한다. 재전송 키는 행위자·명령별로 유일하게 저장한다. 동일 키와 동일 입력은 권한을 다시 확인한 뒤 기존 결과를 반환한다. 입력이 다르면 충돌로 처리한다. 별개로 동작·대상·독립 필드별 진행 중 요청을 유일하게 제한한다. 원본 버전이 바뀌어도 실행 대기 중인 같은 대상의 요청을 추가로 열 수 없다.

## 결정과 반영

| 사건 | 결정 상태 | 반영 결과 |
|---|---|---|
| 신청 | 대기 | 원본 유지 |
| 일부 승인 | 대기 | 다음 후보 또는 단계 대기 |
| 최종 승인 | 승인 | 즉시 처리하거나 실행 대기 |
| 반려·회수·만료 | 각각 반려·회수·만료 | 미실행. 재신청은 새 요청으로 시작 |
| 예약 시각 도래 또는 재시도 | 승인 유지 | 실행 중 → 성공 또는 실패 |

같은 DB에서 즉시 반영할 때는 연동 서비스가 트랜잭션을 시작한다. 요청을 잠그고 요청 버전과 상태를 검사한 뒤 업무 원본을 잠가 현재 권한·기준 버전·변경안을 다시 확인한다. 결정 기록, 원본 변경, 반영 표시를 함께 커밋한다. 실패하면 모두 롤백하고 대기를 유지한다. 동시 승인과 반려 중 먼저 커밋한 결정만 유효하다.

예약·비동기 반영에서는 최종 결정과 실행 의뢰를 함께 저장한다. 실행자는 요청 참조로 원래 회사 문맥을 복원하고 실행 직전 현행 강제 조건과 권한을 확인한다. 실패한 실행은 원인과 재시도 가능 여부를 남긴다. 이미 성공한 업무 처리 키는 재실행하지 않는다. 대상 버전 불일치나 권한 상실은 자동 재시도하지 않는다. 대기 요청의 회수, 승인 철회, 예약 취소, 완료 후 보상은 각각 별도 이력으로 남긴다.

## 회사별 업무 연동

관리자 앱에 `-Papproval=true`를 사용한 뒤 업무를 선택할 회사의 스키마에 [공통 원장](../../database/dbml/approval.dbml), HR용 [now_hr_profile_change](../../database/dbml/hr.dbml), CMS용 [now_cms_approval](../../database/dbml/cms.dbml)을 준비한다. 서비스가 운영 DB를 변경하지 않는다. CMS의 진행 중인 기존 심사와 승인 예약을 먼저 처리하고 설정을 켠다. 전환 이후에는 진행 중인 공통 요청을 종료하기 전에 설정을 제거하지 않는다.

```properties
now.cms.approval.A.schema=tenant_a
now.cms.approval.A.reviewer=u2
now.cms.approval.A.reviewers=u3,u4
ssx.profile.A.userAlias.approval=true
ssx.profile.A.userAlias.schema=tenant_a
ssx.profile.A.userAlias.reviewer=u2
ssx.profile.A.userAlias.reviewers=u3,u4
```

`A`는 회사 OID이며 스키마 이름과 사용자 OID도 설치 환경에 맞춘다. 각 업무의 `reviewer`는 기본 결재자, 선택 항목 `reviewers`는 결재 설정에서 지정할 수 있는 추가 사용자 OID 목록이다. 두 연동은 사용자 후보를 지원하며 메뉴 권한도 별도로 검사한다. 업무 담당자는 전자결재 → 결재 설정에서 결재선을 정하고 결재자는 전자결재 → 결재함에서 처리한다. 신청자가 스스로 승인할 수 없다.

### HR 별칭 변경

[내 프로필](../../ui/runtime/src/domain/ProfileForm.tsx)에서 별칭을 입력하고 **결재 신청**을 선택한다. 별칭 승인 설정이 없는 회사는 기존 저장 버튼을 사용한다. 제안한 값은 공통 목록과 알림에 포함하지 않고 본인과 권한이 있는 결재자에게 상세 화면에서만 보여 준다. [HR 연동](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrAliasAction.java)은 최종 반영 시 원본 수정 시각과 본인 수정 권한을 재검사한다.


연동 필드는 [HR 사용자](../../database/dbml/hr.dbml)의 별칭 `userAlias`다. [프로필 서비스](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrProfileService.java)에서 기본적으로 본인 수정이 가능하며 이메일·휴대전화의 추가 인증 흐름과 분리해 검증할 수 있다.

1. 시험 회사 A에서 `ssx.profile.A.userAlias.approval=true`를 적용한다. 직원이 본인 별칭 변경을 신청하면 HR이 수정 권한을 확인하고 현재 `updateTime`과 제안 값을 변경안에 보관한다. 공통 요청에는 `HR.PROFILE.CHANGE`와 변경안 참조를 보낸다. 기존 별칭은 유지한다.
2. 다른 결재자가 승인하면 HR 연동부가 저장된 변경안만 사용해 프로필 변경을 호출한다. 실제 결재자는 결정 이력에 남기고 원요청자의 수정 권한도 재검사한다. 결재자에게 직원의 수정 권한을 부여하지 않는다.
3. [HrProfileApproval](../../components/organization/api/src/main/java/com/nowone/hr/service/HrProfileApproval.java)의 다섯 인수만으로 과거 승인 건을 검색하면 같은 값을 다시 적용할 위험이 있다. 연동부는 해당 반영 호출에만 요청 OID를 바인딩하고, 회사·요청자·대상·필드·신규 값과 미반영 여부를 모두 대조한다. 직접 수정이나 다른 필드가 섞인 요청은 이 승인을 사용할 수 없다.
4. 원본 수정 시각이 바뀌었거나 값이 다르면 저장하지 않는다. 반려 시에는 결정 사유만 기록하고 기존 별칭을 유지한다. 새 제안에는 새 요청이 필요하다.

### CMS 공식 콘텐츠 발행

[CMS 연동](../../components/content/approval/src/main/java/com/nowone/cms/approval/CmsPublicationAction.java)은 작성자가 발행 관리에서 검토를 요청할 때 시작한다. 신청자와 심사자는 `/adm/cms-content` 접근 권한이 필요하다. CMS 심사와 공통 결재함 양쪽에서 같은 결재선을 사용한다. CMS 심사 이력은 제출과 최종 결정만 기록하며 각 단계의 결정은 공통 원장에서 확인한다.

공통 결재를 쓰는 회사에서 [발행 관리](../../ui/runtime/src/domain/Publication.tsx)는 현재 결재자에게 반환된 `publication.reviewTarget`을 승인·반려 입력에 그대로 보낸다. [GraphQL 계약](../../components/content/graphql/src/main/resources/graphqlall/cms/cms.content.graphqls)의 `approvalOid`는 결재 요청, `draftRevOid`는 심사 작업본, `version`은 결재 원장 버전이다. 회수 후 같은 작업본을 다시 상신해도 요청이 달라진다. 서버는 대상이 없거나 일치하지 않으면 결정을 적용하지 않는다. 같은 결재자가 연속 단계에 있을 때 이전 결정을 다시 보내도 다음 단계에 표가 추가되지 않는다. 다음 단계는 새로 조회한 버전으로 결정한다. 공통 결재를 사용하지 않는 회사의 기존 심사에는 이 입력을 생략한다.

예약 건은 `EXTERNAL` 방식이다. CMS의 기존 발행 작업자가 예약을 실행한다. 승인 시각에 별도 발행 일정을 만들지 않는다. 공개본 변경과 공통 반영 완료를 한 트랜잭션으로 처리한다. 실패하면 기존 CMS 예약에서 재시도한다. 승인된 예약을 취소할 때는 공통 결재함을 사용한다. 결재가 진행 중인 콘텐츠의 삭제나 이전 버전 복원은 먼저 회수·철회·취소한 뒤 진행한다. `now.cms.pub-event.worker.enabled` 및 `now.cms.pub-event.worker.comp-oids` 설정은 CMS 예약에 그대로 적용된다.


공식 콘텐츠의 심사 제출부터 연결한다. 게시판 즉시 게시와 예약 작업 실행은 기존 CMS 책임으로 유지한다. [CMS 모델](../../database/dbml/cms.dbml)과 [심사 서비스](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java)의 검사를 재사용한다.

1. `CMS.CONTENT.PUBLISH` 신청 시 CMS 제출과 공통 요청을 함께 저장한다. 콘텐츠 OID, `draftRevOid`, 예약이 있으면 예약 식별자와 시각을 고정한다. 기존 `liveRevOid`는 유지한다.
2. 결정 시 CMS가 소유 회사·심사 권한·작성자 본인 여부·작업 버전·예약 일치 여부를 확인한다. 장면 콘텐츠 실행 검증과 반려 피드백 검사도 유지한다. 버전이나 예약이 다르면 기존 결정으로 새 버전을 발행할 수 없다.
3. 즉시 승인 시 CMS가 심사 이력을 기록하고 해당 리비전을 발행한다. 예약 승인 시 기존 발행 이벤트에 연결하고 실제 발행 성공 전까지 공통 반영 상태는 대기다. 별도 발행 일정을 중복 생성하지 않는다. 반려 시 기존 공개본은 유지한다.
4. 공통 경로를 선택한 요청은 기존 CMS 결정 API도 같은 연동부를 거치게 한다. 연동부가 호출하는 CMS 내부 심사 동작은 공통 요청을 다시 생성하지 않는다. 공통 결정 이력과 CMS 심사 이력은 요청 OID로 대조한다.

## 승인함과 정보 보호

승인함은 내 결재 대기·내 신청·처리 이력으로 구분한다. 목록에는 업무 종류, 허용된 요청자 표시명, 신청 시각, 결정과 반영 상태를 표시한다. HR 변경 전후 값과 CMS 미공개 본문은 업무 서비스에서 상세 권한을 확인한 뒤에만 보여 준다. 상세 권한이 없으면 요약·미리보기·링크에도 원문을 포함하지 않는다. 다른 회사 또는 권한 없는 요청에 식별자 존재 여부, 설정과 후보 목록을 노출하지 않는다. 로그와 알림에는 업무 원문이나 자유 입력 사유를 넣지 않는다.

## 업무 연동과 이슈별 수락 시험

| 이슈 | 구현 경계와 확인할 결과 |
|---|---|
| [#32](https://github.com/NowOne/now-gen/issues/32) · REQ-141 | 최소 요청·결정 계약, 지정 결재자 한 명, HR 별칭 즉시 반영. CMS는 기존 심사 회귀 시험. 아래 검증 후 [검증표](../requirements/coverage.md#req-141)에 근거 연결 |
| #33 · REQ-153 | 동작별 승인 필요 여부와 회사별 허용 한도. 기존 필수 승인을 낮출 수 없는지 확인 |
| #40~45 · REQ-142·151·152·143·154·150 | 버전 고정, 원본 유지, 실행 대기까지 중복 제한, 후보 해석, 규칙 버전과 권한 재검사, 증빙. CMS 전환 전 검증 |
| #51~54 · REQ-144·145·147·148 | 정족수와 반려 조건, 결정과 실행 분리, 취소·보상. CMS 예약 승인과 실제 발행 연결 시험 |
| #56~57 · REQ-146·149 | 기한 처리와 통합 승인함. 기한 경과로 승인되지 않고 업무별 열람 권한이 유지되는지 확인 |

**#32에서 먼저 실패를 재현할 사례**

- HR에서 승인 필수 별칭을 직접 변경하면 거절한다. 신청 후 조회하면 이전 값이 보이고 다른 결재자가 승인한 뒤에만 새 값이 한 번 반영된다.
- 자기 승인, 권한 회수, 다른 회사의 동일 OID, 값 바꿔치기, 중복 결정, 원본 수정 충돌에서는 원본과 기존 결정이 그대로다. 타사 조회는 요청 내용과 회사 설정을 반환하지 않는다.
- HR 저장 실패를 주입하면 승인 기록과 별칭 변경이 함께 롤백된다. 반려는 사유를 남기고 원본을 유지한다. 승인 제공자가 없는 기존 설치의 동작도 비교한다.
- CMS에서 기존 제출·승인·반려, 자기 심사 차단, 즉시 발행과 예약 발행을 회귀 시험한다. 공통 모듈을 추가해도 기존 심사 이력과 발행 이벤트가 두 번 생기지 않는다.

CMS 연동은 #32 범위 이후에 추가했다. [CMS 통합 시험](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java)에서 기존 API 우회 차단, 예약 변경 충돌, 발행 실패 후 재시도를 검증한다.

## HR 확장 필드 변경

HR 결재 모듈을 사용하는 회사 스키마에 `now_hr_field_change`를 준비한다. `ssx.fields.A.schema`에는 실제 회사 A의 스키마를 지정한다. `administrator`와 `reviewer`는 서로 다른 사용자이며 두 사용자 모두 HR 화면 권한이 필요하다. `ssx.fields.A.user.X_LIMIT.managed=true`로 관리할 키를 지정한다. 그룹은 `group`을 사용한다. 기존 필드의 `type`은 최초 기준으로 고정하고 신규는 생략한다. 이후에는 설정을 덮어쓰지 않고 결재를 거친다.

`POST /adm/api/hr/field-approvals`에 `Idempotency-Key`와 `{"model":"user","key":"X_LIMIT","version":0,"type":"INTEGER"}`를 보낸다. 공통 결재함에서 적용 버전과 저장 건수, 폼·검색·이력 영향을 확인한다. TEXT, INTEGER, BOOLEAN으로 해석할 수 없는 값이 있으면 이전 작업을 먼저 마친다. DELETED는 이전 행을 보존하고 새 입력을 막는다. 반영된 정의만 버전이 증가한다. 신청 시점과 반영 시점에 권한과 기준 버전, 저장 건수, 호환성을 검사한다.
