---
type: Report
title: "콘텐츠 147개와 공유 107개 검토"
description: "콘텐츠와 공유 모듈의 계층별 호출 계약 및 입력, 저장, 캐시와 이벤트의 검토 근거를 정리한다."
tags: [콘텐츠, 공유, 검토]
---
# 콘텐츠 147개와 공유 107개 검토

[전체 결과](review.md) · [콘텐츠 모듈](../ref/now-cms.md) · [공유 모듈](../ref/now-share.md) · [중복 판단](duplicates.md)

| 확인한 부분 | 콘텐츠 | 공유 | 비교한 계약 |
|---|---:|---:|---|
| 공통 모델·유틸 | 19 | 11 | 입력과 DTO 필드, 이벤트, 상태·경로·캐시 키 |
| GraphQL 컨트롤러 | 17 | 18 | 조회·변경 게이트와 인자, 로그인 사용자, 서버 소유 값 |
| GraphQL 계약·구현 | 13 + 13 | 9 + 9 | 일반 위임, 복합 명령 분기, UUID와 바이트 ID 변환 |
| 연동 계약·구현 | 3 + 3 | 6 + 7 | 다른 업무가 볼 수 있는 리비전·미디어·라우팅, 캐시·키·이력 서비스 |
| 서비스 계약·구현 | 15 + 25 | 9 + 12 | 권한과 상태 전이, 트랜잭션·이벤트 순서, 빈 결과 |
| 저장소 계약·JPA | 13 + 26 | 9 + 17 | 필드 매핑, 활성 조건, 고유성, 행 잠금과 갱신 범위 |

## 발행 전후에 바뀌면 안 되는 값

```mermaid
flowchart LR
  Input[인증된 회사와 사용자] --> Save[저장 명령]
  Save --> Draft[초안 리비전 추가]
  Draft --> Review[검토 요청]
  Review -->|반려와 의견| Draft
  Review -->|승인| Live[발행 포인터 변경]
  Live --> Route[활성 경로 해석]
  Route --> Read[발행본 제목 · 요약 · 본문]
  Draft -->|작업 중| Editor[편집기]
```

- [콘텐츠 입력](../../components/content/graphql/src/main/java/com/nowone/cms/graphql/controller/CmsContentGraphQlInput.java)은 로그인 회사와 요청 회사가 일치해야 한다. 감사 시각과 발행 포인터를 직접 받지 않는다. 분류에 콘텐츠를 넣어 추가할 때도 같은 저장 명령을 쓴다.
- [콘텐츠 서비스](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java)는 수정 전 행 잠금과 초안 번호를 확인한다. 편집은 발행 포인터를 바꾸지 않는다. 검토는 본인 승인·반려 제한과 반려 사유를 적용한다. 게시판 POST 전용 즉시 발행은 별도 예외다. 검토·리비전 서비스에 직접 쓰는 경로는 차단한다.
- [공개 조회 회귀](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentServiceTest.java)에서 초안과 발행본의 제목을 다르게 두고 발행본 요약을 비웠다. 초안 제목·요약이 노출되던 경로를 수정했다. 발행 포인터가 없는 콘텐츠는 기존 메타 정보 반환 계약을 유지한다. [경로 해석](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsRouteService.java)은 언어 일치, 대표 경로, 최초 활성 경로 순으로 선택한다.
- 게시판 삭제는 잠근 콘텐츠와 이미 확인한 매핑을 사용해 선택한 연결만 비활성화한다. [실제 H2 매핑 검사](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentBoardServiceTest.java)에서는 같은 글의 다른 게시판 연결을 남긴다. 게시판·분류·미디어의 필수 값과 정렬은 [공통 검사](../../components/content/application/src/main/java/com/nowone/cms/service/util/CmsMappingGuard.java)에 두었다. 게시판 깊이 8, 분류 깊이 16, 대표 이미지 귀속은 각각 유지한다.
- 장면 작성과 실행의 검증 강도가 다르다. 실행 시 자산·동작·창 참조가 실제 선언과 일치해야 한다. 미리보기는 경로와 언어, 토큰 유효기간, 경로가 가리키는 콘텐츠를 확인한다. 미디어 소유권 확인은 검증기 공급 여부에 달려 있어 솔루션 조립 시 확인한다.

## 예약·전달과 실패 시점

예약 발행은 콘텐츠와 리비전 귀속을 확인한 뒤 선점한 건을 처리한다. [전달 처리](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsWebhookEventService.java)는 대기·전달 중 상태를 IN 조건으로 합쳤다. 대상·유형·본문·활성 여부가 같은 행을 최대 한 건만 읽는다. null 본문은 별도 NULL 조건을 유지한다. 이 조회는 동시 등록의 유일성을 보장하지 않는다.

[전달 통합 테스트](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsWebhookDeliveryIntegrationTest.java)는 동시 선점, 이미 전달 중인 같은 요청, 실패 후 예약, 부분 실패를 확인한다. 외부 HTTP 호출은 모의 구현이다. 미리보기 원문 토큰과 웹훅 비밀값은 DTO 문자열에서 제외하고 실제 전달값은 유지한다.

## 캐시·이력과 잠금

- [공유 모델](../../components/reference/application/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java)은 회사별 캐시 키를 사용한다. 쓰기 트랜잭션에서는 새 값을 캐시에 넣지 않는다. 공통 IP 조회가 null이면 빈 목록을 보관해 두 번째 조회가 저장소를 다시 읽지 않는다. [회귀 테스트](../../components/reference/application/src/test/java/com/nowone/share/inter/impl/ShareModelCacheReloadTest.java)에서 호출 횟수도 검증한다.
- 코드 유형 변경 시 이전·새 유형, 공통 IP에서 다른 대상으로 이동할 때 이전 유형까지 커밋 뒤 무효화한다. 그룹 경로 이동과 일반 갱신은 다른 진입점이다. DB 캐시의 일회성 소비와 영속 캐시의 역직렬화 실패를 구분한다.
- [공유 이력](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java)은 원본 잠금 뒤 작업 유형·체크섬·버전 충돌을 확인한다. 전후 스냅샷을 교체한 행을 추가한 다음 이벤트를 발행한다. [이력 복원 테스트](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareHistoryRollbackIntegrationTest.java)와 동시 채번 테스트를 함께 실행한다.
- [트랜잭션 잠금](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareTransactionLock.java)은 JVM 내부에서 유형과 테넌트를 구분한다. 여러 서버의 동시 실행은 실제 DB의 제약과 잠금으로 별도 검증해야 한다. 서버 키는 생성 시 비활성 상태이고 사용 중인 키의 만료를 금지한다. 개인키 필드는 DTO와 입력 객체의 문자열에서 제외했다.
