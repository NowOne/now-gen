---
type: Report
title: "AI가 CMS 업무 규칙을 수정하기 쉬운 구조"
description: "발행, 공개 조회, 편집 저장의 변경 지점과 회귀 검사를 대조하고 개선 순서를 정한다."
tags: [CMS, 구조, 리팩토링]
---
# AI가 CMS 업무 규칙을 수정하기 쉬운 구조

2027-01-01 · local/devel · `a66afe0` · [요구사항](../requirements/cms-v110.md) · [도메인 계약](../../components/content/GLOSSARY.md) · [모듈과 소비자](../ref/now-cms.md)

**첫 작업은 예약 승인과 실제 공개를 구분하는 규칙을 한 곳에서 판단하도록 만드는 것이다.** 승인 시점에 공개본을 바꿔도 되는지 알아내려면 현재 검토 처리와 예약 실행 양쪽을 읽어야 한다. 이 판단을 먼저 분리하면 폴더를 옮기거나 외부 계약을 바꾸지 않고도 AI가 한 규칙을 수정하고 검증할 범위를 줄일 수 있다.

| 순서 | 대표 변경 요청 | 지금 함께 이해할 내용 | 개선 후 AI가 먼저 찾을 곳 |
|---|---|---|---|
| 1 | 승인한 예약의 공개 시점을 바꾼다 | 검토 결과, 예약 상태, 워커 실행, 발행 이력 | 승인·예약 전이 판단과 그 사례별 테스트 |
| 2 | 게시 중단 글의 노출 조건을 바꾼다 | 단건 판정과 목록·검색 쿼리, 사이트별 제외 조건 | 모든 공개 경로에 같은 입력을 넣는 공개 규칙 테스트 |
| 3 | 편집기에서 저장과 함께 처리할 항목을 바꾼다 | GraphQL 권한, 저장 순서, 파일·분류·경로 연결, 실패 시 취소 범위 | 편집 저장 명령과 트랜잭션 테스트 |

## 1단계 · 평가 기준

평가 단위는 업무 규칙을 한 가지 바꾸는 요청이다. AI에게 요구 번호와 동일한 시작 자료를 주고 아래 질문에 답할 수 있는지 본다. 여러 경로에 걸쳐 잘못된 공개나 데이터 손실을 일으킬 수 있는 판단을 우선한다. 같은 위험이라면 기존 검사로 전후를 비교할 수 있고 다른 개선의 전제가 되는 쪽을 먼저 다룬다.

| 기준 | 코드에서 확인할 근거 | 개선 판정 |
|---|---|---|
| 탐색 | 요구에서 최초 판단 메서드와 실패를 재현할 테스트까지 읽은 파일 | 업무 용어로 구현과 테스트를 함께 찾고 무관한 계층을 덜 읽는다. |
| 규칙의 소유 위치 | 동일한 사실을 판정하거나 상태로 기록하는 지점 | 정책 변경을 한 곳에서 설명할 수 있다. 별도 조회 구현이 필요하면 같은 기대값으로 대조한다. |
| 호출자가 알아야 할 내용 | 인자 외에 호출 순서, 선행 상태, 잠금, 실패 처리 중 무엇을 알아야 하는가 | 호출자는 업무 의도를 전달하고 구현이 순서와 일관성을 보장한다. |
| 변경 영향 | 직접 소비자, 저장 결과, 공개 응답, 이벤트와 권한 | 영향받는 경로를 수정 전에 열거할 수 있고 내부 변경으로 외부 계약이 바뀌지 않는다. |
| 독립 검증 | 정상·거부·경합·실패 후 결과를 관찰하는 최소 시험 | 규칙 오류를 가까운 테스트에서 재현하며 실제 저장과 소비자 검사도 유지한다. |

[공식 설계 원칙](../design/architecture.md#design-principles)에 따라 기존 5개 Gradle 모듈과 호출 인터페이스를 유지하는 범위에서 평가했다. 클래스 길이, 파일 수, 패키지 모양은 단독으로 우선순위를 결정하지 않는다.

## 2단계 · 현재 소스 진단

[과거 검토](review-cms-share.md)의 CMS 147개는 당시 기록이다. 이번 기준 커밋에서 Git이 추적하는 `components/content/*/src/{main,test}/java`의 Java 파일은 운영 208개, 테스트 74개다. api 58/9, application 49/37, graphql 53/14, persistence-jpa 41/13, starter 7/1이다. 아래는 그중 대표 업무 흐름과 관리자 앱의 직접 검사까지 추적한 정적 분석이다. 표의 경로는 실제 읽기·수정 시간이나 전체 파일별 감사 결과를 뜻하지 않는다.

### 1. 승인과 발행 시점의 판단을 모은다

**REQ-040.6, .11, .14** · 승인된 예약을 편집한 뒤 워커가 실행되는 경우를 기준으로 본다.

| 시점 | 현재 책임과 의존성 | 변경할 때 놓치기 쉬운 결과 |
|---|---|---|
| 검토 | [review](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java#L814)가 예약 유무에 따라 예약 승인·취소 또는 즉시 공개와 이력 추가를 선택한다. | 예약 승인 뒤 콘텐츠가 초안 상태여도 승인받은 버전은 따로 남는다. |
| 예약 실행 | [claimDue와 complete](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentPubEventService.java#L198)가 선점, 실행 시각, 상태, 리비전 귀속을 검사하고 발행 이력을 갱신한다. | 게시글과 공식 문서의 실행 자격이 다르다. 가장 최근 초안을 대신 공개하면 안 된다. |
| 공개본 변경 | 두 경로 모두 [publishRevision](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java#L446)을 호출한다. 즉시 발행은 이력을 추가하고 예약 실행은 선점한 이력을 갱신한다. | 포인터 변경만 공통화해도 이력의 중복·누락 가능성은 남는다. |
| 취소와 복원 | [예약 취소](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentPubEventService.java#L356)는 콘텐츠 상태도 변경한다. [휴지통 처리](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java#L576)와 [버전 복원](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java#L1004)도 예약을 닫는다. | 취소 뒤 늦게 도착한 승인이나 재시도가 이전 예약을 되살릴 수 있는지 확인해야 한다. |

**첫 변경 범위**는 검토 결과와 예약 실행 가능 여부다. 기존 `CmsContentGuard`와 `CmsPubEventGuard`의 판단을 먼저 대조한다. 콘텐츠 종류, 검토 결과, 예약 상태·시각, 대상 버전을 입력으로 받아 대기·승인 기록·공개·거부 중 허용되는 결과와 대상 버전을 결정하게 한다. 이미 있는 전이표와 검사를 재사용한다. 호출자가 상태 조합을 다시 해석할 필요가 없어야 한다.

DB에서 최신 상태를 잠그고 읽는 순서, 선점과 실패 복구의 트랜잭션 구분, 이력 추가와 갱신의 차이는 유지한다. 시범 변경에서는 워커 구조나 GraphQL 스키마까지 옮기지 않는다. [게시판 작성](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentBoardService.java#L273)과 편집기의 즉시 발행도 직접 소비자로 확인한다.

**완료 판단**은 [워커 통합 시험](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsPubEventWorkerIntegrationTest.java#L188)의 사례를 판단 단위에서도 재현하는 것이다. 승인 전과 시각 전에는 기존 공개본 유지, 승인한 A 이후 초안 B를 저장해도 도래 시 A만 공개, 취소 후 지연 승인 시 미공개, 두 워커 경합 시 한 번만 발행을 확인한다. 경합과 재시작은 실제 통합 시험에 남긴다.

### 2. 단건과 일괄 조회의 공개 조건을 같은 입력으로 검증한다

**REQ-040.7, .10, .14, .15** · 게시 중단 이력이 있고 공개 포인터가 남은 글을 기준으로 본다.

- [getLiveContent](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java#L373)는 활성 상태, 보관 여부, 최신 발행 이력, 버전 귀속을 검사하고 응답에서 초안 식별자를 제거한다.
- [사이트 컨트롤러](../../components/content/starter/src/main/java/com/nowone/cms/site/CmsSiteController.java#L123)는 상세·목록에 `site`, 검색에 `search`를 쓴다. [경로 구현](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsRouteService.java#L167)은 이미 본문이 포함된 행을 그대로 사용한다. 단건 메서드만 바꾸면 모든 방문자 응답이 바뀐다고 가정할 수 없다.
- [JPA 조회](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsRouteJPAdapterRepository.java#L308)는 목록과 검색이 이미 `LIVE_CONTENT`와 사내 게시판 제외 조건을 공유한다. 사이트 소속·주소·검색어는 별도의 노출 조건이다.

**개선 방향**은 공개 가능 여부와 사이트별 선택 조건을 구분한 테스트 데이터 표를 한 곳에 두는 것이다. 동일한 글과 버전 이력을 넣고 단건, 사이트 상세, 목록, 검색의 공개 여부와 반환 버전을 비교한다. 검색어와 소속 조건은 고정한다. 사내 전용 글은 방문자 경로에서 제외하고 편집자 미리보기는 별도 권한 계약으로 검사한다.

| 공통 입력 | 방문자 상세·목록·검색의 기대 결과 |
|---|---|
| 공개 A, 미승인 초안 B | A의 제목·요약·본문만 보인다. A의 빈 요약을 B로 채우지 않는다. |
| A 중단, 포인터 잔존 | 세 경로 모두 A를 노출하지 않는다. |
| 같은 A를 다시 발행 | 최신 발행 이력에 따라 A가 다시 보인다. |

[경로 검색 시험](../../components/content/persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsRouteSearchTest.java)과 [공개 경로 인수 시험](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsPolicyAcceptanceTest.java)에서 이미 다루는 사례를 재사용한다. 단건과 쿼리 중 한쪽만 변경해 기대값이 어긋나면 검사가 실패해야 한다. 일괄 조회를 유지하고 [동시 조회 측정 조건](../../aiworks/report/2027-01/github-nowone-now-gen-21.md)에서 응답 시간과 결과 누락을 다시 비교한다.

### 3. 편집 저장 순서를 GraphQL 밖에서 검증할 수 있게 한다

**REQ-040.3, .4, .9** · 파일과 분류를 포함한 글을 저장하다 마지막 경로 등록이 실패하는 경우를 기준으로 본다.

[compose](../../components/content/graphql/src/main/java/com/nowone/cms/graphql/service/impl/DefaultCmsWritingService.java#L188)는 GraphQL 권한과 입력을 확인한 뒤 글 저장, 임시 파일 확정, 미디어 연결, 게시판·분류 변경, 대표 경로 생성, 검토 요청 또는 즉시 발행까지 한 트랜잭션에서 조정한다. [직원 글 저장](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsStaffPosts.java#L174)은 별도의 작성 권한과 게시판 제약을 적용한다.

GraphQL에는 인증한 사용자와 허용된 작업의 확인, 입력 변환을 남긴다. 기존 `compose`의 저장 순서와 실패 처리를 application의 편집 저장 명령으로 옮긴다. 우선 기존 GraphQL 호출 하나로 검증하고 직원 글의 독립 규칙을 유지한다. 파일 저장소와 DB의 실패 복구 방식은 구분한다.

[편집 통합 시험](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsEditorialIntegrationTest.java#L51)은 일괄 등록 실패 시 전체 취소와 단계별 연결 실패 시 기존 저장 보존을 구분한다. 이 시험은 분류·게시판 메서드를 직접 호출한다. **추가할 검사**는 편집 명령 자체에 경로 충돌을 주고 글·리비전·연결·발행 이력에 부분 저장이 없는지 확인하는 것이다. [파일 복구 시험](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsFileRecoveryTest.java)과 [미디어 편집 시나리오](../../tools/verification/test/cms-media.cjs)로 파일 귀속과 공개 범위도 대조한다.

### 유지할 구조와 보류 범위

[직원 게시판 권한](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsStaffAccess.java#L128)은 글·댓글·파일이 `rights`, `requireCreate`, `requireOwner`를 재사용한다. 호출자는 부서와 메뉴 권한을 조합하는 세부 절차를 반복하지 않는다. 첫 개선의 참고 사례다. 직원 권한 재설계, 전체 패키지 일괄 이동, 신규 Gradle 모듈 분리, 일괄 이름 변경은 이번 우선순위에서 제외한다. 별도 장애 근거가 없는 웹훅·분류 내부 정리도 보류한다.

## 다음 시범 작업의 전후 비교

첫 과제는 **예약 승인 후 작성한 새 초안이 예약 공개 대상에 섞이지 않도록 보장하는 규칙을 찾아 검증하는 것**이다. 기존 동작을 먼저 확인하고 같은 요구에 대해 변경 전후 각각 새 세션에서 동일 모델·시작 자료·빌드 캐시 조건으로 수행한다.

1. 요구와 테스트만 지정하고 첫 판단 위치를 찾을 때까지 읽은 운영 파일과 시간을 기록한다.
2. 두 버전 모두 격리한 실험 환경에서 예약 실행 시 승인본 A 대신 현재 초안 B를 선택하는 오류를 주입한다. 같은 요구와 실패 사례로 수정을 시작해 수정한 운영 파일, 함께 수정해야 한 판정 위치, 실패를 잡은 시험, 재작업 횟수를 기록한다. 실험 변경은 제품에 반영하지 않는다.
3. 원래 규칙에서 동일한 통합·소비자 검사를 통과해야 비교 대상으로 인정한다. 탐색부터 검증까지 총시간과 읽은 파일 수가 줄고 다른 호출자의 수정이 늘지 않았을 때 다음 영역으로 확대한다.

이번 문서는 기준 수립과 정적 진단까지 다룬다. 실제 코드 변경, 시험 실행, [개발 효율 측정](analysis.md#efficiency)은 후속 작업이다.
