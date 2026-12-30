---
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_209.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #209 수행계획서 v1 — MVC 쿠키 쓰기 및 이름별 조회

## 1. 작업 식별

- [GitHub NowOne/now-msa #209](https://github.com/NowOne/now-msa/issues/209), 열린 상태, 담당 `NowOne`, 마일스톤 `m2`(V1.0.0).
- 작성일 2026-12-06. `local/task209`, `../wt/task209/now-msa`, 착수 기준 `9df99704d`(`local/devel`).
- `BUG_FIX`, `SECURITY`, `TEST`. 이슈 표기는 MEDIUM이지만 공통 모듈의 쿠키 보안 속성 동작을 변경하므로 저장소 절차상 **Full/HIGH**로 진행한다.

## 2. 현황과 목표

- `CmCookieService.addCookies`의 편의 오버로드 4개가 생략된 `HttpOnly` 또는 `Secure`를 설정값 대신 상수로 전달한다. 명시되지 않은 속성은 서비스의 설정값을 따르고, 명시된 값은 `false`를 포함해 보존하는 방향으로 바로잡는다. 이미 기본값을 상속하는 `newCookie`와 `SameSite`, `Path`, `Domain`, 만료 및 삭제 계약은 변경하지 않는다.
- [#206](https://github.com/NowOne/now-msa/issues/206)(종료)의 `4b0fb2d3f`에서 `CmWebMvcRequest.getCookieValues`와 테스트가 이미 반영됐다. 되풀이해 수정하지 않고 이슈의 이름 일치·순서·빈 결과 조건을 기준선에서 재검증한다. `CmCookieService`의 동명 메서드도 이미 이름으로 필터링하므로 기존 값 처리 방식은 바꾸지 않고 테스트로 확인한다.
- 메서드 서명, 서비스 기본 설정값, 타 모듈 호출부, 브라우저 코드, 배포·DB 및 의존성은 바꾸지 않는다.

## 3. 수락 기준과 호환성

1. 모의 Servlet 응답의 `Set-Cookie`에서 생략된 보안 속성이 설정을 상속하고 명시적 재정의가 우선함을 확인한다. 설정/명시값 조합과 도메인 전달, 만료·경로·`SameSite`가 유지되는 대표 사례를 포함한다.
2. 모의 Servlet 요청에서 같은 이름의 값만 입력 순서로 반환하며, 쿠키가 없거나 일치하지 않을 때 빈 결과임을 검증한다.
3. 기준선에서 `addCookies`의 클래스 외 호출부는 찾지 못했다. 로그인 화면의 `remember.me.js`는 자신이 쓰는 `__remb_me_*` 쿠키를 읽으며 해당 서비스가 발급하지 않는다. 이 결과를 최종 검증에서 다시 확인하고, 스크립트 접근을 위해 `HttpOnly=false`를 명시하는 경우를 모의 응답으로 검증한다. 실제 브라우저와 배포된 라이브러리의 외부 소비자는 검증 범위 밖이다. `Secure=true`를 상속하면 평문 HTTP에서 동작이 달라질 수 있으나, 배포 설정 변경은 이번 범위가 아니다. 허용 파일 밖 소비자를 변경해야 하거나 호환성 결정이 새로 필요하면 자동 진행하지 않는다.

## 4. Batch 대상 단계

| 단계 | 범위 | 통과 근거 |
|---|---|---|
| 1 | 오프라인 기준선 확인 및 #206 조회 계약 재검증, 서비스 다중 조회 회귀 추가 | 기준선 및 조회 테스트 XML, 모듈 Spotless, Stage 1 보고·커밋 |
| 2 | 응답 쿠키 오버로드의 생략된 속성 상속과 명시값 유지, 헤더 회귀 테스트 | 집중 Servlet 테스트 XML, 모듈 Spotless, Stage 2 보고·커밋 |
| 3 | 영향도·호환성 재확인, 작업 브랜치 누적 변경 검증 및 단계 결과 기록 | 대상 모듈 오프라인 빌드와 테스트 XML, Spotless·Graphify, Stage 3 보고·커밋 |

수행계획 승인 후 별도 구현계획서를 작성한다. 구현계획·소스 변경·단계별 로컬 커밋 승인을 받기 전에는 구현에 착수하지 않는다. Batch 범위는 Stage 1~3으로 제한하며 최종 결과 승인, 통합, push, 이슈 종료는 별도다.

## 5. 예상 영향 범위 — 허용 파일 목록

- `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/service/impl/CmCookieService.java`
- `now-cm/now-cm-webmvc/src/test/java/com/nowone/web/mvc/cm/service/impl/CmCookieServiceTest.java`
- `aiworks/todos/2026_12/todo_20261206.md`
- `aiworks/plans/2026_12/task_m2_209.md`, `aiworks/plans/2026_12/task_m2_209_impl.md`
- `aiworks/working/2026_12/task_m2_209_stage1.md`, `aiworks/working/2026_12/task_m2_209_stage2.md`, `aiworks/working/2026_12/task_m2_209_stage3.md`
- `aiworks/report/2026_12/task_m2_209_report.md`, `.scratch/workflow/state/task_github_209.md`(로컬 추적 전용)
- `graphify-out/`의 일반 증분 갱신 산출물은 로컬 검증에 한정한다. HTML 생성과 그래프 산출물 커밋은 하지 않는다.

## 6. 검증·중단·롤백

- 생성 매뉴얼을 따라 `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain --dry-run`으로 태스크를 점검하고, 생성·서버 기동 등 부작용이 없을 때 같은 명령의 `--dry-run` 없이 기준선과 최종 상태를 검증한다. 집중 테스트는 대상 모듈의 `test --tests`와 모의 Servlet으로 제한한다. 기준선 및 검증별 종료 코드·XML·로그를 기록한다.
- 수정 Java만 Spotless IDE 훅으로 포맷하고 `git ls-files --eol`로 혼용을 확인한다. 모듈 `spotlessCheck`, `git diff --check` 및 허용 목록 비교를 적용한다. 소스 변경 후 HTML 없이 Graphify를 갱신한다.
- 검증 실패, 범위 이탈, 미결 설계, 예산 초과, 파괴적 조작 필요, 외부 시스템 연동 필요, 사용자 변경과 충돌 중 하나라도 발생하면 `hold: BLOCKED`로 남기고 중단한다. 마지막 성공 Stage 커밋을 보존하며 실패 Stage는 커밋하지 않는다. 되돌리기는 승인 후 해당 Stage 커밋 단위로 한다.
- `AGENTS.md`, 아키텍처 웹 계층, 소스 생성 매뉴얼 및 `GLOSSARY-MAP.md`를 참조했다. `now-cm/GLOSSARY.md`, `now-inter/GLOSSARY.md`는 없음. 엔티티·DBML·UI 변경은 대상이 아니다. 현 단계에서는 빌드·테스트·Graphify 갱신을 실행하지 않았다.
