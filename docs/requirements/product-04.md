---
type: Requirements
title: "이벤트·자동화·대량 처리"
description: "이벤트와 알림, 자동화 및 대량 처리에 관한 제품 요구와 수락 조건을 정의한다."
tags: [요구사항, 이벤트, 자동화]
---
# 이벤트·자동화·대량 처리

[요구 색인](README.md) · [구현 패턴](../design/patterns.md) · [검증](../review/checks.md)

단계·중요도는 제품 목표다. 이관 시점의 판정과 과제는 `0b74b8604` 당시 기록이므로 변경 전에 다시 검증한다. 번호별 실행 결과는 작업 ID와 함께 별도로 기록한다.

## REQ-061 · 알림

3 업무 · 상

공통 앱 내 알림 센터와 실시간 전달을 제공한다. 이메일·SMS 등 외부 채널은 필요할 때 연결한다.

연결 기준 · AC-09

- **REQ-061.1** 앱 안에서 수신자가 실시간 알림을 받고 재접속 후 알림 센터에서 같은 항목을 조회한다.
- **REQ-061.2** 외부 채널이 없어도 내부 알림이 남고 다른 수신자에게 보이지 않는다.

이관 당시 · 수정 필요 · 로그만 남는 기본 경로에서 실제 알림 저장·수신 결과를 확인한다. (대조 61)

### 선택한 솔루션에 알림함을 연결하는 방법

1. [Notice DBML](../../database/dbml/notice.dbml)에 따라 회사별 업무와 같은 데이터 소스와 JPA 트랜잭션 관리자를 쓴다. 새 DB에는 [테이블과 인덱스](../../components/notice/persistence-jpa/src/main/resources/db/notice/notice.sql), [잠금 초기 행](../../components/notice/persistence-jpa/src/main/resources/db/notice/lock-rows.sql)을 이 순서로 스키마마다 한 번 설치한다. 기존 DB는 아래 이관 순서를 따른다. 운영 앱은 설치 SQL을 자동으로 실행하지 않는다. 관리자 H2 데모에서 `test-db`와 `notice-jpa`를 함께 켜면 새 스키마를 만들 때 잠금 행도 초기화한다.
2. 앱에 `implementation project(":now-notice-api")`와 `runtimeOnly project(":now-notice-starter")`를 추가하고 `notice-jpa` 프로필을 활성화한다. 기존 앱도 이벤트 어댑터와 별도로 이 두 모듈을 선택한다. 기존 JDBC 프로필과 저장소는 제거했다. 스키마 이관과 프로필 변경을 함께 적용한다. 인사 관리자에서는 `web-common-impl`의 [수신자 판정](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/notice/HrNoticeAudience.java)을 사용한다. 독립 앱은 `NoticeAudience`를 구현한다. 자체 엔티티가 있는 호스트는 `@EntityScan`에 해당 패키지를 명시해 함께 스캔한다. 회사별 HR 행의 회사 값이 비어 있으면 현재 회사가 바인딩된 경우만 허용한다. 비공개 업무의 권한과 필요성은 `NoticeRule` 구현을 빈으로 추가해 발송·재시도·조회 시 검사한다. CMS 첨부는 원문과 리비전이 활성이고 작성자와 초안 또는 공개본 포인터가 일치해야 한다. 수신 자격이 사라지면 `INELIGIBLE`, 업무가 만료되면 `OBSOLETE`로 남긴다.
3. 업무 저장 트랜잭션 안에서 [NoticeCenter](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeCenter.java)의 `enqueue`에 메시지와 사용자 OID 목록을 전달한다. `NoticeAudience.resolve`로 사용자·그룹·회사 범위를 합칠 수 있다. 재시도할 때 같은 이벤트 ID를 사용한다. `dueAt`은 UTC 기준 밀리초이며 0은 즉시 발송이다. 제목·본문에는 외부 비밀, 연락처, 권한이 필요한 업무 원문을 넣지 않는다.
4. 관리자 상단의 알림함은 `notice-jpa`에서만 표시된다. `GET /adm/api/notices`는 로그인한 사용자의 알림을 최대 50개 조회한다. `GET /adm/api/notices/events`의 SSE `refresh` 신호를 받으면 다시 조회한다. 본문은 실시간 신호에 포함하지 않는다. 탭마다 연결을 분리하고 재접속 때 다시 읽는다. `GET /adm/api/notices/preferences`로 수신 상태를 읽고 `PUT /adm/api/notices/preferences?level=NORMAL&enabled=false`로 수신을 해제한다. CRITICAL·REQUIRED 해제는 허용하지 않는다.
5. 즉시 발송은 업무 커밋 직후 처리한다. 예약·실패 건은 아래의 독립 작업자 또는 호스트가 회사별로 `deliverDue(company, now, limit)`를 호출할 때 처리한다. 기존 관리자 조회와 결재 작업자의 호출도 호환된다. 일시 장애는 60초 후 재시도하며 총 5회 실패하면 FAILED로 남는다. 회사·이벤트·수신자 키로 `now_notice_attempt`를 조회하면 시도 번호별 시각과 처리 결과를 확인할 수 있다. 업무 롤백과 재시도는 [트랜잭션 시험](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java)에서 확인한다.

#### 알림만 설치하는 경우

Spring Boot 앱에 업무 DB의 DataSource·트랜잭션 관리자와 회사·수신자·이벤트를 판정하는 `NoticeAudience` 빈을 제공한다. 수신자 판정이 없으면 기동을 거부한다. 결재·CMS·인사·웹·메시징 어댑터는 필요 없다. [독립 기동 시험](../../components/notice/starter/src/test/java/com/nowone/notice/NoticeStandaloneTest.java)에서 최소 호스트와 예약 전달을 확인할 수 있다. 양식 사용 시 [양식 권한과 기본값](../design/business.md#회사별-알림-양식)도 설정한다.

```properties
spring.profiles.include=notice-jpa
now.notice.worker.enabled=true
now.notice.worker.tenants.corp=tenant_a
now.notice.worker.delay=60s
now.notice.worker.limit=100
```

작업자는 기본적으로 꺼져 있다. 서버 설정의 회사 OID `corp`와 스키마 `tenant_a`를 실제 값으로 바꾼다. 회사별로 항목을 추가하고 스키마를 선택하는 데이터 소스는 호스트에서 구성한다. 공용 테이블도 회사 키로 구분한다. 작업자는 설정 주기마다 회사별 문맥에서 최대 지정 건수를 실행한다. 주기는 1초~1일, 처리량은 1~500건이다. 외부 스케줄러에서 직접 호출하면 내장 작업자는 꺼 둔다. 외부 스케줄러는 발송과 [미확인 보고](#req-068--확인)를 위해 `deliverDue`와 `reportOverdue`를 각각 호출한다.

#### 기존 알림 이관

발송 대기열 겸 수신함, 시도 이력, 수신 거부, 양식 버전 네 테이블은 각각 `oid` 하나를 기본키로 사용한다. 회사·이벤트·수신자 등의 기존 업무 키는 유일 제약으로 유지한다. 시도 이력은 이 키로 원본을 참조한다. `now_notice_lock`은 업무 데이터 없이 0~63의 고정 OID만 가진다. 같은 회사와 이벤트에 대한 최초 등록을 JPA 쓰기 잠금으로 직렬화한다. 잠금 행이 없으면 등록에 실패한다.

기존 네 테이블이 있는 H2에서는 업무 쓰기와 작업자를 멈추고 백업한 뒤 복제본에서 먼저 검증한다. [기존 테이블 이름 변경](../../components/notice/persistence-jpa/src/main/resources/db/notice/h2-prepare-068.sql) → `notice.sql` → `lock-rows.sql` → [기존 행 복사](../../components/notice/persistence-jpa/src/main/resources/db/notice/h2-copy-068.sql) 순서다. 기존 행에는 새 OID를 부여하고 확인 요청은 끈다. 원본 `old_notice_*`와 건수·업무 키·상태·수신 설정·양식 버전을 대조하고 JPA 스키마 검증을 거친다. 실패 시 작업을 재개하기 전에 백업과 이전 앱을 함께 복원한다. 다른 DB는 해당 제품의 DDL과 UUID 생성 방식, 잠금 동작을 별도로 검증해야 한다.

### 알림과 업무 이벤트를 연결해 확인하기

CMS 첨부 확정의 추적 키는 `cms-attachment-{리비전 OID}`다. 같은 키가 콘텐츠·리비전 이벤트의 `getTraceId()`, 알림 요청·시도의 `event_id`, 커밋 후 전달 신호에 남는다. 업무 중에는 동기 이벤트만 관찰된다. 롤백하면 커밋 후 리스너와 전달이 실행되지 않는다. 복구 작업은 DB에서 기한이 지난 요청을 다시 읽는다. [재시작 시험](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeProcessTest.java)은 브로커 없이 같은 임시 H2를 세 JVM에서 차례로 연다.

실제 알림함 시험은 `ui/runtime`에 설치한 모듈을 `NODE_PATH`로 지정하고 `CHROME_PATH`를 로컬 Chromium 실행 파일로 설정한다. `NOW_NOTICE_BROWSER=true`로 `./gradlew --offline :now-admin-mvc-server:test --rerun --tests '*NoticeDeliveryIntegrationTest'`를 실행한다. 루프백 관리자에 로그인한 뒤 실시간 수신과 새로고침 후 중복 여부를 확인한다.

## REQ-062 · 중요도

3 업무 · 중

CRITICAL, REQUIRED, NORMAL, OPTIONAL별로 사용자 수신 설정이 허용되는 범위를 정한다. 필수 알림을 개인이 해제할 수 없다.

연결 기준 · AC-09

- **REQ-062.1** CRITICAL·REQUIRED·NORMAL·OPTIONAL별로 허용된 설정을 바꾼 뒤 실제 수신 여부를 비교한다.
- **REQ-062.2** 개인이 필수 알림을 해제하려 해도 변경이 적용되지 않는다.

이관 당시 · 미확인 · 필수 알림 우선순위와 개인 수신 해제 한도를 적용하는 공통 정책이 미확인이다. (범위 조사)

## REQ-063 · 전달

3 업무 · 상

신뢰성이 필요한 알림은 업무 이벤트와 영속 Outbox를 연결한다. 외부 브로커는 선택 사항이다.

연결 기준 · AC-09

- **REQ-063.1** 업무 커밋과 함께 Outbox 레코드가 남으며 브로커 없이 재기동 후 발송된다.
- **REQ-063.2** 업무 롤백 시 발송되지 않는다. 같은 이벤트를 재전달해도 같은 수신자에게 중복 발송되지 않는다.

이관 당시 · 부분 · CMS 발행 작업은 영속화한다. 알림과 업무 트랜잭션을 원자적으로 연결하는 공통 Outbox는 별도다. (CmsContentPubEventWorker)

## REQ-064 · 이벤트 처리

3 업무 · 상

now-cm-event를 확장한다. 동일 트랜잭션 동기 처리, 커밋 후 처리, 복구 가능한 비동기 처리, DB Outbox를 구분한다. 중복 방지·재시도·추적을 제공한다.

연결 기준 · AC-09

- **REQ-064.1** now-cm-event의 동기·커밋 후·복구 가능한 비동기·Outbox 경로마다 처리 시점과 추적 식별자를 확인한다.
- **REQ-064.2** 롤백한 업무의 커밋 후 처리는 실행되지 않는다. 복구 대상의 실패와 재시도 이력이 연결되고 결과는 한 번만 반영된다.

이관 당시 · 부분 · 이벤트 발행과 트랜잭션 리스너는 있다. 전달 보장 수준과 복구·멱등 처리를 표준화한다. (SpringEventPublisher L18, HrUserEventListener)

## REQ-065 · 이벤트 내용

3 업무 · 상

발생 시점의 최소 사실을 보존한다. 발송·재시도 전에 대상의 유효성, 현재 권한과 필요성을 재확인하고 생략 사유를 남긴다.

연결 기준 · AC-09

- **REQ-065.1** 발생 시점의 최소 사실만 저장하고 발송 시 대상·권한·필요성을 재평가한다.
- **REQ-065.2** 첫 실패 뒤 권한을 회수하면 재시도에서 발송을 생략하고 사유를 추적할 수 있다.

이관 당시 · 부분 · 업무 전용 이벤트 처리가 있다. 알림 재시도 시 현재 권한과 수신 사유를 재평가해야 한다. (DefaultCmsContentPubEventService)

## REQ-066 · 알림 양식

5 후속 · 중

모듈 기본 양식에 솔루션·회사별 변경을 허용한다. 직접 메시지, 언어·채널·변수, 시험 발송과 버전 복원을 지원한다.

이관 당시 · 미확인 · 발송 양식의 모듈·회사별 변경, 검증, 시험 발송과 복원 근거가 부족하다. (범위 조사)

## REQ-067 · 수신자

3 업무 · 중

P0 사용자·그룹·회사, P1 역할·권한·소유자·담당자·관리자, P2 구독자·사용자 정의 규칙을 지원한다. 자격을 확인하고 중복을 제거한다.

연결 기준 · AC-09

- **REQ-067.1** 사용자·그룹·회사 수신 대상을 중복 지정해도 자격 있는 사람마다 한 건씩 도착한다.
- **REQ-067.2** 다른 회사와 자격을 잃은 수신자에게는 발송되지 않는다.

이관 당시 · 미확인 · 사용자·그룹·회사 수신자 집합을 계산하고 중복을 제거하는 서비스가 미확인이다. (범위 조사)

## REQ-068 · 확인

5 후속 · 하

확인 없음, 읽음, 명시적 확인, 기한 내 확인, 상위 보고를 구분한다. 알림 확인이 업무를 완료시키지 않는다.

기본 메시지에는 확인 버튼이 없다. 업무가 `Message.requiringConfirmation(ackDueAt)`으로 명시적 확인을 요청한다. 기한은 UTC 밀리초이며 `null`이면 확인만 받고 보고하지 않는다. 발송 예정 시각 `due_at`과 확인 기한은 독립적이다. 아래 동작은 모두 전달 상태 `DELIVERED`를 유지한다.

| 사용자 동작과 조건 | 기록과 효과 |
|---|---|
| 목록 조회·SSE 재접속 | 읽음과 확인을 기록하지 않는다. 확인 대기는 `GET /adm/api/notices/pending?after=`에서 이벤트 ID 순으로 조회하며 51번째 항목으로 다음 쪽 유무를 판단한다. |
| 개별 알림 열기 | `PUT /adm/api/notices/read?eventId=…`가 최초 `read_at`을 기록한다. |
| 확인 버튼 누르기 | `PUT /adm/api/notices/confirm?eventId=…`가 확인 요청의 최초 `ack_at`을 기록한다. 기한이 있으면 `ack_at <= ack_due_at`까지 기한 내 확인이다. 승인·반영은 별도 업무에서 처리한다. |
| 기한을 지난 미확인 건 | 회사별 작업자가 수신함 접속과 무관하게 검사한다. 원본을 잠그고 확인·보고 여부와 현재 자격을 다시 확인한 뒤 보고 알림 등록과 `escalated_at` 기록을 한 트랜잭션에 담는다. 이후 확인해도 보고 이력은 유지한다. |

웹은 인증된 회사와 사용자만 사용한다. 다른 사람의 알림이나 자격을 잃은 건은 열람·확인을 거절한다. 변경이 커밋된 뒤 해당 수신자의 탭에 재조회 신호를 보낸다. 상급자는 호스트의 `NoticeAudience.supervisor`가 결정한다. 관리자는 같은 회사의 활성 대표 부서 책임자를 사용한다. 본인, 권한이 없는 사용자, 미지정 대상은 건너뛰고 다음 주기에 재검사한다. 보고 알림에는 원문을 복제하지 않으며 추가 확인을 요구하지 않는다.

## REQ-069 · 발송 시점

3 업무 · 중

P0 즉시·예약, P1 지연·반복·조건·묶음·방해 금지 시간, P2 요약·빈도 제한·업무일·사용자 시간대를 적용한다.

연결 기준 · AC-09

- **REQ-069.1** 즉시 발송과 예약 발송을 구분하고 예약 시각 직전과 도달 시점을 비교한다.
- **REQ-069.2** 예약 전에는 전달되지 않고 같은 시각을 다시 처리해도 중복되지 않는다.

이관 당시 · 부분 · 예약 발행은 콘텐츠 전용이다. 알림 예약과 묶음 발송을 별도 검증한다. (CmsContentPubEventWorker)

## REQ-070 · 스케줄러

5 후속 · 중

선택 모듈로 내장 실행부터 시작한다. 이후 분산 실행과 외부 스케줄러 연동을 지원한다.

이관 당시 · 부분 · CMS 워커는 있다. 독립 설치 가능한 범용 일정 관리 기능은 미확인이다. (CmsContentPubEventWorker, CmsWebhookWorkerIntegrationTest)

## REQ-071 · 작업 정의

5 후속 · 상

개발자가 실행 작업과 허용 인수를 등록한다. 관리자는 등록된 Java 작업, 이벤트, 알림, API, 배치, 워크플로를 예약한다. 임의 스크립트 실행은 허용하지 않는다.

이관 당시 · 미확인 · 등록 작업과 허용 인수만 선택하는 관리자 기능이 필요하다. (범위 조사)

## REQ-072 · 누락 일정

5 후속 · 중

SKIP, FIRE_ONCE, FIRE_ALL, LATEST_ONLY, MANUAL, CUSTOM 중 작업에 맞는 재개 방식을 정한다.

이관 당시 · 미확인 · 누락 일정의 재실행 규칙을 작업별로 적용하는 근거가 부족하다. (범위 조사)

## REQ-073 · 동시 실행

5 후속 · 상

회사와 작업 단위를 기본으로 한다. 전역·회사·작업·업무 키 범위에서 건너뛰기, 대기, 병합, 병렬 실행을 정한다.

이관 당시 · 부분 · CMS 작업의 중복 처리 검증이 있다. 범용 작업 키와 대기·병합·병렬 처리가 남았다. (CmsPubEventWorkerIntegrationTest)

## REQ-074 · 실패 복구

5 후속 · 중

실행 전체와 개별 항목의 실패를 구분한다. 부분 성공, 재시도 한도와 점진적 대기를 지원한다.

이관 당시 · 부분 · 전용 워커의 실패 처리를 공통 실행·항목별 재시도와 구분한다. (CmsWebhookWorkerIntegrationTest)

## REQ-075 · 배치

5 후속 · 중

선택 모듈로 P0 분할 처리·결과·트랜잭션·진행률, P1 중단 지점 재개와 재시도, P2 병렬 처리를 제공한다. Spring Batch 채택은 미정이다.

이관 당시 · 미확인 · 청크·진행률·체크포인트를 제공하는 선택 배치 모듈을 확인하지 못했다. (범위 조사)

## REQ-076 · 처리 단위

5 후속 · 상

전체, 묶음, 개별 항목, 업무 그룹, 임시 적재, 사용자 정의 트랜잭션을 선택한다. 사전 검증 모드에서는 업무 데이터를 변경하지 않는다.

이관 당시 · 미확인 · 전체·그룹별 트랜잭션 선택과 업무 무변경 사전 검증을 공통화해야 한다. (범위 조사)

## REQ-077 · 입출력

5 후속 · 중

메타데이터 기반 XLSX·CSV 양식, 가져오기·내보내기, 검증과 권한을 제공한다. P1 매핑·오류 보고서·비동기, P2 복합 시트와 추가 형식을 지원한다.

이관 당시 · 미확인 · 그리드 수준 출력과 구별되는 XLSX·CSV 왕복 검증, 권한·오류 보고의 구현이 미확인이다. (범위 조사)

## REQ-078 · 대상 식별

5 후속 · 중

OID, 업무 복합 키 또는 모델별 식별 규칙을 쓴다. INSERT, UPDATE, UPSERT, INSERT_IGNORE, VALIDATE_ONLY를 구분한다.

이관 당시 · 미확인 · 복합 키와 입력 모드를 선택하는 공통 대량 처리 정책이 미확인이다. (범위 조사)

## REQ-079 · 값 변경

3 업무 · 상

부분 수정 시 필드 누락과 빈 입력은 기존 값을 유지한다. SET, CLEAR, DEFAULT 의도를 API·엑셀·그리드·AI에서 일관되게 구분한다.

연결 기준 · AC-07

- **REQ-079.1** 기존 값이 있는 필드에서 누락·빈 입력은 보존, SET은 지정값, CLEAR는 제거, DEFAULT는 기본값으로 다시 조회된다.
- **REQ-079.2** 허용되지 않은 CLEAR는 거부된다. 같은 변경 의도를 적용 대상 API·그리드와 설치된 입력 경로에서 비교한다.

이관 당시 · 부분 · 일부 HR 부분 수정에서 누락을 구별한다. 빈 값과 명시적 초기화 규약을 채널 간 일치시킨다. (HrUserProfilePatch, HrGroupPartialEditIntegrationTest)

공통 코드의 `ShareCodeInput`에서 설명을 누락하거나 빈 문자열을 보내면 기존 값을 유지한다. 새 설명은 `codeNote`로 보내고 설명 제거는 `clearCodeNote: true`만 보낸다. 순서를 0으로 되돌릴 때는 `defaultSortOrder: true`만 보낸다. 동일 필드의 값과 명령을 함께 보내면 요청을 거부한다. 등록 시 0 이하 순서는 기존 자동 채번을 따른다.

## REQ-080 · 동시 수정

3 업무 · 상

버전이 달라지면 저장을 거절하고 비교를 제공한다. 안전한 변경만 선택적으로 병합한다. 강제 반영은 별도 권한과 감사 기록을 요구한다.

연결 기준 · AC-07

- **REQ-080.1** 같은 버전을 읽은 두 사용자가 차례로 저장하면 늦은 요청에 충돌과 비교 정보가 표시된다.
- **REQ-080.2** 첫 저장을 보존한다. 병합·강제 반영을 제공하면 충돌 항목의 자동 병합을 막고 강제 권한과 감사를 확인한다.

이관 당시 · 부분 · 화면 리비전과 CMS 경합 검증이 있다. 일반 업무 수정의 비교·거부·병합 경로가 남았다. (DefaultA2uiPageService L46, CmsRouteConcurrencyIntegrationTest)

공통 코드 수정 요청에는 직전 조회의 `updateTime`을 함께 보낸다. 관리자는 저장 직전에 현재 버전을 다시 확인해 변경된 필드 이름과 두 버전을 표시하고 입력을 유지한다. 그 사이 다른 요청이 저장해도 서버가 잠근 행의 시각을 비교하고 `UPDATE_CONFLICT`로 거부한다. 이전 호출자와의 호환을 위해 버전을 생략한 요청은 순차 처리하므로 변경 충돌을 탐지하려면 조회한 값을 함께 보내야 한다. 강제 덮어쓰기와 자동 병합은 제공하지 않는다.

[공통 코드 브라우저 시험](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java)은 로그인한 Chromium과 같은 서버의 GraphQL 요청을 대조한다. 위의 알림 시험과 같이 Node·Chromium 경로를 지정하고 `NOW_CODE_BROWSER=true`에서 `./gradlew --offline :now-admin-mvc-server:test --rerun --tests '*ShareCodeBrowserTest'`를 실행한다.

## REQ-081 · 버전 없는 입력

5 후속 · 상

업무별로 재조회·비교·승인 또는 신뢰 필드 한정 방식을 적용한다. 원본을 확인할 수 없으면 무조건 덮어쓰지 않는다.

이관 당시 · 부분 · 잠금 후 원본을 다시 읽는 사례는 있다. 무버전 입력의 신뢰 필드와 승인 기준을 명시한다. (HrUserJPAdapterRepository L446)

## REQ-082 · 필드 소유권

보류 · —

보류. 내부·외부·양방향·최초 입력·수동 관리 구분은 외부 연계를 재개할 때 검토한다.

이관 당시 · 보류·철회 · 외부 필드 소유권은 연계 모듈 재개 시 검토한다. (settings.gradle)

## REQ-083 · 외부 삭제

보류 · —

보류. 명시적 삭제와 누락을 구분하고 전체 스냅샷 검증 및 유예 조건은 재개 시 설계한다.

이관 당시 · 보류·철회 · 외부 원본 누락·삭제 규칙은 보류한다. (settings.gradle)

## REQ-084 · 외부 시스템

보류 · —

보류. 전용 연계 모듈과 커넥터를 현재 개발 범위에서 제외한다.

이관 당시 · 보류·철회 · 과거 동기화 모듈을 불러오는 별도 시험 설정이 있다. 기본 제품 연계 개발은 보류한다. (a2ui-domains.gradle L9)

## REQ-085 · 범용 변환

보류 · —

보류. 외부 연계용 매핑·변환 엔진은 채택하지 않았다. 77번의 파일 입력 매핑은 유지한다.

이관 당시 · 보류·철회 · 범용 매핑 엔진은 미채택이다. 파일 입력 매핑은 77번에서 다룬다. (settings.gradle)
