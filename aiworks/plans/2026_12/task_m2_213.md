---
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_213.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #213 수행계획서 v1 — MVC 오류 상태와 공개 응답 계약 보완

## 1. 기준 및 목표

- 2026-12-06 · [GitHub NowOne/now-msa #213](https://github.com/NowOne/now-msa/issues/213) · `m2`(V1.0.0) · 담당 `NowOne`.
- 작업 브랜치 `local/task213`, 기준 `local/devel`의 `36e51d981`, 격리 Worktree `../wt/task213/now-msa`.
- `HIGH` · `BUG_FIX`, `SECURITY`, `TEST`: 공통 모듈의 공개 응답 계약과 소비 서버 조립에 영향. 요청 모드는 Batch지만 현재는 수행계획 승인 대기이며 Stage 승인 효력은 없다.
- 목표: 공통 핸들러의 공개 오류와 내부 진단을 분리하고, 관리자 서버의 대표 REST 및 HTML 경로와 Boot 기본 오류 경로의 상태 계약을 맞춘다. #211의 기본 오류 서비스 구현과 DB·스키마·라우팅 정책 자체는 변경하지 않는다.

## 2. 현황과 영향

- `now-cm-webmvc-boot`의 REST·HTML 어드바이스와 Boot `ErrorAttributes`는 별도 경계다. REST는 예외 원문을 공개 메시지로 전달하고, HTML은 뷰 반환과 HTTP 상태 설정이 분리되어 있다. 기본 오류 속성은 프레임워크가 계산한 상태를 고정 값으로 덮어쓴다.
- 관리자 서버의 `GlobalErrorRestExceptionHandler` 선언 범위에 `Ui25dApiController`가 없다. 실제 배포 응답은 확인되지 않았다. 관리자 서버 고유 `/error`와 Boot 기본 오류는 동일 경로로 가정하지 않는다.
- 근거: 원본 작업 공간의 로컬 평가 보고서 `aiworks/agents/evaluation/reports/projects/now-cm/now-cm-webmvc-boot/2026-12-06.md`의 BOOT-D01·S01 및 공식 이슈. 기존 보고서는 복사·수정하지 않는다.
- 기본 방향: 응답 성공 형식과 기존 실패 봉투의 필드 이름을 유지한다. REST는 의도된 4xx와 예기치 않은 500을 구분하고, 기존 승인된 공개 오류 문구 또는 안전한 일반 문구만 사용한다. HTML은 기존 뷰를 유지하며 상태를 보존하고, Boot 기본 속성은 숫자 상태와 포함 옵션을 존중한다.
- 기존 보안 필터·예외 우선순위 및 MVC 조립 방식을 유지한다. 관리자 REST 범위는 기존 설정에 대표 컨트롤러만 명시적으로 포함하는 안을 우선하며 전역 확대하지 않는다. 공개 오류·일반 로그의 표식은 서버가 관리하고, 별도 진단 저장소나 운영 로깅 인프라는 추가하지 않는다. 상관 ID로 식별하는 승인된 진단 메타데이터만 기존 로깅 경계에서 남기는 것을 기본으로 한다.

## 3. 수락 조건

1. 대표 REST의 403·404·500에 대해 HTTP 상태, JSON Content-Type 및 공개 실패 봉투가 일치하고 정상 응답 형식은 유지된다.
2. HTML은 기존 오류 뷰를 유지하되 계약된 상태를 반환한다. Boot 기본 경로의 본문 상태는 존재할 경우 숫자로 실제 상태와 일치한다.
3. 공개 응답과 일반 수집 로그는 내부 예외 상세를 포함하지 않는다. 승인된 오류 ID와 상관 ID로 필요한 진단 메타데이터를 식별할 수 있다.
4. DB·공유 서비스·실제 비밀 없는 테스트와 포맷 검사 결과, 명령, 종료 코드, 테스트 수 및 제외 사유를 Stage별로 남긴다.

## 4. Batch Stage 범위

| Stage | 목표 | 단계 검증과 완료 기준 |
|---|---|---|
| 1 | 공통 공개 메시지와 내부 진단 분리 | 고정 공개 문구·오류 코드·실패 봉투 호환, 일반 로그의 승인된 진단 필드 및 상관 ID를 모듈 계약 테스트로 확인한다. |
| 2 | 공통 REST·HTML·Boot 기본 상태 일관성 | 분류된 4xx·일반 500·기본 404 및 기존 뷰 계약을 격리 검증한다. 기존 번들 테스트를 함께 확인한다. |
| 3 | 관리자 서버의 대표 REST 적용 범위 조정, 최종 회귀 검증 | 최소 MVC 구성에서 대표 컨트롤러의 상태·Content-Type·본문과 기존 정상 응답, 기존 HTML 범위를 확인한다. 필요한 범위의 최종 검증·리뷰와 단계 결과보고를 작성한다. |

Stage 승인 범위는 1~3이다. `HIGH`에 해당하므로 이 계획서 승인 후 **별도 구현계획서 승인과 소스 변경·단계별 로컬 커밋 승인이 선행**되어야 실행한다. 결과 최종 승인·통합·push·Issue 종료는 별도다.

## 5. 예상 영향 범위 및 허용 파일

아래는 최대 허용 목록이다. 각 파일의 단계별 소유권은 구현계획서에서 확정한다. 신설 파일 이름도 목록에 고정하며, 추가 파일이 필요하면 범위를 임의로 넓히지 않는다.

| 용도 | 허용 파일 |
|---|---|
| 공통 오류 경계 | `now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/exception/AbstractExceptionHandler.java`, `now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/exception/AbstractGlobalRestExceptionHandler.java`, `now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/exception/AbstractGlobalExceptionHandler.java`, `now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/exception/AbstractCmErrorAttributes.java` |
| 공통 테스트 | `now-cm/now-cm-webmvc-boot/src/test/java/com/nowone/web/mvc/spring/exception/WebMvcErrorContractTest.java`(신설), `now-cm/now-cm-webmvc-boot/build.gradle`(기존 관리 버전의 테스트 전용 의존성이 필요할 때만, 운영 의존성·버전 변경 금지) |
| 관리자 서버 조립·회귀 | `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/exception/GlobalErrorRestExceptionHandler.java`, `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/exception/GlobalErrorAdviceContractTest.java`(신설) |
| 작업 문서 | `aiworks/todos/2026_12/todo_20261206.md`, `aiworks/plans/2026_12/task_m2_213.md`, `aiworks/plans/2026_12/task_m2_213_impl.md`, `aiworks/working/2026_12/task_m2_213_stage1.md`, `aiworks/working/2026_12/task_m2_213_stage2.md`, `aiworks/working/2026_12/task_m2_213_stage3.md`, `aiworks/report/2026_12/task_m2_213_report.md` |
| 로컬 상태 | `.scratch/workflow/state/task_github_213.md`(Git 비추적, 커밋 금지) |

기존 API 필드 추가·삭제, 공개 클래스 추가, 컨트롤러 업무 로직, 리소스·번들 변경, DB·보안 설정, 외부 시스템 연동, GitHub Issue 변경은 허용하지 않는다. Graphify 산출물은 커밋 허용 목록에 포함하지 않는다.

## 6. 검증 및 중단 기준

- 공통 모듈: `./gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc-boot:test :now-cm:now-cm-webmvc-boot:spotlessJavaCheck`를 후보로 한다. 먼저 드라이런에서 생성 태스크와 타 모듈 테스트가 없음을 확인하고 구현 전 동일 Worktree에서 기존 번들 회귀 기준선을 기록한다. 원본에서 관측한 4건 통과는 참고이지 이 Worktree의 기준선으로 사용하지 않는다.
- 관리자 서버: 기존 `com.nowone.web.mvc.controller.Ui25dApiControllerTest`, `com.nowone.web.mvc.spring.config.SecurityConfigAuthorizationTest`를 기준선 후보로, 신설 `com.nowone.web.mvc.spring.exception.GlobalErrorAdviceContractTest`를 추가 검증으로 사용한다. `--tests`는 실행 범위만 줄이며 다른 테스트 소스도 컴파일된다. `now-cm-webui/build.gradle:251–267`에 의존 리소스를 재생성하는 태스크가 있으므로, `:now-cm:now-cm-webui:minifyJS` 제외를 포함한 오프라인 후보 명령의 태스크 그래프를 구현계획 승인 전 드라이런으로 검증한다. 재생성 또는 외부 연동 없이 실행 가능하고 필요한 리소스가 남는 경우에만 이 경로를 채택한다. 확정 명령·기준선은 구현계획서에 기록한다. 안전한 경로가 없으면 Batch 구현에 들어가지 않는다. 전체 서버·전체 테스트·GenTest는 제외한다.
- `git diff --check`, 실제 파일 목록, 테스트 XML, 명령과 종료 코드를 검토한다. 소스 변경 후 Graphify는 저장소 규칙에 따라 HTML 없이 갱신하되, 커밋 범위는 별도 승인한다. 전체 배포와 운영 로그 관찰은 이 계획의 검증 범위가 아니다.
- 검증 실패, 허용 범위 이탈, 새 미결 결정, 예산 초과, 파괴 조작 필요, 외부 연동 필요, 기존 미커밋 작업 충돌 시 즉시 `hold=BLOCKED`로 기록한다. 미완료 Stage는 커밋하지 않는다. 복구는 승인된 Stage 커밋 단위로 검토하며 통합 브랜치를 자동 변경하지 않는다.

## 7. 적용 Skill 및 승인

- 수행계획 단계에서 Hyper-Waterfall·Skill Router로 위험도와 게이트를 분류하고, `verification-planning`으로 격리 검증 경로와 판정 기준을 정했다. `java-coding-standards`, `tdd`, `code-review`는 이후 단계 후보이며 이번 소스 구현에 실행하지 않았다.
- 참조: `AGENTS.md`, `now-cm/AGENTS.md`, `docs/manual/architecture.md` 웹 계층, `docs/manual/source-generation-workflow.md` §7, `GLOSSARY-MAP.md`, Hyper-Waterfall의 상태·Batch·Provider 규칙. `now-cm/GLOSSARY.md`와 `now-mvc-server/GLOSSARY.md`는 Worktree에 없다. UI·DBML 변경은 범위 밖이다.
- 사용자 요청으로 `mode: BATCH` 초안을 만들었고 사전 일괄 승인은 아직 `PENDING`이다. 일반 승인만 남기면 수행계획 승인으로만 처리하고 실행은 Interactive로 전환한다.
