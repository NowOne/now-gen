# CMS DTO 정리 단계 1 완료보고서

## 1. 작업 및 승인 범위

- Issue: [github:NowOne/now-msa#90](https://github.com/NowOne/now-msa/issues/90), 담당자 `NowOne`.
- 마일스톤: `V1.0.0` / `m100`, 브랜치: `local/task90`.
- 날짜: 2026-10-28 KST.
- 기준: 수행계획 v1 및 구현계획 v1의 **단계 1 — 변경 전 DTO·외부 GraphQL 계약의 기준 증거 확보**.
- 승인 근거: 직전 구현계획 v1·단계 1 테스트 작성/검증/보고·해당 범위 커밋 요청에 대한 사용자 **“승인”**. 확인 시각 2026-10-28T16:17:22+09:00.
- 단계 2의 DTO 이동·이름 변경은 아직 하지 않았다. 단계 1 완료 검토 및 단계 2 진입 승인은 별도 요청한다.

## 2. Skill Router 및 수행 방법

- 입력: `STAGE_N`/1, `REFACTOR`·`TEST`, `HIGH`, 승인된 구현계획 v1의 테스트 3파일 범위.
- 실제 적용: Hyper-Waterfall(승인 게이트·WSM), Skill Router(단계/위험 분류), verification-planning(주장별 증거 경로), codebase-design(외부 호출 계약 중심), git(명시적 파일 범위), Graphify(코드 그래프 갱신).
- TDD의 red 실패를 임의로 만들지 않고 현재 코드가 제공하는 동작을 먼저 통과하는 계약 테스트로 고정했다.
- 별도 code-review Skill 또는 서브에이전트 리뷰는 실행하지 않았다. 아래 자체 범위·아키텍처 검토를 수행했다.

## 3. 변경 파일과 검증 내용

| 테스트 파일 | 검증 내용 | 실행 수 |
| --- | --- | ---: |
| `now-cms/now-cms-cmm/src/test/java/com/nowone/cms/cmm/dto/CmsOperationDtoContractTest.java` | 리뷰 필드·Setter/생성자·빌더 복사, 라우트 판정 4조합 및 가변성, 웹훅 요청/결과·nullable 상태·기본값·Serializable 선언 | 5 |
| `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/cms/graphql/CmsContentReviewSchemaContractTest.java` | 실제 관리자 SDL·컨트롤러・GqlService 조합에서 기존 외부 요청 타입명, 제출/승인/반려 바인딩·tenant/검토자 서버 주입, 클라이언트 상태 필드 거부 | 5 |
| `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/cms/graphql/CmsRouteSchemaContractTest.java` | 기존 외부 결과 타입명·nullable 계약, 실제 resolve 호출의 route/content/resolved 및 __typename, 미해결/locale 생략 | 3 |

- 추가 문서: 수행/구현계획, 오늘 할 일, 본 단계 보고서, WSM 상태 문서.
- 운영 Java, SDL, DBML, UI 및 build.gradle은 변경하지 않았다. 기존 네 최상위 DTO는 그대로 존재한다.
- 사용자 `AGENTS.md` 변경은 보존하고 커밋 대상에서 제외한다.

## 4. 실행 명령 및 결과

### 4.1 생성·범위 밖 쓰기 방지

- 최초 `./gradlew :now-cms:now-cms-cmm:test :now-mvc-server:now-admin-mvc-server:test :now-cms:now-cms-graphql-service-default-controller:test --dry-run`: 종료 코드 0.
- 최초 작업 그래프에서 공통 WebUI minify 5태스크를 발견했다. 실제 실행 전에 중단하고 아래 `-x`로 모두 제외했다. 소스·Gradle 설정 변경은 하지 않았다.
- 아래 최종 명령에 `--dry-run`을 붙인 재확인: 종료 코드 0, 작업 그래프 571개. minify/spotless/GenTest/now-cm-gen 태스크는 없었다.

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
  -x :now-cm:now-cm-webui:minifyJS \
  -x :now-cm:now-cm-webui:minifyJsBase \
  -x :now-cm:now-cm-webui:minifyJsInfos \
  -x :now-cm:now-cm-webui:minifyJsLocales \
  -x :now-cm:now-cm-webui:minifyJsUI
```

### 4.2 테스트 결과

- 위 최종 명령: 종료 코드 **0**, `BUILD SUCCESSFUL`.
- 신규 13개 + 기존 리뷰 컨트롤러 3개 + 기존 라우트 컨트롤러 7개 = **23개 통과**, 실패/오류/skip 0.
- 세 모듈의 `build/test-results/test/TEST-*.xml`을 읽어 클래스별 실행 수·실패·오류·skip을 확인했다.
- Gradle native-access·deprecated 기능 및 JVM CDS 경고가 출력되었으나 테스트 실패는 없었다. 이 경고 수정은 범위 밖이다.
- 실제 DB·HTTP 서버·인증 필터 전체 E2E는 미실행이다. 이번 GraphQL 테스트는 mock 업무 서비스를 두고 실제 SDL·컨트롤러·GqlService를 조립한 계약 검증이다.

## 5. 래퍼·직렬화 소비 조사와 자체 검토

- 대상 네 Java 타입의 저장소 참조를 검색했다. 리뷰 래퍼 `CmsContentReviewRequest.Request/Response`에 대한 명시적 사용은 정의 외 발견되지 않았다.
- 대상 타입명이 들어간 비Java 설정·통신 리소스 검색에서 SDL·JS의 외부 GraphQL 타입명 이외 추가 설정 참조는 발견되지 않았다.
- `now-cms` 및 관리자 서버 src에서 `ObjectInputStream/ObjectOutputStream`, `Class.forName`, subtype/type adapter 등록, `@JsonTypeInfo` 검색 결과는 없었다. 저장소 밖 소비·직렬화 데이터 미사용을 입증하는 증거는 아니다.
- 단계 2에서는 승인된 조건부 래퍼 제거 방안을 적용하되 새 소비 증거가 발견되면 중단·재승인을 요청한다.
- 자체 리뷰: 테스트는 승인된 3파일에 국한되고 새 의존성·운영 코드·외부 계약을 바꾸지 않는다. 모든 신규 테스트는 변경 전 기존 타입으로 실행했다.
- GraphQL 테스트는 필드 getter와 바인딩·서버 소유 값 위임을 직접 검증한다. 단순 컨트롤러 직접호출 결과만으로 외부 계약 유지라고 보고하지 않았다.
- 업무 모듈 HTTP 전달 로직 및 리뷰 상태 전이 전체 회귀는 단계 2 대상이다. 이번에 통과했다고 주장하지 않는다.

## 6. Graphify 및 Git 결과

- `graphify update .`: 종료 코드 0. 45,718 노드·114,589 관계·3,619 커뮤니티로 코드 그래프 갱신 완료. HTML은 대규모 그래프용 집계 화면이다.
- Graphify 경고: SQL 추출 의존성 누락 36파일, 구문 오류로 부분 추출 가능 223파일, 심볼 없음 366파일, 미분류 제외 521파일. 커뮤니티 이름은 허브 기반 일부 변경이며 LLM 재라벨링은 하지 않았다. 문서 의미 추출은 이번 CLI 갱신 대상이 아니다.
- `git diff --check`: 종료 코드 0. 신규 테스트 파일의 최종 staged diff도 커밋 전 확인한다.
- Graphify 출력은 기존 Git 추적 파일이 아니며, 코드 그래프 생성물 전체를 이 단계 커밋에 추가하지 않는다.
- 단계 1 커밋은 승인된 테스트 3파일 및 수행/구현계획·todo·본 보고서만 명시적으로 선택한다. WSM은 로컬 재개용 색인으로 `.scratch/workflow/state/task_github_90.md`에 유지하고 커밋하지 않는다. 사용자 `AGENTS.md` 수정과 나머지 `.scratch/`도 제외한다.
- 커밋 메시지: `[CMS] DTO 정리 전 계약 테스트 확보 #90 stage1`. 실제 커밋 해시는 Git 이력 및 로컬 WSM에서 확인한다.

## 7. 미해결·다음 승인 요청

- 현재 증거는 변경 전 계약이다. 새 중첩 타입의 실제 호환성은 단계 2 전환 후 같은 테스트로 검증해야 한다.
- 저장소 밖 공개 Java 타입 소비 및 영속 직렬화 데이터 사용 여부는 여전히 확인 범위 밖이다.
- **요청:** 단계 1 결과를 승인하고, 구현계획 v1의 단계 2 DTO 이동·전체 Java 소비자 전환·검증·보고 및 해당 범위 커밋을 허용해 달라.
- 승인 전에는 단계 2 소스 수정·다음 단계 커밋을 진행하지 않는다. push/merge/Issue close는 하지 않는다.
