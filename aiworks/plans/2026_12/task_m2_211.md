---
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_211.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #211 수행계획서 v1 — 기본 MVC 오류 응답 계약과 모듈 회귀 테스트

## 1. 작업 기준

- [GitHub NowOne/now-msa #211](https://github.com/NowOne/now-msa/issues/211) · `m2`(V1.0.0) · 담당자 `NowOne`.
- `local/task211` · `../wt/task211/now-msa` · `local/devel`의 `c09d2ff0e` 기준.
- 유형: `BUG_FIX`, `TEST`, `DOCUMENTATION`. 공식 Issue의 평가 등급은 `MEDIUM`이지만, 공통 `now-cm` 변경이므로 작업 절차는 `HIGH / Full`이다.
- 상태: 수행계획 승인 대기. 이 문서의 `approved_stages`는 **승인 요청 범위**이며 승인 증거가 아니다.

## 2. 배경과 현황

- [모듈 평가](../../agents/evaluation/reports/projects/now-cm/now-cm-webmvc/2026-12-06.md#5-발견된-문제-및-개선-방안)의 MVC-05·MVC-08을 다룬다. 기본 오류 컨트롤러의 상태 안내·잠금·접근 거부는 서비스에 위임되지만 기본 구현은 명시적 응답 계약을 완성하지 않는다.
- 평가 당시 `test`는 `NO-SOURCE`였다. 현재 기준 트리에는 본문 경계·요청/쿠키·REST 복호화·파라미터 회귀 테스트 5개 클래스가 있다. 동일한 통합 트리의 선행 #210 백포트 증거는 34건 통과다. #211 착수 후 재실행한 결과는 아니다.
- Graphify 읽기 질의로 탐색한 후 `AbstractCmErrorController.java:18–56`, `AbstractErrorHttpService.java:18–50`, 관리자 `DefaultErrorController.java:9–16` 및 기존 WebUI 오류 템플릿을 소스로 대조했다. `/error/denied`는 실제 접근 거부 리다이렉트의 목적지이지만 `error/denied` 뷰가 없다. `/error/state`·`/error/userlock`은 매핑은 있고 저장소 내 직접 호출자는 확인되지 않았다.
- [#213](../../report/2026_12/task_m2_213_report.md)의 Boot 어드바이스·관리자 오류 조립과 이 작업의 기본 오류 서비스는 서로 다른 범위다.
- 참조: 루트 및 `now-cm/AGENTS.md`, 아키텍처·소스 생성·WebUI 구조 가이드, `GLOSSARY-MAP.md`. `now-cm/GLOSSARY.md`와 `now-inter/GLOSSARY.md`는 기준 트리에 없다. 스키마·엔티티 변경이 없어 DBML은 해당 없음이다.

## 3. 목표·수락 조건

1. 실제 매핑별 HTTP 상태 및 뷰(또는 기존 리다이렉트)를 문서와 격리 MVC 테스트에서 일치시킨다. URL·HTTP 메서드·위임 순서·교체 가능한 서비스 빈은 유지한다. 내부 예외 객체·메시지·스택을 공개 모델, 응답 본문 또는 리다이렉트 값에 추가하지 않는다.
2. 정상 및 예외 종료 뒤 요청 단위 컨텍스트 정리를 외부 자원 없는 테스트로 고정한다. 세션 생성 여부와 `sessionId` 의미, 필터 등록·인증 정책은 변경하지 않는다.
3. `:now-cm:now-cm-webmvc:test`가 실제로 실행되고 기존 쿠키·암호·본문 회귀를 포함해 실패 없이 종료한다. Gradle 로그·JUnit XML·정적 범위 검사 결과를 남긴다.

## 4. 실행 단계 제안

| 단계 | 목표 · 종료 기준 |
|---|---|
| 1. 오류 응답 계약 | 사용 중인 매핑 및 현재 뷰를 기준으로 공통 서비스의 누락 응답을 완성한다. 기존 동작을 우선 보존하며 기존 경로·뷰를 재사용한다. 격리 MVC 테스트로 매핑, 상태, 응답 종류 및 내부 예외 비노출을 확인한다. |
| 2. 요청 컨텍스트 | Servlet 대역으로 필터의 정상·예외 종료, 동일 스레드의 다음 요청과 MDC·바인딩 정리를 검증한다. 작업 데코레이터는 기존 MDC 복원·예외 정리 계약을 테스트로 고정한다. 컨텍스트 운영 소스는 변경하지 않는다. |
| 3. 모듈 검증 | 외부 서비스 없이 모듈 전체 테스트·빌드·Spotless와 누적 파일 범위를 검증한다. 앞선 Stage 결과 및 미검증 범위를 종합한다. |

### 승인 요청안: 매핑별 기본 응답

| 현행 기본 경로 (GET·POST 유지) | 제안하는 응답 |
|---|---|
| `/error/denied` | `403` + `error/403`. 보안 처리기의 기존 `302`는 그대로 두고, 목적지 응답만 명시한다. |
| `/error/userlock` | `403` + 현행 경로에 대응하는 `error/userlock`. 잠금 판정이나 전용 상태 코드를 새로 추가하지 않는다. |
| `/error`, `/error/state` | Servlet이 설정한 정수 오류 상태(400~599)를 우선 사용하고, 없으면 응답의 기존 오류 상태, 둘 다 없으면 `500`. `403`·`404`·`500`은 각각 기존 전용 뷰, 나머지는 기존 `error/error`와 고정된 공개 안내 문구를 사용한다. `/error/state`에서 새 리다이렉트를 시작하지 않는다. |

기본 빈 `DefaultErrorHttpService`에 한정하고 추상 클래스·다른 구현체는 바꾸지 않는다. 커밋되지 않은 응답에만 `setStatus`를 사용하고 `sendError`로 오류 재디스패치를 유발하지 않는다. 같은 URL·메서드·서비스 위임은 유지한다. 템플릿 신설, 인가/잠금 정책 변경, Boot 전역 처리와 통합하는 안은 제외한다. 이 응답안을 포함한 수행계획을 승인받고, 구현계획의 구체화 후에도 미결 설계 결정이 있으면 Batch를 시작하지 않는다.

## 5. 예상 영향 범위 — 허용 파일 목록

Java 경로는 `now-cm/now-cm-webmvc/src/` 기준, 나머지는 저장소 루트 기준이다. 아래 목록은 상한이며 전부 수정할 필요는 없다.

| 대상 | 허용 파일 |
|---|---|
| 오류 계약 | `main/java/com/nowone/web/mvc/cm/http/service/impl/DefaultErrorHttpService.java` |
| 격리 회귀 | `test/java/com/nowone/web/cm/controller/abst/AbstractCmErrorControllerTest.java`, `test/java/com/nowone/web/mvc/cm/filter/impl/CmRequestContextFilterTest.java`, `test/java/com/nowone/web/mvc/cm/ctx/CmRequestContextTaskDecoratorTest.java` |
| 테스트 설정 | `now-cm/now-cm-webmvc/build.gradle`(격리 MVC 테스트에 `org.springframework:spring-test:${springVersion}`를 테스트 범위로만 추가; 버전 변경 금지) |
| 작업 문서 | `aiworks/todos/2026_12/todo_20261206.md`, `aiworks/plans/2026_12/task_m2_211.md`, `aiworks/plans/2026_12/task_m2_211_impl.md`, `aiworks/working/2026_12/task_m2_211_stage1.md`, `aiworks/working/2026_12/task_m2_211_stage2.md`, `aiworks/working/2026_12/task_m2_211_stage3.md`, `aiworks/report/2026_12/task_m2_211_report.md`, `.scratch/workflow/state/task_github_211.md`(로컬 미추적) |

컨트롤러 매핑, 소비 서버의 설정·템플릿, 공통 UI, 기존 쿠키·암호·본문 정책, DBML·GenTest는 변경하지 않는다. Graphify는 무시된 로컬 산출물만 갱신하며 커밋하지 않는다.

## 6. 검증·중단·승인

- 검증 소유자는 오케스트레이터다. Stage 1~2는 신규 테스트 클래스의 선택 실행과 포맷 검사, Stage 3는 `.\gradlew.bat :now-cm:now-cm-webmvc:build :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain`으로 최종 증거를 모은다. 먼저 동일 태스크의 `--dry-run`으로 GenTest·서버 기동·게시·생성 작업이 없음을 확인한다. 기준선은 소스 수정 전에 같은 모듈 테스트 태스크로 재확인한다.
- 종료 코드, 실행/실패/오류/건너뜀 수와 로그·XML 위치를 단계별로 남긴다. 새 실패·기준선 초과 실패는 허용하지 않는다. 모의 MVC 결과는 운영 프록시·컨테이너 오류 재디스패치나 실제 템플릿 화면 검증을 대체하지 않는다.
- Windows에서는 대상 Java만 Spotless IDE 훅으로 포맷하고 `git ls-files --eol`의 혼합 줄바꿈과 `git diff --check`를 확인한다. Git 설정을 바꾸지 않는다. 소스 변경 뒤 `GRAPHIFY_VIZ_NODE_LIMIT=0`으로 `graphify update .`를 실행하고 HTML을 생성하지 않는다.
- Batch 강제 중단: 검증 실패, 목록 밖 변경 필요, 미결 설계 결정, 예산 초과, 파괴적 조작 필요, 외부 시스템 연동 필요 또는 사용자 미커밋 변경 충돌. `hold: BLOCKED`를 기록하고 대안을 실행하거나 미완료 Stage를 커밋하지 않는다. 되돌리기는 승인 후 Stage 커밋 단위로 수행하며 기존 이력을 재작성하지 않는다.
- **현재 게이트:** 이 계획서 v1과 Stage 1~3 Batch 범위 승인. 명시적 Batch 승인 없이 자동 진행하지 않는다. 승인 뒤 별도 구현계획서를 작성하고 구현계획·소스 수정·단계별 로컬 커밋 승인을 요청한다. 완료 결과의 최종 승인, merge·push, Issue 종료는 별도다.
