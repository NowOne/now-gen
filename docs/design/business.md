---
type: Reference
title: "도메인별 업무 규칙과 영향"
description: "도메인 변경 시 보존할 실제 업무 동작과 실행 근거, 추가 점검 범위를 안내한다."
tags: [도메인, 업무규칙, 영향]
---
# 03 · 도메인별 업무 규칙과 영향

[목차](../guide/contents.md) · [기능 검색어](map.md) · [실행 기준표](../review/baseline.md)

아래는 변경할 때 먼저 지켜야 할 실제 동작이다. 모든 허용 조건을 이 문서만으로 추론하지 않는다. 표의 ID는 실행 근거다. 추가 점검은 아직 개별 기능에서 확인해야 하는 범위다.

## AM · 접근 권한

[기능](../ref/am.md) · [저장](../ref/db-am.md) · [구현·테스트](../ref/now-am.md)

`DefaultAmAccessChecker.check`는 사용자와 요청 경로를 받아 클라이언트를 결정하고 리소스를 찾는다. 리소스는 ENABLED여야 하고 권한 해시가 필요하다. 사용자 권한과 리소스 권한에 공통 원소가 있으면 허용한다. 사용자·경로·클라이언트·리소스·권한 목록이 없을 때의 거절을 유지한다.

AM1과 AM2는 교집합 여부를 대조한다. 역할·권한·대상 조건을 수정하면 `DefaultAmModelInterService`의 계산과 캐시 무효화를 함께 본다. 메뉴를 숨긴 뒤에도 API 직접 요청을 거절하는지는 `AmGraphQLAuthorizationTest`와 `AmAuthorizationWiringTest`에서 별도로 확인한다.

### 화면 권한과 GraphQL 필드를 연결하기

REQ-011·012·025·030의 [GraphQL 판정기](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java)는 로그인과 전역 허용 역할 `ssx.gql.access.list`를 유지하면서 타입·필드별로 권한을 더 좁힌다. 다음은 배포 설정 예시이며 역할 OID와 경로를 실제 등록값으로 바꾼다.

```properties
ssx.gql.access.ShareHistoryQuery.roles=history-reader
ssx.gql.access.LoginHistoryQuery.roles=login-reader
ssx.gql.access.ShareHistoryMutation.rollback.roles=history-restorer
ssx.gql.access.ShareHistoryMutation.rollback.resource=/adm/history-restore
ssx.gql.access.ShareHistoryMutation.rollback.denied-users=temporarily-blocked-user
```

- 타입과 필드 모두 지정하면 각 단계의 역할 목록에서 적어도 하나씩 보유해야 한다. `blocked=true`나 `denied-users`에 해당할 때는 역할이 있어도 거절한다. `resource`를 연결하면 화면의 Client·등록·활성·권한 검사도 통과해야 한다.
- 미등록 동작은 기본 거부한다. [관리자 허용 목록](../../solutions/admin/src/main/resources/config/gql-access.properties)과 [선택 CMS 목록](../../components/content/starter/src/main/resources/config/optional/gql-access.properties)의 `ssx.gql.access.타입.fields`에 나열한 필드는 전역 허용 역할이 사용할 수 있다. 별도로 타입·필드 역할이나 화면 자원을 지정해도 명시 등록으로 본다. `ssx.gql.access.ShareCodeMutation.validateRows.requires=ShareCodeMutation.add`는 행 검사에도 실제 등록 권한을 요구한다. 선행 조건은 한 단계만 허용하고 순환은 거절한다. 이관 중에만 `ssx.gql.access.require-mapping=false`로 기존 전역 역할 방식을 선택할 수 있다.
- 솔루션은 [AmAccessRestriction](../../components/authorization/api/src/main/java/com/nowone/am/inter/AmAccessRestriction.java) 빈으로 추가 차단 조건을 제공할 수 있다. 화면과 GraphQL에 공통으로 적용되며 권한을 확대할 수 없다. 호출 전에는 실제 요청에 쓰이는 `CmAccessChecker.check`로 같은 사용자와 경로를 대조한다. GraphQL 경로는 `GQL:ShareHistoryMutation.rollback`처럼 준다.

### 권한을 변경하지 않고 접근 판정 확인하기

REQ-012의 모의 요청은 관리자 세션과 CSRF 토큰이 필요하다. `/adm/am-resource`에 접근할 수 있는 관리자는 `POST /adm/api/access/preview`에 `{"userOid":"사용자OID","path":"GQL:ShareHistoryQuery.get"}`을 전송한다. 화면은 `path`에 `/adm/share-history`를 넣는다. 같은 회사의 대상에 대해서만 실제 판정기가 계산한 불리언을 반환한다. 조회·복원 같은 업무 동작과 대상 계정의 로그인은 실행하지 않는다. 실제 요청 시점에 권한을 다시 확인한다.

## CMS · 콘텐츠와 리비전

[기능](../ref/cms.md) · [저장](../ref/db-cms.md) · [구현·테스트](../ref/now-cms.md)

`DefaultCmsContentService.add/edit`가 공통 저장 흐름을 실행한다. 최초 저장은 버전 1과 작업 포인터를 만들고 수정은 이전 이력을 남긴다. `draftRevOid`와 `liveRevOid`를 분리한다. 저장과 발행의 결과가 다르다. 발행은 잠근 콘텐츠의 상태와 대상 리비전을 다시 확인한다.

CMS1·CMS2는 최초 저장과 실패 시 롤백을 다룬다. 수정 충돌, 반려, 재발행, SCENE 검증 실패 때 기존 서비스본 유지, 분류·미디어 참조를 확인한다. 리뷰는 `submitReview/approveReview/rejectReview`에서 생성한다. `CmsContentRevision`과 `CmsContentReview`에 일반 변경 API를 자동으로 추가하지 않는다.

### 예약과 게시 중단

CMS가 설치되고 글 메뉴 권한이 있으면 관리자 첫 화면에 [글 목록](../../ui/runtime/src/domain/Posts.tsx)이 열린다. 제목과 게시판을 조합해 검색하고 제목을 눌러 편집한다. 발행 보기는 공개본을 기준으로 하므로 수정본을 작성하거나 검토하는 글도 포함한다. 예약 보기에는 재시도가 필요한 실패도 포함한다. 작성자 이름을 가져올 수 없으면 ‘이름 없음’으로 표시한다.

**작업 → 글 복사**는 제목·요약·종류·본문 형식·본문만 새 편집 창으로 옮긴다. 저장하면 새 비공개 초안이 된다. 검토·발행 내역은 해당 글의 작업 메뉴에서 확인한다.

#### 사내 게시판 권한 설정

**CMS 관리 → 게시판 → 등록**에서 이름과 유형을 선택한다. 자유게시판은 재직 중인 같은 회사 직원이 읽고 부서 게시판은 선택한 부서의 현재 소속 직원만 읽는다. **글쓰기 허용**과 **댓글·답글 허용**은 서로 독립적이다. 두 항목을 끄면 읽기만 가능하다. 저장 전에 독자와 작성 범위를 확인한다. 등록한 담당자에게 게시판 관리 권한이 남아 있을 때만 수정할 수 있다.

사내 게시판은 루트에 등록한다. 공개 게시판과 사내 게시판 사이의 유형 변경과 사내 게시판의 기본 게시판 지정은 허용하지 않는다. 사내 게시판끼리 독자 범위를 바꾸면 기존 글에도 적용된다. 댓글·답글과 글의 수정·삭제에는 요청 시점의 읽기·작성 권한과 본인 여부가 모두 필요하다. 사내 글의 다른 게시판 연결이나 이동은 허용하지 않는다.

H2 선택 설정에서 일반 사용자 역할 `SSO_USER`에 `/staff/boards` 접근 권한을 연결한다. 이 권한은 관리자 메뉴 접근을 허용하지 않는다. 다른 환경은 해당 자원과 역할을 AM에 등록하고 `now_cms_board`에 `dept_oid`, `write_yn`, `comment_yn` 열을 적용한다. HR 소속 또는 AM 권한을 확인할 수 없으면 직원 요청을 거부한다. 직원 화면은 [#17](https://github.com/NowOne/now-gen/issues/17), 댓글과 답글은 [#18](https://github.com/NowOne/now-gen/issues/18)에서 연결한다.

#### 직원 게시판에서 글 관리

직원은 사내 게시판(`/staff/boards`)에서 일반 계정으로 로그인한다. 메뉴에는 읽을 수 있는 게시판만 표시된다. 글쓰기 전에 게시판 이름 아래의 **사내 전체** 또는 부서명을 확인한다. 제목을 검색해 글을 열고 **목록**으로 돌아가면 같은 검색 결과에서 읽던 글로 돌아온다.

**글쓰기**에서 제목과 본문을 입력한다. 파일은 한 개까지 첨부할 수 있다. **등록**하면 해당 게시판에서 글이 열린다. 글쓰기 권한이 있는 본인만 수정하거나 삭제할 수 있다. 다른 탭에서 먼저 저장했을 때는 입력을 복사한 뒤 최신 글을 다시 연다. 소속이나 권한 변경으로 접근이 막히면 현재 소속과 게시판 설정을 확인한다. 다른 게시판으로 자동 전송하지 않는다.

#### 직원 게시글에서 대화하기

본문 아래에서 댓글을 작성하거나 원댓글의 **답글**을 눌러 대상 이름을 확인한다. 한 항목에 최대 2,000자까지 입력할 수 있다. **등록** 또는 Ctrl+Enter로 저장하고, **취소**하면 원래 버튼으로 돌아간다. 답글에는 다시 답글을 달 수 없다.

글쓰기와 댓글 권한은 서로 독립적이다. 댓글이 허용되어야 본인의 댓글·답글을 수정하거나 삭제할 수 있다. 답글이 있는 원댓글을 삭제하면 원댓글 자리에 ‘삭제된 댓글입니다’만 남는다. 댓글 작성이 중지되더라도 글을 읽을 수 있는 동안 기존 대화를 볼 수 있다.

댓글은 게시본 대신 원글에 연결한다. 저장과 삭제는 원글을 잠근 뒤 현재 게시판 연결과 권한, 부모나 작성자를 확인하고 같은 트랜잭션에서 처리한다. 댓글용 게시·승인이나 캐시 갱신은 없다. 기존 설치에는 [댓글 테이블](../../database/dbml/cms.dbml)과 같은 글의 부모만 참조하는 제약이 필요하다.

#### 버전 비교와 휴지통 복구

편집기의 **변경 이력**에서 작성자·시각·변경 메모와 현재 공개본·작업본을 확인한다. 두 버전을 고르면 제목·요약·본문과 이미지·첨부 변경을 비교한다. **이 버전으로 새 초안 만들기**는 선택한 버전을 새 이력으로 저장하고 기존 공개본과 원본 이력을 유지한다. 개인 임시 저장본은 편집기 위쪽에서 별도로 복원한다.

**휴지통으로 이동**하면 게시가 중단되고 일반 목록·방문자 검색·직접 주소에서 사라진다. 조회와 삭제 권한이 있는 운영자는 **휴지통**에서 찾을 수 있다. **비공개로 복구**하면 작업본을 작성 중으로 되돌린다. 대표 주소가 비활성화되거나 중복되면 콘텐츠 경로를 확인한다. 파일을 사용할 수 없으면 원본 파일과 열람 권한을 확인한다. 다른 사람이 먼저 저장했다면 글을 다시 열어 비교한다.

두 복원 모두 기존 발행 예약을 재개하지 않는다. 방문자에게 보이려면 게시판 글은 다시 게시하고 공식 콘텐츠는 검토·승인 절차를 거친다.

관리자 글 목록의 **작업 → 발행 관리**에서 공개본·작업본·예약 버전을 확인한다. 게시판 글은 지금 게시할 수 있다. 공식 페이지와 문서는 다른 사람이 승인한다. 예약 요청에는 미래 시각(`scheduledTime`, 밀리초)과 확인한 `draftRevOid`가 필요하다. 예약본을 바꾸려면 기존 예약을 취소하고 새 버전으로 다시 예약·검토한다. 게시 중단과 예약 취소는 각각 현재 공개본과 다음 예약에만 적용된다.

예약은 기본적으로 꺼져 있다. 관리자 서버에서 `now.cms.pub-event.worker.enabled=true`와 `now.cms.pub-event.worker.comp-oids`를 설정하고 회사 OID에 해당하는 스키마로 연결되는지 확인한다. 장기 미완료 상태가 실패로 바뀌면 공개본과 예약 버전을 대조하고 **다시 시도**를 선택한다. 다음 실행 후 발행 관리에서 공개 버전을 다시 확인한다. [선점 기한과 복구 기준](../../components/content/GLOSSARY.md#53-발행-상태-pub_status)을 따른다.

#### 예약 발행 실행 방식 선택

기본 배포는 기존 CMS 워커를 사용한다. 내장 스케줄러를 사용하려면 관리자 서버를 `./gradlew -PembeddedScheduler=true :now-admin-mvc-server:bootJar`로 빌드하고 아래 설정으로 시작한다. HR 최소 서버에는 포함되지 않는다. 소스 의존성 색인은 선택 설치 선언도 직접 의존으로 집계한다.

```properties
now.cms.pub-event.worker.enabled=true
now.cms.pub-event.worker.comp-oids=company
now.cms.pub-event.worker.limit=100
now.cms.pub-event.worker.fixed-delay=60000
now.scheduler.enabled=true
now.scheduler.job=cms.publish
```

`company`는 발행을 허용할 실제 회사 OID로 바꾼다. 주기는 작업 완료 후 다음 실행까지 기다리는 밀리초다. 실행할 회사와 건수는 기존 워커 설정에서만 가져온다. 내장 모듈은 [등록 계약](../../platform/transaction/src/main/java/com/nowone/cm/service/JobScheduler.java)을 통해 받은 Java 작업 중 하나를 예약한다. 현재 시작 설정으로 선택할 작업은 `cms.publish` 하나다. 워커가 꺼져 있거나 회사가 없거나 건수가 양수가 아니면 등록되지 않는다. 내장 실행을 켠 상태에서 미등록 작업, 스크립트, 추가 인수를 지정하면 시작에 실패한다.

`now.scheduler.enabled=false`로 재시작하거나 선택 모듈을 제외해 빌드하면 기존 CMS 트리거로 돌아간다. 워커 설정은 유지한다. 두 실행 방식은 한 앱에서 동시에 등록되지 않는다. 웹훅은 아래 관리자 예약을 설정하지 않으면 기존 방식으로 실행한다. 이 선택은 단일 앱에 적용되며 여러 서버 사이의 실행 조정과 외부 스케줄러 연동은 지원하지 않는다.

#### 관리자가 웹훅 예약하기

위와 같이 내장 모듈을 포함한 관리자 서버에서 한 회사의 스키마와 서버 전용 영구 저장 경로를 지정한다. 웹훅만 관리할 때는 `now.scheduler.job`을 생략한다. 예약 발행도 내장 모듈에서 실행하려면 위 발행 설정을 함께 사용한다.

```properties
now.scheduler.enabled=true
now.scheduler.company=company
now.scheduler.directory=./data/schedules
now.cms.webhook.worker.enabled=true
now.cms.webhook.worker.limit=100
```

해당 회사에서 ADMIN 역할과 환경 설정 관리 권한(`/adm/share-config`)을 가진 사용자가 로그인한 뒤 다음 API를 사용한다.

1. `GET /adm/api/scheduler/jobs`로 작업 이름, 종류, 인수별 상한과 현재 예약을 조회한다. 첫 예약 전에는 웹훅을 전달하지 않는다.
2. `PUT /adm/api/scheduler/jobs/cms.webhook`에 JSON 본문 `{"delayMillis":60000,"arguments":{"limit":3}}`을 보내면 1분 뒤부터 최대 3건씩 처리하고 매회 완료 후 1분을 기다린다. 간격은 1초부터 24시간까지 밀리초 정수로 지정한다. 성공하면 HTTP 204를 반환한다.

개발자는 시작 시 `JobScheduler.Managed.register`로 작업 이름, 종류(Java·이벤트·알림·API·배치·워크플로), 필수 정수 인수별 상한과 실행 함수를 등록한다. 웹훅은 `limit`만 1부터 워커 상한까지 받는다. 등록하지 않은 작업·인수, 스크립트 또는 범위를 벗어난 값은 거절하고 기존 예약을 보존한다. 유효한 변경은 회사별 작업 파일을 원자적으로 교체한 뒤 적용한다. 재시작하면 저장값을 다시 검사하고 누락된 웹훅 조회를 한 번으로 합친다. 관리자 예약 설정을 제거하면 활성 워커는 기존 자동 실행으로 돌아간다.



### 같은 시간에 도착한 작업 처리

한 JVM에서 같은 내장 스케줄러 모듈을 사용하는 실행자들은 선점 상태를 공유한다. 기존 등록은 회사와 작업 이름이 모두 같은 실행이 진행 중이면 이번 호출을 건너뛴다. 여러 회사를 순회하는 CMS 발행은 회사마다 따로 선점한다. 회사 정보 없이 등록한 단일 시작 작업은 같은 이름끼리 선점한다.

개발자는 [JobScheduler.Definition](../../platform/transaction/src/main/java/com/nowone/cm/service/JobScheduler.java)의 네 번째 인수로 동시 실행 조건을 지정한다. 예를 들어 아래 작업은 한 회사의 같은 주문에 대해 실행 중인 한 건 외에 최대 두 건을 5초까지 기다린다.

```java
new JobScheduler.Definition("orders.sync", JobScheduler.Kind.API, Map.of("orderId", 1000000),
        new JobScheduler.Concurrency(JobScheduler.Scope.BUSINESS_KEY, JobScheduler.Overlap.WAIT, "orderId", 2, 5000))
```

| 범위 | 같은 선점을 사용하는 호출 |
|---|---|
| COMPANY_JOB | 같은 회사의 같은 작업. 기본값 |
| GLOBAL | 이 범위를 지정한 모든 회사와 작업 |
| COMPANY | 같은 회사의 작업 |
| JOB | 회사가 달라도 이름이 같은 작업 |
| BUSINESS_KEY | 같은 회사에서 지정한 필수 정수 인수의 이름과 값이 같은 작업 |

서로 다른 범위는 선점을 공유하지 않는다. 업무 키를 사용하지 않으면 인수명은 `null`로 둔다. 관리자는 주기와 허용 인수만 바꿀 수 있다.

- `SKIP`은 선점 중인 호출이 있으면 이번 회차를 건너뛴다. `PARALLEL`은 선점을 하지 않는다. 두 방식의 대기 건수와 시간은 모두 0이다.
- `WAIT`는 도착 순으로 기다린다. `MERGE`는 실행 중 추가로 도착한 한 건을 대기시키고, 회사·작업·전체 인수가 같은 후속 호출을 그 대기 건에 합친다. 다른 회사나 다른 인수의 작업은 별도로 대기한다.
- 대기 건수는 실행 중인 한 건을 제외하고 선점 단위별로 설정한다. 한도 초과, 시간 초과 또는 인터럽트가 발생한 회차는 실행하지 않는다. 대기 시간은 1밀리초부터 24시간까지다. 대기하는 동안 호출 스레드를 사용하므로 동시에 실행할 작업 수에 맞춰 실행자 수를 정한다. 고정 지연 트리거 하나가 스스로 병렬 호출을 만들지는 않는다.

대기 중 교체·종료된 예약은 실행하지 않는다. 업무가 실패해도 선점을 해제한다. 재시작 시 저장한 예약만 복구하고 대기열과 선점은 복구하지 않는다. 서버 간 선점은 지원하지 않는다.

### 중단 중 놓친 예약 재개

개발자가 `JobScheduler.Managed.register(정의, 재개 방식, 선택 함수, 실행 함수)`로 등록한다. 실행 함수는 회사, 인수, 대상 시각(`Instant`)을 받는다. 관리자는 기존처럼 간격과 허용 인수만 설정한다. 예를 들어 예정 시각이 1초, 2초, 3초이고 3.5초에 기동하면 다음과 같이 처리한다.

| 방식 | 실행 횟수 | 대상 시각 |
|---|---|---|
| SKIP | 0 | 한 주기 후 정규 실행 |
| FIRE_ONCE | 1 | 기동 시각 3.5초 |
| FIRE_ALL | 3 | 1초, 2초, 3초 |
| LATEST_ONLY | 1 | 마지막 예정 시각 3초 |
| MANUAL | 0 → 3 | 보류 후 같은 회사에서 `resume(company, name)`을 호출하면 1초, 2초, 3초 |
| CUSTOM | 선택한 수 | 예를 들어 두 번째 시각을 제외하면 1초, 3초 |

CUSTOM에서만 부수효과 없는 시각 선택 함수가 필요하다. 나머지는 `null`을 전달한다. CMS 웹훅은 대기 항목을 DB에서 다시 조회하므로 FIRE_ONCE로 한 번만 조회하고 기존 건수 제한을 지킨다.

내장 실행기는 다음 예정 시각부터 기동 시각까지 한 건씩 처리한다. 선점하지 못하면 한 주기 후 다시 확인한다. 업무에 넘기기 전에 다음 시각을 같은 예약 파일에 기록하므로 인계 후 중단된 회차는 다시 보내지 않는다. 기록 직후 호출 전에 중단되면 해당 회차가 빠질 수 있다. 업무 데이터의 복구는 웹훅의 만료 선점 회수처럼 업무별로 처리한다. 마지막 회차 완료 후부터 정규 주기를 계산한다. 다음 시각이 없는 이전 파일은 한 주기 후 시작한다. 기존 두 인수 등록은 재시작 시 과거 회차를 재생하지 않는다.

### 실행 실패와 항목별 재시도

내장 관리형 작업에서 후보 조회 등 회차 전체가 실패하면 콜백이 예외를 던진다. 개발자는 [JobScheduler.Definition](../../platform/transaction/src/main/java/com/nowone/cm/service/JobScheduler.java)의 다섯 번째 인수로 [JobRetry](../../platform/transaction/src/main/java/com/nowone/cm/service/JobRetry.java)를 지정할 수 있다. 기존 세 인수와 네 인수 생성자는 정규 주기만 사용한다.

예를 들어 `new JobRetry(3, 1000, 3000)`은 최초 시도 외에 세 번까지 재시도한다. 실패한 호출이 끝난 시각부터 각각 1초, 2초, 3초 후에 실행한다. 두 배씩 늘리되 상한을 넘지 않는다. 성공하거나 한도를 소진하면 다음 정규 주기로 돌아간다. 기다리는 동안 스레드나 선점을 점유하지 않는다. 재개 방식을 지정한 예약은 재시도 대상 시각, 횟수와 대기 종료 시각을 재기동 후에도 유지한다. 기존 두 인수 등록은 재시작 시 횟수를 초기화한다. 예약을 교체하면 새 주기로 시작한다.

개별 항목을 처리하는 작업은 [JobRun.process](../../platform/transaction/src/main/java/com/nowone/cm/service/JobRun.java)에 후보와 처리 함수를 넘긴다. 항목 하나의 예외가 다른 항목을 중단시키지 않는다. 성공한 항목과 실패·재예약·선점 오류가 함께 있으면 `PARTIAL`, 성공 없이 오류만 있으면 `FAILED`다. 다른 실행자가 먼저 처리한 건은 정상 제외한다. 항목 결과와 재시도 시각은 업무가 저장하며 항목 실패로 전체 회차를 다시 요청하지 않는다.

관리자 예약의 CMS 웹훅은 회차 장애에 기본 3회, 1분부터 최대 1시간까지의 지수 대기를 적용한다. 자체 트리거는 기존 고정 지연을 유지한다. 양쪽 모두 항목 재시도는 구독별 한도를 따르며, [전달 서비스](../../components/content/api/src/main/java/com/nowone/cms/service/CmsWebhookEventService.java)의 `processBatch`에서 항목 집계를 조회할 수 있다. 기존 `processDue`는 처리 건수를 반환한다. [만료 선점과 멱등 키](../../components/content/GLOSSARY.md#544-고아-delivering-회수)는 업무 저장소에서 관리한다.

### 방문자 사이트

CMS를 포함한 관리자 앱에서 `now.cms.site.company`에 활성 회사 OID를 지정하면 로그인 없이 `/site`를 열 수 있다. 회사별 스키마는 회사 서비스의 매핑을 따른다. 매핑이 전혀 없는 단일 회사 설치에서는 기본 스키마를 사용한다. 도메인이 다르면 앱을 분리해 회사 하나씩 지정한다.

| 주소 | 설정과 노출 조건 |
|---|---|
| `/site/notices`, `/site/news`, `/site/faq` | 각각 `now.cms.site.notices`, `now.cms.site.news`, `now.cms.site.faq`에 공개할 게시판 OID를 한 개씩 지정한다. 지정하지 않은 메뉴는 숨긴다. 활성 게시판에 연결한 POST만 보이며 공개 대상 밖의 게시판에도 연결된 글은 제외한다. |
| `/site/pages` | 게시판에 연결하지 않은 일반 페이지(PAGE)를 표시한다. |

각 목록 주소 뒤에 `ko` 로케일의 활성 대표 경로를 붙인다. 예를 들어 공지의 대표 경로가 `/guide`이면 `/site/notices/guide`로 공유한다. 홈은 최신 3건, 목록은 한 쪽에 12건씩 표시한다. 공개한 버전의 발행 이력이 없으면 게시일 미상으로 표시한다. 공개 중단 후 다음 요청부터 목록과 본문을 숨기므로 프록시에서도 `no-store`를 유지한다.

### 대표 주소와 사이트 메뉴

글이나 페이지 편집기에서 제목을 입력하면 한글을 유지한 주소를 제안한다. **대표 주소 경로** 아래에서 전체 주소를 확인한다. 직접 입력할 때는 `/about/team`처럼 작성한다. 같은 회사와 언어에서 이미 사용한 주소는 비활성 상태여도 다시 쓸 수 없다. 제목만 고치면 주소는 그대로다. 새 주소로 저장하는 즉시 기존 활성 주소도 같은 공개본으로 연결된다. 주소만 바꿀 때는 게시판을 유지한다. 게시판을 옮기면 주소 앞의 게시판 구간도 달라진다. 방문자가 읽을 수 있는 글은 **글 보기**로 열고 **주소 복사**로 공유한다.

**콘텐츠 경로 → 사이트 메뉴**에서 **메뉴 추가**를 누르고 이름, 공개 페이지나 게시판, 상위 메뉴를 선택한다. 새 항목은 숨김이다. **위로**와 **아래로**로 순서를 정한 뒤 **메뉴 노출**을 켜고 **메뉴 미리보기**에서 방문 순서와 링크를 확인한다. **메뉴 적용**을 눌러야 사이트가 바뀐다. 다른 담당자가 먼저 적용했다면 창을 다시 열어 최신 메뉴에서 수정한다.

상위 메뉴를 숨기면 하위 메뉴도 사라진다. 숨긴 글은 기존 주소로 계속 읽을 수 있다. 직접 접근까지 막으려면 게시를 중단한다. 관리자 메뉴 권한은 별도로 관리한다. 사이트 운영자는 경로 조회·수정과 콘텐츠·게시판 조회 권한이 필요하다. [방문 메뉴](../../components/content/starter/src/main/java/com/nowone/cms/site/SiteNavigation.java)는 회사별로 최대 200개 항목을 `now.a2ui.directory` 아래 `site-menus`에 저장한다. 처음 적용하기 전에는 기존 사이트 구성을 사용한다.

### 방문자 검색과 공유 정보

홈과 목록, 상세의 **사이트 검색**에 제목 또는 요약의 일부를 입력한다. `/site/search?q=공지&page=2`처럼 검색어와 페이지를 주소에 유지한다. 검색어는 최대 100자이며 한 번에 12건을 표시한다. 비워 두면 입력 안내가 나온다. 대소문자를 구분하지 않고 `%`나 `_`도 문자로 찾는다. 본문과 첨부 파일은 검색하지 않는다.

[공개 경로 조회](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsRouteJPAdapterRepository.java)는 현재 회사의 공개 리비전에서 제목과 요약을 가져온다. 검색 목록과 건수에는 같은 조건을 적용하고 여러 게시판에 연결된 같은 글도 대표 주소로 한 번만 센다. 다른 게시판에도 연결된 글은 모든 활성 연결이 공개 설정 안에 있어야 한다. 공지·뉴스·FAQ 순으로 첫 활성 게시판을 골라 검색 링크와 기본 공유 주소, 편집기의 주소 복사에 사용한다.

편집기의 **검색·공유 고급 설정 (SEO)**에서 제목과 설명을 비워 두면 발행할 글의 제목과 요약이 쓰인다. **정규 URL**에는 HTTP 또는 HTTPS 전체 주소를 입력한다. 비워 두면 이전 주소로 접근해도 현재 대표 주소를 안내한다. **로봇 지시** 기본값은 `index,follow`다. 이 값은 외부 검색 로봇을 위한 지시이며 사이트 내부 검색이나 열람 권한을 바꾸지 않는다.

**공유 미리보기**에서 제목·설명·주소를 확인한다. **공유용 대표 이미지 선택**은 글 설정과 같은 대표 이미지를 사용한다. 파일 공개를 허용하고 해당 리비전을 게시해야 방문자에게 이미지가 제공된다. 서버는 게시 중단과 파일 회수를 다음 요청부터 반영한다. 외부 서비스가 이미 저장한 공유 카드의 갱신 시점은 해당 서비스에 달려 있다.

### 같은 공개 주소에서 편집본과 서비스본 비교하기

관리자 **콘텐츠**와 **게시판 글**의 등록·수정 창에서 **미리보기**를 누르면 현재 제목과 본문을 방문자와 같은 서식으로 확인할 수 있다. PC(1280px), 태블릿(768px), 모바일(320px) 중 하나를 고르고 **편집으로 돌아가기**를 누른다. 미리보기 자체는 콘텐츠를 저장하거나 게시하지 않는다. 별도로 설정한 임시 저장은 그대로 동작한다.

미리보기 발급과 표시 모두 로그인 사용자·회사와 콘텐츠 등록 또는 수정 권한을 확인한다. 기존 글은 조회 권한도 필요하다. 게시판 글은 해당 게시판의 글 작성 또는 수정 권한과 연결을 확인한다. 활성 한국어 대표 경로가 있으면 기존 미리보기 토큰을 발급·검증한다. 경로를 아직 정하지 않은 글은 세션에서만 확인하고 경로를 만들지 않는다. 발급 후 60초 안에 같은 세션에서 한 번 표시할 수 있다. 여러 탭에서 동시에 요청하면 마지막 발급만 유효하다. 실패하면 입력을 유지한 채 다시 시도할 수 있다.

REQ-040에서 콘텐츠·리비전·검토 상태기계와 공개 라우팅은 유지한다. 이미 동시 제출과 검토 중 편집을 차단하며 발행 포인터를 별도로 저장한다. 편집자가 `cmsRoute.resolve(locale,path)`로 콘텐츠 OID를 확인하고 편집 권한으로 `cmsContent.get(oid)`를 호출하면 현재 초안을 읽는다. 방문자에게 제공할 본문은 같은 경로의 `resolve`가 선택한 발행 리비전이다. 아직 발행하지 않은 콘텐츠의 메타데이터를 공개하지 않는다.

과거 리비전으로 직접 포인터를 되돌리는 동작은 검토 이력과 충돌한다. 대신 콘텐츠 변경 API에 아래 동작을 추가했다. 과거 본문·요약과 SEO를 새 버전으로 복사하고 작업 포인터만 옮긴다. 다른 콘텐츠의 리비전과 화면을 연 뒤 변경된 작업 포인터는 거부한다. 다시 검토를 제출하고 다른 검토자가 한 번 승인해야 공개본이 교체된다. 재승인은 거절한다. 리비전과 검토 이력의 직접 편집은 제공하지 않는다.

```graphql
mutation Restore($content: String!, $source: String!, $currentDraft: String!) {
  cmsContent {
    restore(oid: $content, revisionOid: $source, draftRevOid: $currentDraft) {
      draftRevOid liveRevOid cntStatus
    }
  }
}
```

## CORP · 회사와 스키마

[기능](../ref/corp.md) · [저장](../ref/db-corp.md) · [구현·테스트](../ref/now-corp.md)

`DefaultCorpModelInterService`는 회사 객체, 회사별 스키마, 전체 활성 스키마 맵을 구분한다. CORP1은 캐시된 회사와 미등록 회사를 연속 조회한다. 비활성 스키마가 섞인 목록과 빈 목록도 확인한다. 캐시의 회사 정보와 현재 요청이 실제 선택한 DB 스키마를 각각 검증한다. [회사 분리](persistence.md)를 함께 본다.

## CT · 접속 클라이언트

[기능](../ref/ct.md) · [저장](../ref/db-ct.md) · [구현·테스트](../ref/now-ct.md)

`DefaultCtClientService.add`에서 등록 입력에 비밀값이 없으면 생성하고 전달한 값은 유지한다. CT1은 고정 대역으로 두 경우를 구분한다. 일반 편집, `changeSecret`, URI와 사용자 연결, 요청 클라이언트 선택은 각각 독립적으로 확인한다. 실데이터와 생성된 비밀값을 검증 기록에 보관하지 않는다.

### 시작 화면과 복귀 경로

로그인 후 비밀번호 변경이 필수이면 먼저 변경 화면으로 보낸다. 그 외에는 원래 요청한 GET 경로, 세션에 남은 복귀 경로, 현재 Client의 `START`, 시스템 기본 주소 순서로 찾는다. 원래 경로는 5분간 유효하며 한 번만 소비한다. 쿼리·본문과 변경 요청은 재전송하지 않는다. 로그인 화면으로 되돌아가는 주소와 외부 URL은 거절하고 업무 경로는 현재 화면 권한을 다시 확인한다.

로그아웃은 요청 파라미터로 보낸 주소를 무시한다. 서버에 등록된 현재 Client의 `LOGOUT`이 앱 내부 절대 경로일 때만 사용한다. 없거나 유효하지 않으면 로그인 화면을 사용한다. AJAX 호출은 이동 주소를 응답으로 받는다. 두 키는 [앱의 조립 설정](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientConfig.java)에서 해석한다.

### 같은 사용자를 여러 앱에 연결하기

REQ-088~095의 예시다. 실제 등록한 Client와 그룹·권한·메뉴 OID로 바꾼다. 대소문자가 섞인 맵 키에는 대괄호를 쓴다.

```properties
ssx.client.mappings[0].host=staff.example.test
ssx.client.mappings[0].oid=staffApp
ssx.client.rules[staffApp].companies=companyA
ssx.client.rules[staffApp].groups=editors
ssx.client.rules[staffApp].roles=reviewer
ssx.client.rules[staffApp].permissions=read
ssx.client.rules[staffApp].theme=dark
ssx.client.rules[staffApp].layout=compact
ssx.client.menu.staffApp.help=PUBLIC
ssx.client.menu.staffApp.helpChild=INHERIT
```

1. [ClientConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientConfig.java)는 도메인과 경로가 맞는 첫 매핑을 고른다. 앱을 지정했다면 서버 매핑과 같아야 한다. 매핑과 명시값이 모두 없으면 `ssx.default.client.oid`, 이어서 `client0001`을 사용한다.
2. 활성 상태·유효기간·필수 소속을 확인한다. [ClientRules](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientRules.java)의 `users` 등 같은 조건의 목록은 하나 이상, 서로 다른 조건은 모두 일치해야 한다. `condition`은 솔루션에서 등록한 `ClientRules.Condition` 빈 이름이다. 조건을 찾을 수 없으면 거절한다. `public-access=true`는 인증을 요구하는 조건이 없는 앱의 식별만 허용한다. 관리자 화면과 API의 인증은 유지한다.
3. 관리자 HTML과 세션 확인 응답에 같은 Client를 전달한다. `theme`은 `light`·`dark`, `layout`은 `expanded`·`compact` 중 하나다. 동일 앱의 개인 설정을 우선한다. [브라우저 회귀](../../tools/verification/test/company.cjs)는 두 회사를 거쳐 같은 계정으로 두 앱을 왕복한다.

관리자 API(`/adm/api/**`)는 요청마다 [현재 Client의 접근 조건을 다시 확인한다](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java). 필수 소속이 회수되면 로그인 세션이 유효해도 [본인 프로필 조회와 변경](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AdminClientAdmissionTest.java)은 업무 호출 전에 HTTP 403으로 거절한다. 다른 앱의 로그인 세션은 종료하지 않는다. 각 API의 메뉴·대상별 권한 검사는 별도로 적용한다.

그룹 조건에는 [현재 소속 판정](../../components/organization/api/src/main/java/com/nowone/hr/inter/HrGroupInterService.java)의 `hasActiveMembership`을 쓴다. 활성 그룹의 활성 대표 소속은 기간 제한이 없다. 겸직은 시작 시각부터 종료 시각 직전까지 유효하며 종료값이 없거나 0이면 계속 유효하다. HR 구현을 교체할 때 이 메서드를 구현하지 않으면 그룹 조건은 거절된다. AM 캐시 무효화용 `listGroupUser`는 예약·종료 소속도 포함하므로 진입 판정에 쓰지 않는다.

### 메뉴와 임시 검색 상태

새 메뉴는 비활성 상태에서 시작한다. 메뉴 캐시는 사용자별로 현재 세대를 보관하고 그 세대와 Client 조합으로 조회한다. 권한 변경으로 사용자의 세대가 무효화되면 다른 Client에서 받은 이전 값도 더 이상 사용하지 않는다. 메뉴 표시 여부로 API 접근을 허용하지 않는다.

활성 메뉴 중 기존 권한 필터를 통과한 후보에만 [AmMenuPolicy](../../components/authorization/api/src/main/java/com/nowone/am/inter/AmMenuPolicy.java)를 적용한다. 미지정 메뉴는 연결된 권한이 있어야 한다. 이관 전 공개 메뉴마다 `ssx.client.menu.<clientOid>.<resourceOid>=PUBLIC`을 명시한다. 기존 제한 메뉴의 권한 해시는 유지한다.

| 값 | 표시 기준 |
| --- | --- |
| PUBLIC | 허용된 앱의 공개 메뉴 |
| AUTHENTICATED | 인증된 사용자 |
| PERMISSION | 연결된 권한을 가진 사용자 |
| INHERIT | 상위의 표시 결과. 부모 누락·순환은 숨김 |
| HIDDEN | 항상 숨김 |
| CUSTOM | 솔루션의 정책 빈이 `allows`에서 허용한 경우. 구현이 없으면 숨김 |

같은 앱에서 두 메뉴가 한 주소를 가리키면 그 주소에 독립적인 화면 또는 API 자원 하나와 호출 권한을 등록한다. 단일 자원의 기존 경로는 그대로 사용한다. 여러 후보 중 실제 호출 자원이 모호하면 거부한다. [실제 DB와 호출 시험](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java)을 참고한다.

검색 결과를 다시 열 때는 `POST /adm/api/state`에 화면 이름과 직렬화한 검색 조건을 보낸다. `POST /adm/api/state/consume`에 같은 화면 이름과 반환된 참조를 보내면 한 번만 읽을 수 있다. 관리자 권한과 화면 접근, 사용자·회사·Client·로그인 세션이 모두 일치해야 한다. 기본 구현은 단일 서버에서 세션당 8개, 각 64KiB, 5분으로 제한한다. URL에는 페이지 번호만 남긴다. 화면 이름이나 세션이 바뀌면 기존 조건을 재사용하지 않는다.

## FLM · 파일·버전·첨부

[기능](../ref/flm.md) · [저장](../ref/db-flm.md) · [구현·테스트](../ref/now-flm.md)

`DefaultFlmFileInterService`는 파일과 첨부 호출을 구분한다. `DefaultFlmFileService.saveFile`은 명시한 fileOid로 기존 파일을 찾고 찾지 못하면 원본이 같은 항목을 확인한다. 기존 파일에 추가할 버전인지, 새 파일인지, 동일 폴더 이름 충돌인지 구분한다. 이름 후보는 확장자 앞에 번호를 붙인다.

FLM1은 위임과 반환값만 보장한다. 실제 파일 바이트와 메타데이터 일치, 실패 후 잔여 파일, 다른 사용자 다운로드 거절은 `FileHttpContractTest`와 `AdminFileAccessCheckerTest`에서 추가 확인한다.

## HR · 사용자·조직·소속

[기능](../ref/hr.md) · [저장](../ref/db-hr.md) · [구현·테스트](../ref/now-hr.md)

`DefaultHrUserStatusService.confirmAdmission/resign`과 일반 수정을 구분한다. `HrUserTransitionPolicyTest`는 같은 상태 유지 외 일반 수정의 허용 전환을 열거한다.

| 구분 | 허용 전환 |
|---|---|
| EMPLOYEE, CONTRACTOR | INIT→REJECT, ACTIVE↔LEAVE, ACTIVE·LEAVE·SLEEPER→OUT |
| SYSTEM | ACTIVE→OUT |
| EXTERNAL | ACTIVE·SLEEPER→OUT |

소속 등록·편집에서 대표와 일반을 구별한다. 일반 소속은 시작 시각 포함, 종료 시각 제외다. 이력 조회와 현재 사용자 집계는 결과가 다르다. HR1~HR3과 [고정 데이터](../review/checks.md)를 참고한다. 퇴사 시 예약된 미래 소속, 대표 부서 변경, 로그인 가능 여부와 이력도 점검한다.

### 한 사람의 복수 계정과 연결 해제

REQ-009·028의 `HrUserMetaService.profiles(personOid)`는 활성 `PERSON_OID` 행에서 계정 OID와 프로필 구분만 반환한다. `metaValue`는 사람 식별자, `metaName`은 프로필 구분이다. 같은 사람이 직원과 외부 협력자 계정을 보유해도 역할은 로그인한 계정별로 계산한다. HR 연결 계정은 HR 조회가 실패하면 인증하지 않는다. 독립 시스템 계정은 `hr_linked_yn=N`일 때만 계정 상태로 판단한다.

| 대상 | 삭제 요청 결과 | 복원 |
|---|---|---|
| HR 사용자 | 물리 삭제를 거부한다. 퇴직은 사용자·소속 이력을 보존하고 접속을 종료한다. | 사용자 상태 전이 규칙을 따른다. |
| 부서 등 일반 사용자 메타 | 비활성화하고 참조와 값을 보존한다. | 활성 참조를 다시 검증한다. |
| 사람과 계정의 연결 메타 | 비활성화하고 연결 값과 구분을 `[removed]`로 치환한다. 계정 FK와 계정 권한은 유지한다. 생성부터 이력에 해당 두 값을 저장하지 않는다. | 이전 연결은 재활성화하지 않는다. 필요하면 새 연결을 추가한다. |
| CMS 콘텐츠 | 논리 삭제하고 공개 경로에서 제외한다. | 휴지통에서 비공개 초안으로 복구한다. [버전 비교와 휴지통 복구](#버전-비교와-휴지통-복구)를 참고한다. |

### 회사별 프로필 수정 권한

REQ-175~177의 **환경설정 → 내 프로필**은 [현재 계정의 허용 항목](../../components/organization/api/src/main/java/com/nowone/hr/service/HrProfileService.java)을 조회한다. 본인 변경은 `/adm/api/profile`의 GET과 PUT을 쓴다. 요청에서 대상 ID를 받지 않고 로그인한 회사와 계정의 HR 정보만 변경한다. 관리자 GraphQL 수정도 [같은 정책](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrProfileService.java)을 거친다. 내부 업무의 입사·퇴사와 계정 회수는 해당 서비스의 기존 규칙을 쓴다.

| 설정 예시 | 적용 내용 |
|---|---|
| `ssx.profile.A.userName.access=SELF` | 회사 OID가 A인 경우 이름은 본인만 수정한다. 기본은 `ADMIN`이며 `BOTH`는 본인과 인사 관리자, `DENY`는 모두 거절한다. |
| `ssx.profile.A.userName.approval=true` | [HrProfileApproval](../../components/organization/api/src/main/java/com/nowone/hr/service/HrProfileApproval.java)이 회사·행위자·대상·필드·신규 값을 승인한 경우에만 저장한다. 승인 제공자가 없으면 거부한다. |
| `ssx.profile.A.userEmail.required=true` | 기존 이메일이 미인증이어도 변경하려면 새 주소를 인증해야 한다. 휴대전화는 `handPhone`을 쓴다. |

관리자가 수정하는 성·이름·중간 이름(`familyName`, `givenName`, `middleName`), 성별과 생년월일, 개인 이메일과 집 전화, 비고와 추가 문자열에도 같은 권한과 승인 설정을 적용한다. 내부 프로필 호출의 동기화 필드(`syncYn`, `syncSource`)도 검사한다. 예를 들어 `ssx.profile.A.birthDay.approval=true`로 설정하면 승인된 생년월일만 저장할 수 있다. [필드별 정책 시험](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrProfilePolicyTest.java)은 승인받은 값과 요청값이 다르거나 금지된 항목이 섞여 있으면 같은 요청의 별칭도 변경되지 않는지 확인한다.

기본적으로 이름과 인사 상태·직위·직급·직무는 관리자, 프로필 이미지와 언어는 본인, 별칭과 일반 연락처는 양쪽에서 수정할 수 있다. 본인 경로의 허용 목록은 이름·별칭·프로필 이미지·언어·업무 이메일·휴대전화로 한정한다. ID와 대표 소속은 프로필 수정으로 바꿀 수 없다. 사용자의 비밀번호는 보안 설정, 현재 탭의 시간대는 화면 환경설정에서 관리한다.

### 업무 메일과 휴대전화 변경

REQ-177을 처리하는 [DefaultHrUserService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java)는 입력의 `emailVfYn`, `phoneVfYn`을 인증 근거로 사용하지 않는다. 값이 동일하면 기존 인증을 보존한다. 기본 구성에서 새 값은 미인증으로 저장하며 이미 인증된 연락처는 직접 교체할 수 없다. 회사별 인증 수단이 있다면 [HrContactPolicy](../../components/organization/api/src/main/java/com/nowone/hr/service/HrContactPolicy.java)를 빈으로 제공한다. 요청한 회사와 사용자, 채널과 값에 일치하는 증명을 확인한다. 필수 용도에서 취소되거나 만료된 인증은 `REJECT`, 확인에 성공한 값은 `VERIFIED`, 일반 연락처는 `UNVERIFIED`를 반환한다. 인증을 사용하는 구성에서는 해당 계약을 확장한 [HrContactVerification](../../components/organization/api/src/main/java/com/nowone/hr/service/HrContactVerification.java) 빈 하나를 제공한다.

[연락처 변경 API](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminProfileController.java)는 `/adm/api/profile/contact` 아래 POST 요청으로 동작한다.

1. `start`에 채널 `EMAIL` 또는 `MOBILE`과 새 값을 전송한다. 발송 제공자가 발급한 참조와 새 값은 해당 세션에만 유지한다. 기존 HR 값은 이때 변경하지 않는다.
2. `cancel`은 미사용 요청을 폐기한다. 세션·회사·계정 불일치와 5분 만료도 교체를 차단한다. 같은 세션에서 다시 시작하면 이전 요청을 취소한다.
3. `confirm`에 인증 코드를 보내면 해당 요청을 한 번만 사용한다. 제공자는 발송량 제한과 주소 유효성, 회사·계정·채널·주소에 대응하는 일회용 증명 및 만료를 확인한다. `confirm`에 성공한 증명은 같은 트랜잭션의 `assess`에서 한 번만 소진한다. 새 인증값과 연락처는 함께 반영한다. 제공자가 없으면 인증 필수 필드를 변경할 수 없다.

회귀 테스트는 외부 발송 없이 테스트 제공자와 H2를 사용한다. 실제 발송 제공자와 승인 원장은 솔루션에서 연결한다.

## LOGIN · 계정·접속·이력

[기능](../ref/login.md) · [저장](../ref/db-login.md) · [구현·테스트](../ref/now-login.md)

`DefaultLoginUserInfoService`의 계정 변경과 `DefaultLoginInfoInterService`의 접속 행을 구분한다. LOGIN1은 같은 접속 종료 요청이 2회일 때 계정 잠금은 2회, 사용자 접속 수 감소는 최초 1회만 요구한다.

HTTP·SNS 성공 흐름은 `AbstractHttpLoginSuccessService`와 `DefaultHttpLoginSuccessService`, Spring Security 진입점은 `SecurityAuthenticationSuccessHandler`를 추적한다. INTER1은 권한 처리 실패 시 성공 이력 생성을 막는다. 세션 ID 설정 실패, 접속 정리 실패, 로그인 이력과 기존 실패 원인 유지까지 비교한다.

## SHARE · 공통 코드·설정·캐시·이력

### 공유 그룹의 이동·삭제·표시

REQ-110~115에서 저장 상태와 사용 가능 여부는 다르다. 조상을 비활성화해도 자식의 `itemStatus`는 바뀌지 않는다. 활성 검색은 조상 상태까지 반영한다. 공개 메뉴와 로그인 메뉴도 같은 Client의 조상 상태를 확인하며 커밋 직후 메뉴 캐시를 비운다. 조직 상태 전파는 기존 HR 정책을 따른다. 지연 조회는 `parentOid`, 혼합 조회는 먼저 `nodeDepth` 상한을 주고 마지막 수준에서 필요한 `fullPath` 하위만 추가한다. [H2 회귀](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java)에서 전체 목록과 대조한다.

기본 삭제는 비활성 자식도 보호한다. 대체 정책을 쓰는 업무만 `ShareGroupService.removeWithChildren`에 현재 직계 자식 OID 전체와 자식별 `ChildPlan`을 지정한다. `PROMOTE`는 한 단계 승격, `MOVE`는 지정 부모로 이동, `DELETE_LEAF`는 말단 삭제다. 누락·잘못된 목적지·비말단 삭제가 하나라도 있으면 모두 롤백한다. 일반 삭제 API에는 이 권한이 추가되지 않는다.

솔루션에서 [ShareGroupVisibility](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/service/ShareGroupVisibility.java) 빈을 등록하면 현재 사용자와 회사에 따라 노드별로 `SHOW`, `PROMOTE`, `LIMIT_PATH`, `HIDE_SUBTREE`를 선택할 수 있다. 승격은 가린 조상만 건너뛰고 경로 제한은 가린 지점 위의 경로도 제거한다. 미판정은 하위까지 숨긴다. 이 정책은 GraphQL 읽기에서 원본을 변경하지 않고 표시 경로·깊이·건수를 다시 계산한다. 제한된 보기는 허용 행을 가려낸 다음 페이지를 나누므로 대규모 트리는 별도 부하 검증이 필요하다.

### 공통 코드 여러 행 검증

REQ-124·125의 공통 코드 화면에서 **여러 행 검증**을 열고 코드 유형·코드·표시명·설명·정렬 순서 열을 탭으로 구분한 1~100행을 붙여 넣는다. `ShareCodeMutation.validateRows`는 저장하지 않고 1부터 시작하는 행·열과 필드명, 사유를 반환한다. 권한 거부와 한도 초과는 변환 전에, 처리 예외는 해당 행에서 중단한다. 실제 저장도 [같은 제약](../../components/reference/api/src/main/java/com/nowone/share/cmm/util/ShareCodeRules.java)을 적용한다. 최초 세 필드는 신규 등록 시 필수이고 각각 최대 20·200·200자, 설명은 2,000자다. 공백과 설명 삭제, 순서 초기화는 구분한다. 공통 코드의 GraphQL 수정에는 조회한 `updateTime`이 필수다. 버전이 빠지면 검증 오류, 다르면 `UPDATE_CONFLICT`로 거부한다. 최신 자료를 다시 읽어 입력과 대조한 뒤 저장한다. 신규 등록은 버전이 필요 없다. 내부 서비스의 부분 변경은 기존 호출 계약에 따라 행을 잠근 뒤 현재 값에 적용한다.

### 배치 등록의 처리 단위

REQ-076의 첫 적용 업무는 공통 코드 신규 등록이다. 서버에서 [ShareCodeBatch](../../components/reference/api/src/main/java/com/nowone/share/service/ShareCodeBatch.java)를 주입받아 `validate(rows)` 또는 `add(rows, BatchTransactions.chunk(20))`를 호출한다. 기존 화면과 단건 등록, `addAll`은 그대로 사용한다. 별도 예약이나 외부 실행기는 필요 없다.

등록과 검증 모두 로그인한 사용자의 회사와 현재 요청의 회사가 같고 스키마가 지정되어야 한다. `GQL:ShareCodeMutation.add` 권한이 없거나 다른 회사의 행이 섞여 있으면 첫 행을 처리하기 전에 거절한다. 입력은 신규 1~100행으로 제한한다. 등록자는 로그인한 사용자이고 최초 상태는 사용이다.

| [BatchTransactions](../../platform/transaction/src/main/java/com/nowone/cm/service/BatchTransactions.java) 선택 | 함께 커밋하거나 취소할 범위 |
|---|---|
| `all()` | 전체 입력 |
| `chunk(n)` | 앞에서부터 n행씩, 마지막은 남은 행 |
| `item()` | 한 행씩 |
| `group(ShareCode.DTO::getCodeType)` | 떨어진 행도 코드 유형이 같으면 함께 처리 |
| `staged()` | 메모리에 준비한 전체 입력을 읽기 전용으로 검증하고 모두 유효할 때만 한 번에 반영 |
| `custom((row, value) -> ...)` | 서버 코드가 1부터 시작하는 행 번호와 값으로 반환한 키가 같은 행 |

사전 검증은 저장 함수 없이 읽기 전용 트랜잭션에서 입력 규칙과 코드 유형·코드 중복을 검사한다. 검증 함수는 조회만 수행해야 한다. 외부 발송은 검증 함수에 포함하지 않는다. 검증 결과는 `VALID` 또는 `INVALID`이며 이후 동시 변경까지 보장하지 않는다.

반영할 때는 첫 키 등장 순서로 각 단위를 별도 트랜잭션(`REQUIRES_NEW`)에서 실행한다. 기존 등록 서비스가 유형별 순번 잠금, 저장, 이벤트 발행을 맡고 캐시는 커밋 후 갱신한다. 검증 오류가 나면 해당 행은 `INVALID`, 같은 단위의 이전 저장은 `ROLLED_BACK`, 미처리 행은 `NOT_APPLIED`로 표시하고 다음 단위를 계속한다. 커밋한 행은 `SAVED`다. 결과는 입력 순서로 반환한다. DB 오류는 진행 중인 단위를 롤백하고 예외를 전파한다. 이전 단위의 커밋은 유지되므로 호출자 트랜잭션 전체와 함께 취소해야 하는 업무에는 사용하지 않는다.

### 모듈 설정과 관리자 변경값

REQ-098~102에 따라 각 모듈의 [META-INF/now/config.json](../../components/reference/application/src/main/resources/META-INF/now/config.json)에 공개 가능한 설정만 배열로 등록한다. 시작 시 모든 클래스패스 정의를 읽고 형식 오류와 중복 키를 따로 거부한다. 소스 재생성이나 초기 DB 입력은 필요 없다.

```json
[{"key":"ssx.default.grid.page-size","owner":"ShareConfig","type":"INTEGER","defaultValue":"20","policy":"OVERRIDE","group":"grid","min":1,"max":1000}]
```

1. 키는 소문자로 시작하는 네 구간 `ssx.모듈.기능.속성`으로 고정한다. 영문 소문자·숫자·하이픈을 쓰며 전체 50자까지 허용한다. 공통 키는 `ssx.default.*`를 사용한다. 화면 그룹 이동은 키를 바꾸지 않는다. 기존 비표준 키는 기존 저장·조회 방식을 유지한다.
2. 유형은 `STRING`, `BOOLEAN` 또는 `INTEGER`다. 값은 문자열로 전달한다. `OVERRIDE`는 재정의, `MAXIMUM`은 더 낮은 상한, `MINIMUM`은 더 높은 하한, `FIXED`는 변경 불가를 뜻한다. 서버 시작값은 `owner=STARTUP`과 `policy=FIXED`로 명시한 공개 속성만 Spring 환경에서 읽는다. 비밀번호와 키는 등록하지 않는다.
3. 환경 설정 화면에서 그룹을 선택하고 등록 또는 수정 창의 **모듈 설정과 적용 출처**를 연다. `shareConfig { definitions { key owner source value defaultValue policy } }`는 등록된 공개 정의에만 접근한다. `ShareConfig` 소유 항목만 이 화면에서 변경할 수 있다. 변경 행 삭제 시 현재 버전의 기본값을 다시 쓴다.
4. Java에서는 회사 변경값까지 `ShareModelInterService.getConfig()`로 읽는다. Client 및 역할·사용자 유형에 따라 다르면 해당 소유 모듈에서 확인한 두 개의 키·값 맵을 `ShareConfigService.currentSettings(client, audience)`에 전달한다. 모듈 기본값 → 회사 → Client → 역할·유형 순서로 계산하고 사용자별 결과는 회사 공용 캐시에 넣지 않는다. 위임받은 맵은 호출하는 솔루션에서 준비하며 브라우저 입력을 그대로 넘기지 않는다.

REQ-033·099의 검증은 `ui/runtime`에서 `pnpm test test/settings.test.ts`로 실행한다. 예시 키의 DBML 저장 길이와 필수 여부, 화면 필드, 모듈의 기본값·범위를 대조한다. `ShareSetting`이 저장 가능 여부를 최종 결정한다. 그룹·로그인 설정·접속 클라이언트의 운영값은 각 업무 상세에서 해당 소유자와 DB 출처를 확인한다.

### 필드 노출과 전달 정책

REQ-032에서 [FieldGrade](../../platform/core/base/src/main/java/com/nowone/cm/constant/FieldGrade.java)는 필드 의미별 공개 범위를 정의한다. 업무 권한을 확인한 후 `display(value, reader)`로 노출 범위를 좁힌다. 로그·오류·외부 전송·AI 입력을 구성할 때는 `transfer(value, channel)`의 반환값이 null인 필드를 제외한다. 미등록 이름의 기본 등급은 INTERNAL이다. 중첩된 값은 각 필드를 따로 판정한다.

| 등급 · 표본 | 익명 / 일반 / 별도 권한 | 저장 기준 / 검색 | 이력 원문 | 외부·AI·로그·오류 원문 |
|---|---|---|---|---|
| PUBLIC · publicTitle | 공개 / 공개 / 공개 | 일반 / 일반 | 허용 | 허용 |
| INTERNAL · status | 숨김 / 허용 / 허용 | 일반 / 일반 | 허용 | 차단 |
| PERSONAL · userEmail | 숨김 / 마스킹 / 허용 | 보호 / 정규화한 동등 해시 검색 | 차단 | 차단 |
| SENSITIVE · payload | 숨김 / 숨김 / 허용 | 보호 / 차단 | 차단 | 차단 |
| SECRET · password | 숨김 / 숨김 / 숨김 | 보호 / 차단 | 차단 | 차단 |

이 표는 공통 정책이다. 실제 저장 보호는 도메인 어댑터가 수행한다. HR 연락처는 표시용 마스킹 값·암호문·검색용 해시를 나눠 저장하고 암호문과 해시를 직접 검색 조건으로 받지 않는다. 계정의 비밀번호·솔트·로그인 암호문은 관리자 GraphQL에서도 null로 응답한다. 인증 객체 문자열에는 자격 자료를 싣지 않는다. 업무 데이터를 AI나 외부 시스템에 보낼 때는 `FieldGrade.send(fields, channel, receiver)`로 허용 필드만 담은 읽기 전용 사본을 전달한다. 이력 채널은 이 함수에 넣을 수 없다. `protect(value, protector)`는 저장 보호가 필요한 값에 어댑터의 보호기를 적용하고 원문을 그대로 반환하면 실패한다. 로그인 비밀번호는 기존 단방향 저장 규칙을 유지한다.

CMS 웹훅은 이미 작성한 전송 본문을 서명하므로 직렬화 형식을 바꾸지 않는다. 등록·수정과 실제 전달 직전에 JSON 객체와 배열 안의 개인·민감·비밀 필드명을 확인한다. 제한된 필드가 있으면 전체 요청을 거절한다. 이 검사는 자유 형식 문자열 안의 개인정보를 식별하지 않으므로 본문을 구성할 때 먼저 공개 필드만 선택한다. 수신 검증은 외부 발송 없이 로컬 대역을 사용한다.

### 감사 이력 추적과 복원

REQ-025·026에서 같은 요청의 이력은 요청 ID와 순번을 기준으로 연결한다. 로그인 성공·실패 기록은 `LoginHistory`에 따로 보관한다. 기존 확장 필드가 모두 비어 있고 요청이 연결돼 있으면 `firstStr`에 요청 ID, `secondStr`에 순번을 넣는다. `ShareHistory`에서는 `requestId`·`requestSeq`를 사용한다. `histSystem`은 일반 업무 `BUSINESS`, 웹훅 등 외부 연계 `INTEGRATION`, GraphQL 접근 거절 `ACCESS`로 구분한다. 연계 이벤트는 `AbstractEvent.auditCategory()`를 재정의한다. 접근 거부 감사는 `now.audit.access-denial.enabled=true`로 켠다. 감사 저장소 장애 시에도 판정은 거절로 유지한다.

REQ-030에서 변경 이력 상세는 `shareHistory { changes(oid: "이력OID") { previousVersion version fields } }`로 변경된 필드명을 조회한다. 최초 버전은 이전 번호가 없다. 직접 생성·수정·삭제 요청은 거절한다. `rollback`은 현재 최신 HR 사용자 수정 이력이면서 원문 체크섬·대상·버전이 맞고 이전 스냅샷이 존재하는 경우에 허용한다. 새 이력의 `rollbackOid`가 기존 기록을 가리킨다. 실제 업무 데이터 반영은 커밋 이후 이벤트로 수행하므로 이력 추가와 업무 반영을 별도로 확인한다.

### 변경 이력의 내용과 감사 저장 실패

REQ-031의 [공통 이력 기록기](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultEventHistoryService.java)는 대상 유형별로 `now.history.HrUser.level`처럼 지정한다. 기본 `SNAPSHOT`은 전후 상태, `HYBRID`는 스냅샷과 변경 필드 수, `DIFF`는 바뀐 필드의 전후 값, `SUMMARY`는 요약을 남긴다. `NONE`은 기록하지 않는다. [제한 필터](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/HistoryPayload.java)는 설정값, 비밀번호, 비밀 키와 토큰 등 지정한 이름을 중첩 객체와 배열에서도 제외한다. 필터링한 이력과 요약·차이 이력은 복원 불가로 표시하며 원본 스냅샷 없는 복원은 거절한다. 별도 저장기를 쓰는 소속 이력에는 이 설정이 적용되지 않는다.

REQ-026의 [설정 변경 감사](../../components/reference/application/src/main/java/com/nowone/share/service/event/ShareConfigAudit.java)는 `now.audit.share-config.delivery`로 선택한다. 기존 캐시 통지만 쓰는 구성은 기본값 `OFF`를 유지한다. 감사를 켜면 `now.history.ShareConfig.level`을 `NONE`으로 둘 수 없다.

| 값 | DB 감사 저장에 실패한 경우 |
|---|---|
| MANDATORY | 원본 설정 변경과 같은 트랜잭션에서 취소한다. |
| IMPORTANT | 커밋 후 별도 트랜잭션에서 기록한다. 실패하면 `now.audit.share-config.fallback-directory`로 지정한 전용 쓰기 가능 폴더에 요청·회사·대상 식별자와 사건 유형, 시각만 JSON 파일로 남긴다. 폴더 접근을 운영자에게만 허용한다. 대체 저장조차 실패하면 오류를 기록한다. |
| NORMAL | 커밋 후 매번 별도 트랜잭션을 사용해 최대 세 번 시도한다. |
| OPTIONAL | 커밋 후 한 번 시도하고 실패 시 설정 원문과 예외 메시지를 제외한 경고를 남긴다. |

[기능](../ref/share.md) · [저장](../ref/db-share.md) · [구현·테스트](../ref/now-share.md)

`DefaultShareModelInterService`의 코드·설정 조회는 여러 업무에서 사용한다. 저장형 캐시는 해시와 실제 키를 함께 대조하고, 유일 인덱스와 그룹 갱신을 구분한다. SHARE1은 삭제 대상 외 행을 보존한다. 만료 없음, 경계 시각, 정리 중 갱신, 그룹 변경은 `ShareCacheTtlContractTest`와 `ShareCacheKeyContractTest`에서 확인한다. 이력 변경은 생산자의 커밋·롤백과 조회 소비자를 같이 점검한다.

### 분할 실행과 재개

실행 앱이 `now-cm-batch`를 선택하고 `ShareCodeBatch.start(rows, new ChunkBatch(2, 1, JobRetry.NONE))`가 반환한 실행 객체를 보관한다. `advance(1)`은 다음 두 행을 한 트랜잭션에서 처리한다. 호출마다 회사·스키마·등록자와 등록 권한을 재확인한다. 처리율은 결과가 확정된 묶음의 행 수 기준이며 실제 저장 건수는 `saved()`로 구분한다. 입력 오류로 롤백한 묶음은 처리 결과에 남는다.

예약할 때는 회사별 실행 객체를 등록한 BATCH 콜백에서 같은 업무 문맥으로 호출한다. 재시도는 예외가 난 묶음에만 적용하며 외부 부수효과가 멱등한 업무에서만 켠다. 독립적인 묶음에 한해 동시 처리 수를 2~32로 설정한다. 같은 실행 객체의 호출은 직렬화하고 병렬 완료 순서와 무관하게 결과는 입력 순서로 돌려준다. 체크포인트는 실행 객체에 있으므로 프로세스 종료 후에는 유지되지 않는다.

### 대량 입력의 대상과 쓰기 방식

`BulkWrite.apply`에 업무별 식별 함수를 넘긴다. 같은 대상이면 입력 경로가 달라도 동일한 키를 반환한다. 미식별 또는 입력 내 중복이 있으면 요청 전체를 저장하지 않는다. 저장과 수정은 하나의 독립 트랜잭션을 사용한다.

`ShareCodeBatch.write`는 현재 회사에서 OID 또는 공백을 정리한 유형·코드 쌍을 사용한다. OID와 함께 지정한 키는 원본과 일치해야 한다. 조회 권한에 더해 INSERT와 INSERT_IGNORE는 등록, UPDATE는 수정, UPSERT와 VALIDATE_ONLY는 두 권한을 모두 확인한다. 기존 행 수정에는 조회한 updateTime이 필요하다.

| 방식 | 신규 | 기존 |
|---|---|---|
| INSERT | 등록 | 거절 |
| UPDATE | 거절 | 수정 |
| UPSERT | 등록 | 수정 |
| INSERT_IGNORE | 등록 | 유지 |
| VALIDATE_ONLY | 등록 가능 여부 검사 | 수정 가능 여부 검사 |

검증 전용은 저장과 이벤트 발행을 호출하지 않는다. 원본이 없는 OID나 삭제된 대상의 버전이 들어오면 새 행으로 바꾸지 않는다.

### 논리 파일 다운로드

파일 관리 권한과 폴더 소유권을 링크를 열 때마다 확인한다. 논리 파일이 `F`이면 최신본은 `GET /api/files/download/F`, 고정본은 `GET /api/files/download/F/version/2`, 시점본은 `GET /api/files/download/F/at/1800000000000`으로 받는다. 시각은 등록 시각 기준 epoch 밀리초다. 같은 시각이면 버전 번호가 큰 쪽을 선택한다. 시점 이전에 등록된 항목이 없거나 지정한 항목이 비활성이면 다른 버전으로 대체하지 않는다. 같은 해시의 재등록은 기존과 같이 메타데이터만 갱신한다.

### 회사별 알림 양식

`notice-jdbc`의 [설치 SQL](../../components/notice/persistence-jdbc/src/main/resources/db/notice/notice.sql)에서 기존 DB에는 `now_notice_template`만 추가한다. 앱에서 [NoticeTemplates](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeTemplates.java)의 Defaults 빈으로 이벤트·언어·채널별 모듈 양식을 등록한다. 같은 키의 솔루션 양식은 solution을 true로 둔다. 회사에 저장된 마지막 버전, 솔루션, 모듈 순으로 선택한다. 언어와 채널은 정확히 일치해야 한다.

- 앱이 로그인과 MANAGE·TEST·SEND 권한을 판정하는 Access 빈을 제공한다. 빈이 없거나 요청 회사와 바인딩한 회사가 다르면 거절한다.
- 제목과 본문의 `{name}` 같은 변수 집합은 모듈이 정한다. 발송에는 동일한 이름의 값을 전부 전달한다. 값 안의 변수는 다시 해석하지 않는다.
- save와 restore는 기존 이력을 유지하며 새 버전 번호를 반환한다. 0을 복원하면 현재 기본 양식을 복사한다. 동시 저장으로 버전이 중복되면 실패한 요청에서 다시 확인한다.
- test는 자격이 있는 한 명에게만 보낸다. send는 이벤트·언어·채널과 발송 ID를 조합한 키로 내부 알림함에 적재한다. 채널은 문구 선택에 사용하며 외부 문자·메일 전송망은 포함하지 않는다. 직접 메시지는 기존 NoticeCenter.enqueue를 사용한다.
