# CMS DTO 정리 단계 2 완료보고서

## 1. 작업·승인 상태

- Issue: [github:NowOne/now-msa#90](https://github.com/NowOne/now-msa/issues/90), 담당 `NowOne`.
- 마일스톤: `V1.0.0` / `m100`, 브랜치: `local/task90`, 작성일: 2026-10-28 KST.
- 기준: 구현계획 v1의 단계 2. 단계 1 보고 및 단계 2 수정·검증·보고·범위 커밋 요청에 대한 사용자 **“승인”**을 확인했다. 확인 시각 2026-10-28T16:24:22+09:00.
- 단계 2 완료 검토 및 단계 3 진입은 별도 승인 대기다. 최종 승인·통합·push·Issue 종료는 포함하지 않는다.

## 2. Skill Router 결과

- 분류: `STAGE_N`/2, `REFACTOR`, 위험도 `HIGH`.
- 적용: Hyper-Waterfall(단계/승인), Skill Router(승인 범위·위험 확인), codebase-design(역할별 정적 중첩 타입), verification-planning(변경 전 계약 테스트 재사용 및 업무 회귀), git(범위별 커밋), Graphify(갱신).
- 필수 확인: 공개 Java 타입·외부 GraphQL 계약 구분, 생성 태스크 배제, 컴파일·계약/업무 테스트, 사용자 변경 보호.
- 자체 코드·아키텍처 검토를 수행했다. 별도 code-review Skill/서브에이전트 리뷰는 미실행이다. TDD 신규 실패를 임의로 만들지 않고 단계 1 기준 테스트를 타입 참조만 바꾸어 재실행했다.

## 3. 변경 내용 및 영향 범위

| 기존 | 변경 |
| --- | --- |
| `CmsContentReviewRequest` | `CmsContentReview.ActionRequest` |
| `CmsRouteResolveResult` | `CmsRoute.ResolveResult` |
| `CmsWebhookDeliveryRequest` | `CmsWebhook.DeliveryRequest` |
| `CmsWebhookDeliveryResult` | `CmsWebhook.DeliveryResult` |

- 세 도메인 DTO 파일 안에 `public static class`를 추가하고 기존 네 최상위 파일을 제거했다.
- 리뷰 요청의 기존 중첩 `Request/Response` 래퍼는 단계 1 및 이번 단계의 저장소 사용처 재점검에서 소비 증거가 없어 승인된 조건부 제거 방안을 적용했다. 기존 `CmsContentReview.Request/Response`와 통합하지 않았다.
- 필드 타입·순서·serialVersionUID를 이전 커밋과 비교해 보존을 확인했다. 기존 Lombok Getter/Setter 여부·생성자·빌더·toBuilder 및 `isResolved()` 동작을 유지했다.
- service/기본 구현, inter/기본 구현, GraphQL service/기본 구현/controller, HTTP 전달 구현 및 관련 테스트를 전환했다.
- 변경된 Java 파일은 삭제 4개 포함 **28개**다. 세 도메인 파일 외 21개 수정 파일은 import·타입명·끝 줄 정리 이외 로직 변경이 없음을 비교 확인했다.
- 외부 SDL의 `CmsContentReviewRequest`, `CmsRouteResolveResult`와 UI GraphQL 문자열은 유지했다. 단계 1의 리뷰 SDL 테스트는 Java DTO를 직접 참조하지 않아 수정 없이 재사용했다.
- DBML·Entity·Gradle·UI·업무 동작은 변경하지 않았다. 현행 도메인 문서 정리는 승인 대기 중인 단계 3 범위다.

## 4. 실행한 검증

아래 명령에 `--dry-run`을 추가해 먼저 확인했다. 종료 코드 0이며 minify/spotless/GenTest/now-cm-gen 실행 태스크가 없었다. UI 번들 생성 방지를 위해 단계 1과 같은 minify 5태스크 제외를 유지했다.

```bash
./gradlew \
  :now-cms:now-cms-cmm:test \
    --tests com.nowone.cms.cmm.dto.CmsOperationDtoContractTest \
  :now-mvc-server:now-admin-mvc-server:test \
    --tests com.nowone.cms.graphql.CmsContentReviewSchemaContractTest \
    --tests com.nowone.cms.graphql.CmsRouteSchemaContractTest \
  :now-cms:now-cms-graphql-service-default-controller:test \
    --tests com.nowone.cms.graphql.controller.CmsContentReviewGqlControllerTest \
    --tests com.nowone.cms.graphql.controller.CmsRouteGqlControllerTest \
  :now-cms:now-cms-service-default:test \
    --tests com.nowone.cms.service.impl.DefaultCmsContentWorkflowTest \
    --tests com.nowone.cms.service.impl.DefaultCmsRouteServiceTest \
    --tests com.nowone.cms.service.impl.DefaultCmsWebhookEventServiceTest \
  :now-cms:now-cms-inter-default:test \
    --tests com.nowone.cms.inter.impl.DefaultCmsContentInterServiceTest \
  :now-cms:now-cms-webmvc-server:test \
    --tests com.nowone.web.mvc.spring.webhook.HttpWebhookDelivererTest \
  :now-cms:now-cms-graphql-service-default:compileJava \
  -x :now-cm:now-cm-webui:minifyJS \
  -x :now-cm:now-cm-webui:minifyJsBase \
  -x :now-cm:now-cm-webui:minifyJsInfos \
  -x :now-cm:now-cm-webui:minifyJsLocales \
  -x :now-cm:now-cm-webui:minifyJsUI
```

최종 명령 종료 코드 **0**, `BUILD SUCCESSFUL`。각 모듈 XML 테스트 결과에서 실패·오류·skip 0을 확인했다.

| 테스트 | 실행 수 |
| --- | ---: |
| DTO 계약 | 5 |
| 실제 SDL 리뷰/라우트 계약 | 5 + 3 |
| 기존 리뷰/라우트 controller | 3 + 7 |
| 콘텐츠 Workflow | 19 |
| 라우트 서비스 | 34 |
| 웹훅 이벤트 서비스 | 30 |
| 콘텐츠 InterService | 27 |
| HTTP 웹훅 전달 | 11 |
| **합계** | **144** |

- 대상 모듈의 main/test 컴파일과 GraphQL default 구현 컴파일을 포함한다.
- 실제 SDL에서 기존 외부 이름 및 새 Java 입력/결과 클래스의 바인딩·필드 선택이 동작했다.
- 이전 Java 타입 검색 결과는 관리자 계약 테스트의 외부 GraphQL 문자열만 남는다. Java 문자열을 제외한 코드 검색에서는 대상 이전 타입 참조가 없다.
- 네 클래스의 필드 타입·순서 및 serialVersionUID 비교 통과. 호출부 21파일의 타입/import 이외 로직 불변 비교 통과.
- `git diff --check` 통과. SDL·JS·DBML·build.gradle diff 없음.
- Gradle native-access/deprecation 및 JVM CDS 경고는 기존 환경 경고로 남아 있다. 루트 build/test·GenTest는 실행하지 않았다.

## 5. Graphify 및 Git

- `graphify update .`: 종료 코드 0, 45,721노드·114,519관계·3,558커뮤니티. graph.json/graph.html/GRAPH_REPORT.md를 갱신했다. HTML은 집계 화면이다.
- 경고: 미분류 제외 521파일, SQL 의존성 누락 36파일, 부분 구문 추출 가능 223파일, 심볼 없음 366파일. 허브 기반 커뮤니티 이름 일부 변경 및 문서 의미 추출 미갱신 한계는 그대로 남는다.
- Graphify 출력은 Git 미추적 상태를 유지하고 커밋하지 않는다. 로컬 WSM도 재개 색인으로만 유지한다.
- 단계 2 Java 28파일과 본 보고서·todo만 명시적으로 선택해 같은 단계 커밋으로 기록한다.
- 사용자 `AGENTS.md` 수정은 제외한다. push·merge·Issue close는 미실행이다.
- 커밋 메시지: `[CMS] 행위·결과 DTO를 정적 중첩 클래스로 전환 #90 stage2`. 실제 해시는 Git 이력과 WSM에서 확인한다.

## 6. 위험·미실행 및 다음 승인 요청

- 공개 Java 타입명·바이너리 이름은 변경되었다. 외부 소비자는 새 타입 참조로 수정하고 재컴파일해야 한다. 저장소 밖 소비·직렬화 데이터의 호환성은 입증하지 않았다.
- 실제 HTTP 인증 필터·DB·전체 관리자 서버 E2E는 미실행이다. 위 계약 테스트는 실제 SDL/컨트롤러/GqlService와 mock 업무 서비스를 조합한다.
- 단계 3의 실행 조합 컴파일 및 현행 문서 정합성 검토는 아직 별도 수행하지 않았다. 단계 2 결과를 근거로 중복 실행 여부를 결정한다.
- **요청:** 단계 2 결과 승인 및 단계 3 문서 정리·최종 계약 검토·실행 조합 컴파일·단계 보고와 해당 범위 커밋을 허용해 달라. 승인 전 단계 3 변경은 진행하지 않는다.
