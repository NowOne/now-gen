# CMS 행위·결과 DTO 정리 구현계획서

## 1. 식별·승인 상태

- 버전: v1 / 작성일: 2026-10-28 KST.
- Issue: [github:NowOne/now-msa#90](https://github.com/NowOne/now-msa/issues/90).
- 마일스톤: `V1.0.0` / `m100`, 작업 브랜치: `local/task90`.
- 담당자: GitHub assignee `NowOne` 확인 완료.
- 수행계획: `aiworks/plans/2026_10/task_m100_90.md` v1.
- 승인 근거: 사용자 메시지 **“승인. 담당자는 지정했어.”** — 직전 요청의 수행계획 v1 승인 및 구현계획 작성 허용으로 해석한다. 소스 수정·커밋 승인은 포함하지 않는다.
- 현재 상태: `IMPL_PLAN_DRAFTED`, 구현계획 v1 승인 대기. 구현은 총 **3단계**를 제안한다. 승인 전 단계 수 확정·구현 진입은 하지 않는다.
- 유형 / 위험도: `REFACTOR` / `HIGH`.

## 2. 확정할 설계와 범위

| 기존 Java 타입 | 변경 Java 타입 | 유지 사항 |
| --- | --- | --- |
| `CmsContentReviewRequest` | `CmsContentReview.ActionRequest` | 필드·Setter·생성자·빌더·서버 소유 값 주입 |
| `CmsRouteResolveResult` | `CmsRoute.ResolveResult` | route/content·Setter·생성자·빌더·`isResolved()` |
| `CmsWebhookDeliveryRequest` | `CmsWebhook.DeliveryRequest` | 전달 포트 계약·필드·생성자·빌더 |
| `CmsWebhookDeliveryResult` | `CmsWebhook.DeliveryResult` | 성공/실패 필드·생성자·빌더 |

- 모두 `public static class`, `Serializable` 및 기존 serialVersionUID 값을 유지한다. 단, 바이너리 클래스명 변경에 대한 역직렬화 호환성을 보장한다는 뜻은 아니다.
- 외부 GraphQL의 `CmsContentReviewRequest`, `CmsRouteResolveResult` 이름은 **그대로 유지**한다. 관리자 SDL, WebUI gql.query 원본 및 배포 번들에 남는 이 이름은 제거 대상이 아니다.
- 호출부에서는 `CmsContentReview.ActionRequest`, `CmsRoute.ResolveResult`, `CmsWebhook.DeliveryRequest/DeliveryResult`처럼 소속과 역할을 드러낸다. 신규 DTO에 프레임워크 의존성을 추가하지 않는다.
- 기존 CRUD용 `DTO/Input/Request/Response`와 합치거나 상속하지 않는다. 가변성·업무 로직·DBML·Entity·UI는 변경하지 않는다.

### 리뷰의 기존 중첩 래퍼 처리 제안

- 현재 `CmsContentReviewRequest` 안의 `Request`·`Response`는 외부 DTO를 한 번 더 감싸는 모델이다. 리포지토리 텍스트 검색에서는 정의 외 사용 및 명시적 중첩 타입 참조가 발견되지 않았다.
- 단계 1에서 정적 import, FQCN/바이너리 클래스명 문자열, 직렬화·설정·통신 참조를 재점검하고, 저장소 내부 미사용이 확인되면 단계 2에서 두 래퍼를 이전 최상위 파일과 함께 제거한다. 이 제안을 이번 구현계획 승인 범위에 명시한다.
- `ActionRequest.Request/Response`로 기계적으로 옮기거나 기존 CRUD 래퍼로 치환하지 않는다. 불필요한 다중 중첩·이름 충돌을 만들지 않는다.
- 외부 소비·영속 직렬화 또는 저장소 내 사용 증거가 발견되면 삭제하지 않고 해당 범위를 보류하여 재승인을 요청한다. 저장소 검색만으로 외부 미사용을 입증할 수 없다는 잔여 위험을 보고한다.

## 3. 현재 검증 공백과 대응

- `CmsContentReviewGqlControllerTest`, `CmsRouteGqlControllerTest`는 Mockito로 컨트롤러를 직접 호출한다. 실제 SDL 바인딩과 결과 필드 선택을 검증하지 못한다.
- 관리자 서버의 `CmsBoardSchemaContractTest`와 `CmsTaxonSchemaContractTest`는 실제 SDL·annotated controller·GraphQL service를 서버 없이 조립하는 선례다. 같은 방식으로 리뷰·라우트 계약 테스트를 추가한다. 새 의존성이나 운영 진단 기능은 추가하지 않는다.
- 관리자 테스트 모듈에는 이미 `spring-graphql-test` 및 관련 테스트 기반이 있다. 구체 조립 코드는 구현 시 실제 의존성·SDL 참조를 확인하여 결정한다.
- 루트 및 대상 모듈 build.gradle을 읽어 JDK 25, JUnit Platform 설정을 확인했다. 읽은 구성에는 대상 test가 GenTest를 호출하는 설정이 없었다. 실행 직전 `--dry-run`으로 실제 작업 그래프를 확인하고 생성 태스크·소스 수정 태스크가 포함되면 실행을 중지한다.

## 4. 단계별 구현·검증·승인

### 단계 1 — 변경 전 DTO·외부 GraphQL 계약의 기준 증거 확보

**변경 범위**

- `now-cms/now-cms-cmm/src/test/java/com/nowone/cms/cmm/dto/CmsOperationDtoContractTest.java` 신규: 현행 네 타입의 필드·생성자·빌더·toBuilder·가변성 및 route/content 조합에 따른 판정을 검증한다. 기존 코드가 제공하지 않는 속성을 새로 요구하지 않는다.
- `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/cms/graphql/CmsContentReviewSchemaContractTest.java` 신규: 실제 관리자 SDL로 submit/approve/reject 요청 바인딩 및 인증 사용자·tenant 주입을 검증한다.
- 같은 경로의 `CmsRouteSchemaContractTest.java` 신규: 실제 관리자 SDL로 resolve 결과의 route/content/resolved 선택과 미해결 결과를 검증한다.
- 운영 Java·SDL·UI는 변경하지 않는다. 래퍼·직렬화·설정 소비를 읽기 조사하고 증거를 단계 보고에 남긴다.

**검증·완료 조건**

- 현행 최상위 타입을 대상으로 신규 테스트가 통과하여 변경 전 기준 동작을 확보한다.
- 아래 단계 1 명령과 기존 controller 단위 테스트를 실행하고 결과를 기록한다. 실패하면 원인을 분리하고 기존 동작을 임의 변경하지 않는다.
- 소스(테스트) 변경 후 Graphify 갱신, diff·범위 검토, `task_m100_90_stage1.md` 작성.
- 커밋은 별도 허용된 경우에만 단계 테스트 및 보고서를 묶어 수행한다. 다음 단계는 **단계 1 승인 후**에만 진행한다.

### 단계 2 — 네 DTO의 이동 및 전체 Java 소비자 동시 전환

**변경 범위**

- cmm의 `CmsContentReview.java`, `CmsRoute.java`, `CmsWebhook.java`에 정적 중첩 클래스를 추가하고 기존 네 최상위 파일을 제거한다. 단계 1 조사 결과에 따라 위 래퍼 제거 조건을 적용한다.
- `now-cms-service`의 `CmsRouteService`, `CmsWebhookDeliverer` 및 `service-default`의 라우트·웹훅 구현/테스트.
- `now-cms-inter`와 `inter-default`의 `CmsContentInterService` 계약·구현·테스트.
- GraphQL service/구현/controller의 리뷰·라우트 타입 참조와 관련 단위 테스트.
- `HttpWebhookDeliverer` 및 테스트, 단계 1 신규 계약 테스트의 Java 타입 참조를 변경한다.
- JavaDoc의 실행 타입 참조를 정리한다. SDL 및 JS 문자열은 유지한다. 레이어 간 타입 변경은 같은 단계에서 완료해 중간 불일치를 남기지 않는다.

**검증·완료 조건**

- 영향 모듈 main/test 컴파일, 아래 리뷰·라우트·웹훅 회귀 및 신규 계약 테스트 통과.
- Java/설정의 이전 타입·바이너리 이름 참조 검색. GraphQL 타입명 및 과거 문서는 허용 목록으로 분리하고 무분별한 전체 치환을 금지한다.
- 실제 SDL에서 이전 외부 이름으로 호출 가능하고 새로운 Java 타입으로 바인딩됨을 확인한다.
- Graphify 갱신, 변경 검토, `task_m100_90_stage2.md` 작성 및 허용된 단계 커밋. **단계 2 승인 전 단계 3 진입 금지**.

### 단계 3 — 계약 회귀 종합 확인·현행 문서 정합성 정리

**변경 범위**

- `now-cms/GLOSSARY.md`의 현행 Java 타입 참조와 필요한 관련 문서/Javadoc을 갱신한다. GraphQL 이름과 Java 타입명은 구분해서 설명한다.
- 단계 2의 증거가 유효하면 중복 실행하지 않는다. 소스·SDL·환경이 달라졌거나 검증 공백이 발견된 경우에만 해당 테스트를 보강·재실행한다.
- 관리자 서버 및 CMS 실행 조합 compileJava로 소비 모듈 연결을 확인한다. 업무 동작 변경이 필요한 실패는 범위 변경 승인을 요청한다.

**검증·완료 조건**

- 수락 조건별 증거·미실행·한계 및 저장소 밖 소비자의 재컴파일 필요 사항을 정리한다.
- Java/SDL/JS의 이름 구분, 사용자 변경 보존, 생성 테스트 미실행을 검토한다.
- 이 단계에 소스 변경이 있으면 Graphify를 다시 갱신한다. 문서만 바뀌었으면 단계 2의 코드 그래프 결과를 재사용하고 문서 의미 추출 갱신 여부·한계를 보고한다.
- `task_m100_90_stage3.md` 작성 및 허용된 단계 커밋 후 **단계 3 승인 요청**. 승인 후에만 최종 보고 및 todo 갱신으로 이동한다.

## 5. 실행할 검증 명령 (현재 모두 미실행)

아래 각 명령은 실행 전 같은 명령에 `--dry-run`을 추가해 생성/광범위 소스 포맷 태스크가 없음을 확인한다. 성공은 실제 종료 코드 및 테스트 보고서로 확인하며, 실행하지 못하면 사유를 기록한다.

```bash
# 단계 1: DTO 기준 동작
./gradlew :now-cms:now-cms-cmm:test --tests com.nowone.cms.cmm.dto.CmsOperationDtoContractTest

# 단계 1·2: 실제 SDL·컨트롤러·서비스 계약 (필요한 시점에 실행)
./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.cms.graphql.CmsContentReviewSchemaContractTest --tests com.nowone.cms.graphql.CmsRouteSchemaContractTest

# 단계 1·2: 기존 controller 단위 검증
./gradlew :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsContentReviewGqlControllerTest --tests com.nowone.cms.graphql.controller.CmsRouteGqlControllerTest

# 단계 2: 업무·내부 공개 계약·HTTP 전달 회귀
./gradlew :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsContentWorkflowTest --tests com.nowone.cms.service.impl.DefaultCmsRouteServiceTest --tests com.nowone.cms.service.impl.DefaultCmsWebhookEventServiceTest
./gradlew :now-cms:now-cms-inter-default:test --tests com.nowone.cms.inter.impl.DefaultCmsContentInterServiceTest
./gradlew :now-cms:now-cms-webmvc-server:test --tests com.nowone.web.mvc.spring.webhook.HttpWebhookDelivererTest

# 단계 2: 위 의존 그래프에서 빠질 수 있는 GraphQL default 구현의 컴파일
./gradlew :now-cms:now-cms-graphql-service-default:compileJava

# 단계 3: 실행 조합의 전체 Java 연결 확인
./gradlew :now-cms:now-cms-webmvc-server:compileJava :now-mvc-server:now-admin-mvc-server:compileJava

# 소스 변경 단계마다
graphify update .
git diff --check
```

- 선택 테스트가 해당 모듈의 test 소스를 함께 컴파일하는 점을 이용한다. 누락된 소비 모듈이 확인되면 compileTestJava 대상을 추가하고 근거를 기록한다.
- 루트 build/test, now-cm-gen:test, GenTest, 전체 spotlessApply, UI 번들 빌드는 실행하지 않는다.
- Graphify CLI update는 코드 그래프 갱신이며 문서 의미 추출까지 갱신했다는 의미가 아니다. 경고·제외·부분 추출을 그대로 보고한다.

## 6. 복구·중단 기준과 Git 범위

- 외부 소비, 저장된 Java 직렬화, 타입명 의존 설정이 확인되면 호환 계층을 임의 추가하지 않고 재승인을 요청한다.
- 승인 범위를 넘는 schema/UI/업무 동작 변경, 생성 태스크, 무관한 실패가 발견되면 해당 단계에서 멈추고 영향과 대안을 보고한다.
- 사용자 변경 `AGENTS.md`는 수정·stage·커밋하지 않는다. 기존 todo의 다른 내용도 보존한다.
- 커밋 허용 전에는 stage/commit하지 않는다. 허용 후에는 승인된 단계 파일·해당 보고서·필요한 계획/todo 문서만 명시적으로 선택하며 `.scratch/`를 통째로 포함하지 않는다.
- Graphify 산출물은 실행 전후 상태를 비교하고 해당 단계에서 공유할 출력만 승인된 범위로 선택한다.
- 복구는 이번 단계의 승인된 변경만 역적용하며 사용자 변경을 reset/덮어쓰지 않는다. DB 복구·마이그레이션은 없다.
- 각 단계의 소스·테스트와 보고서는 같은 타스크 브랜치에서 추적한다. 최종 승인, 통합, push, Issue close는 별도 승인이다.

## 7. Skill Router 결과 및 승인 요청

- 입력: `IMPL_PLAN`, `REFACTOR`, `HIGH`, 승인된 수행계획 v1 및 위 경로·수락 조건.
- 현재 선택·실제 사용: Hyper-Waterfall·Skill Router, codebase-design, verification-planning, git. 기존 Graphify 탐색 증거를 사용했다.
- 단계 1: 계약 기준 증거를 먼저 확보한다. 새 기능·버그에 대한 임의의 red 실패를 만들지 않는다.
- 구현 단계의 검증 공백 보강은 필요한 경우 TDD를 사용한다. 코드 리뷰는 각 단계 범위 검토 및 최종 검토에 적용하며 설치된 Skill을 그 시점에 읽는다. 현재 TDD·리뷰를 실행한 것으로 기록하지 않는다.
- 필수 게이트: 구현계획 v1 승인 → 단계 1 소스/테스트 수정 승인 → 단계별 검증·보고 및 허용된 커밋 → 단계별 사용자 승인. 현재 누락된 필수 선택 Skill은 없다.
- **요청:** 구현계획 v1(3단계 및 조건부 미사용 래퍼 제거 방안)을 승인하고 단계 1 테스트 소스 작성·검증·보고 진행을 허용해 달라. 단계 1 완료보고와 승인 범위 파일의 커밋 허용 여부도 별도로 확인한다.
