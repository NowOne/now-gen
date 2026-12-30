---
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_208.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #208 수행계획서 v1 — 요청 본문 상한과 불필요한 세션 생성 개선

## 1. 기준과 승인 상태

- 2026-12-06 · [GitHub #208](https://github.com/NowOne/now-msa/issues/208) · `m2`(V1.0.0) · 담당자 `NowOne`.
- `local/task208` · `../wt/task208/now-msa` · 기준 `4c32cfac489fe069e0aceaa7d281d1c56b3358c7`.
- `HIGH` / `BUG_FIX`, `PERFORMANCE`, `SECURITY`, `TEST`: 공통 MVC 필터의 요청 처리 계약 변경이므로 수행·구현계획을 분리한다. Worktree 생성만 승인됐으며 이 문서의 실행 범위는 승인 대기 중이다.
- 기준: `AGENTS.md`, `now-cm/AGENTS.md`, `docs/manual/architecture.md`, `docs/manual/source-generation-workflow.md`, `GLOSSARY-MAP.md`. `now-cm/GLOSSARY.md`는 없다. 원본의 기존 Graphify 그래프 질의는 종료 `0`; 작업 Worktree에는 아직 그래프가 없어 실제 파일로 경계를 확인한다.

## 2. 목표와 작업 경계

- 상태 없는 요청의 컨텍스트 필터는 세션을 생성하지 않으며 요청 ID를 유지한다. 기존 세션 컨텍스트 및 로그인 과정에서 필요한 세션은 계속 사용할 수 있어야 한다.
- 공통 크기 필터의 실제 처리 범위와 프록시·컨테이너의 폼·업로드 처리 책임을 구분한다. 현재 상한과 오류 응답 계약을 기준으로, 필요한 원시 본문 경계에서 실제 바이트량을 제한한다.
- 비즈니스 인증·인가, 운영 프록시·DB, 업로드 파서 재구현, 광범위한 공통 요청 래퍼 개편은 범위 밖이다.

### 설계 기본안

- **세션:** `CmRequestContextFilter.doFilterInternal`에서 `getSession(false)`로 기존 세션만 읽는다. 세션이 없으면 실제 세션을 만들지 않고 요청 ID를 추적용 `sessionId` 대체값으로 쓴다. 회사·스키마는 기존 무세션 기본값을 유지한다. 기존 세션의 실제 ID와 속성은 보존하며, 로그인 등 후속 처리의 명시적 세션 생성을 막지 않는다. 이력의 세션 식별자가 비어서는 안 되는 소비 계약도 보존한다. 대체값은 실제 세션이나 인가 근거가 아니다.
- **크기:** 현재 적용 메서드(POST·PUT·PATCH), 설정 상한, 선언 길이 조기 검사 및 오류 상태 `400`을 유지한다. 해당 메서드의 원시 본문은 `getInputStream()`과 `getReader()`가 같은 바이트 상한을 공유하도록 읽을 때 제한한다. 전체 본문을 미리 적재하거나 업무 처리 전에 모든 본문을 강제로 소비하지 않는다. 초과 시 더 읽거나 조용히 잘라 성공을 반환하지 않는다. 이미 커밋된 응답과 비동기 스트리밍을 포함한 새 계약은 이번 범위 밖이다.
- **기존 배선:** 폼·multipart의 기존 선언 길이 검사와 컨테이너 파싱을 유지하고, 새 스트림 래퍼는 적용하지 않는다. 두 경계의 제한이 중첩되는 경우 기존 유효 상한을 변경하지 않는다. 기존 암호화 필터 순서와 암호화 래퍼의 별도 상한도 유지한다. 배포 프록시, 컨테이너의 폼·multipart 파서, MVC의 원시 본문 제한은 서로 다른 책임으로 기록한다. `max-swallow-size`를 입장 상한으로 간주하지 않는다.

근거: `CmRequestContextFilter.java:25–58`, `CmPayloadSizeLimitFilter.java:14–53`, `CmHttpServletRequestWrapper.java:76–87,125–143`, `CmCryptoHttpFilter.java:100–154`, 관리자 서버 `WebConfig.java:20–74` 및 `application.yml:10–12,25–27`. 해당 배선을 바꾸거나 암호화 요청까지 단일 상한으로 통합해야 한다면 승인 목록을 늘리지 않고 중단한다.

## 3. 수락 조건

1. 기존 세션이 없는 요청에서 컨텍스트 필터가 새 세션을 만들지 않는다. 요청 ID는 유지되며 기존 세션의 식별·요청 컨텍스트, 로그인에서의 세션 생성, 요청 종료 시 정리 동작은 보존한다.
2. 보호하는 경로에서 선언 길이뿐 아니라 실제 바이트 상한을 검증한다. 정상 본문과 제한값에 정확히 해당하는 본문을 읽을 수 있고 초과 본문은 일관되게 거부한다.
3. multipart·폼 파라미터와 기존 암호화 요청의 처리를 보존한다. 프록시·컨테이너·애플리케이션의 책임을 문서화하며, 실배포 설정이나 운영 성능을 검증했다고 주장하지 않는다. 원시 본문의 상한 검증은 읽는 경로를 대상으로 하며, 읽지 않은 본문을 전송 계층에서 제한하는 일은 상위 계층 책임임을 명시한다.

## 4. 단계와 검증

| Stage | 범위 | 통과 기준 |
|---|---|---|
| 1 | 기존 세션 조회와 무세션 요청 컨텍스트 분리 | 세션 없는 요청·기존 세션·정리·후속 세션 사용 계약 테스트 및 기존 회귀 통과 |
| 2 | 본문 크기 경계와 실제 바이트 상한 | 경계값, 선언 길이를 알 수 없는 정상 전송, 읽기 API 및 기존 폼·multipart 파서 위임 계약 확인 |
| 3 | 필터 조합 회귀와 운영 설정 책임 정리 | 대상 모듈 오프라인 빌드·Spotless·전체 테스트 통과. 본문·세션 변경 및 미검증 운영 항목을 보고 |

기준선: `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain --dry-run` 종료 `0`, 생성·서버 기동·게시 작업 없음. `--dry-run`을 뺀 빌드도 종료 `0`(28개 태스크 실행), 대상 테스트 **11건**, 실패·오류·건너뜀 각 `0`. 근거: 로컬 임시 로그 `task208-baseline-dry.log`, `task208-baseline-build.log` 및 모듈 JUnit XML. Issue 작성 시점의 `NO-SOURCE`가 아니라 이번 고정 커밋의 실측을 사용한다.

검증은 기존 JUnit·Mockito 의존성과 격리된 Servlet 요청·응답 대역을 사용한다. 운영 서버나 DB를 기동하지 않는다. 대상 모듈의 오프라인 Gradle을 사용하고, 단계별 테스트 XML·종료 코드·변경 파일을 기록한다. 소스 변경 후 Graphify는 HTML 없이 작업 Worktree에서 갱신한다. 기존 회귀 실패, 범위 이탈, 미합의 설계 결정 또는 외부 운영 작업이 필요해지면 중단한다.

## 5. 예상 영향 범위 — 허용 파일 목록

- `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/filter/impl/CmRequestContextFilter.java`
- `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/filter/impl/CmPayloadSizeLimitFilter.java`
- `now-cm/now-cm-webmvc/src/test/java/com/nowone/web/mvc/cm/filter/impl/CmRequestContextFilterTest.java`
- `now-cm/now-cm-webmvc/src/test/java/com/nowone/web/mvc/cm/filter/impl/CmPayloadSizeLimitFilterTest.java`
- `aiworks/todos/2026_12/todo_20261206.md`
- `aiworks/plans/2026_12/task_m2_208.md`, `aiworks/plans/2026_12/task_m2_208_impl.md`
- `aiworks/working/2026_12/task_m2_208_stage1.md`, `aiworks/working/2026_12/task_m2_208_stage2.md`, `aiworks/working/2026_12/task_m2_208_stage3.md`
- `aiworks/report/2026_12/task_m2_208_report.md`, `.scratch/workflow/state/task_github_208.md`(Git 제외)

## 6. 승인과 진행

수행계획 승인 후 구현계획을 작성하며, 별도 구현계획·소스 수정·단계별 로컬 커밋 승인을 받은 뒤에만 Stage를 시작한다. Batch는 승인된 범위·검증 성공·허용 파일 준수·Stage 커밋을 모두 충족할 때만 이어간다. 최종 승인·로컬 통합·원격 push·Issue 종료는 별도다.
