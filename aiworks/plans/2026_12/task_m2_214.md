---
mode: BATCH
batch:
  approved_stages: 1-4
  scope: 'aiworks/plans/2026_12/task_m2_214.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #214 수행계획서 v1 — 파일 서비스 운영 준비 차단 항목 개선

## 1. 기준 및 목표

- 2026-12-06 · [GitHub NowOne/now-msa #214](https://github.com/NowOne/now-msa/issues/214) · `m2`(V1.0.0) · 담당 `NowOne`.
- `local/task214` · 기준 `local/devel`의 `0db0adfc85137e383b46259958ebfd7484f078f2` · 원본 기준 Worktree `../wt/task214/now-msa`.
- 위험도 **HIGH**, 유형 `BUG_FIX`, `SECURITY`, `TEST`. 공통 웹 모듈, 공개 HTTP 동작, 관리자 서버 인가 정책에 영향을 준다.
- 목표: 미구성 상태에서 파일 API가 노출되지 않게 하고, 연결된 환경의 권한·응답·보상 계약을 외부 시스템 없는 회귀 테스트로 검증한다.
- `approved_stages`는 승인 **요청** 범위다. 현재 일괄 승인·소스 수정·단계 커밋 권한은 모두 대기 중이다.

## 2. 현황과 승인받을 기본안

- 관리자 서버는 공통 컨트롤러와 `now-inter:web-common-impl`을 함께 사용한다. 저장소의 `DefaultFileUploadService`는 TODO 스텁이고 핵심 메서드가 `null`을 반환한다. 공식 이슈와 원본 작업 공간의 평가 보고서 `aiworks/agents/evaluation/reports/projects/now-cm/now-cm-webmvc-upload/2026-12-06.md`(FN-01, SC-01~03, DI-01, TS-01)가 근거이며 보고서를 이 Worktree에 복사하지 않는다.
- **활성화·권한:** 기본 비활성, 파일 기능은 전용 Spring 프로필로 명시 활성화한다. 모듈 기본 컨트롤러의 조립은 이 프로필에서만 허용하며, 활성화 시 스텁이 아닌 서비스 및 인가 구성의 존재가 확인되지 않으면 시작 단계에서 명시적으로 실패한다. 관리자 서버의 파일 라우트는 모두 `ADMIN`으로 보호하며, 공개 링크 예외는 넣지 않는다. 격리 검증에 사용할 승인 객체는 테스트 서비스가 결정하고, 실제 업무 구현도 요청 메타데이터가 아닌 신뢰 가능한 주체로 객체 접근을 결정해야 한다. 인가 전달 경계가 안전하게 구성되지 않은 경우에도 활성화하지 않는다.
- **설정·호환성:** 기본 경로와 기존 성공 응답 형식은 보존한다. 보안 정책에 포함됨을 보장할 수 없는 사용자 지정 매핑은 활성화 구성에서 거부한다. 실제 사용자 지정 라우팅 지원과 공개 링크는 범위 밖이다. 파일 서비스를 제공하지 않는 다른 소비 앱에서 기본 컨트롤러가 자동 노출되지 않는 점은 의도된 변경이다.
- **미리보기·썸네일:** 원본의 요청 MIME 또는 메타데이터만으로 인라인·스트리밍 허용을 결정하지 않는다. 기존 서버 생성 JPEG처럼 검증 가능한 안전한 산출물만 인라인으로 제공한다. 원본은 안전한 유형 증명이 없는 경우 다운로드로 제한하고, 스트림은 지원·검증된 콘텐츠만 제공한다. 새 이미지·문서 형식 검증기, 트랜스코더 및 공개 미디어 공유는 추가하지 않는다. 썸네일 경로는 기존 실제 경로 검증을 재사용한다. 정상적인 썸네일 미생성·루트 안 부재는 기존 대체 이미지 정책을 사용하고, 루트 위반·비정규 자원은 오류로 거부한다.
- **저장·삭제 보상:** 원본 이동 후 후처리·등록이 실패하면 해당 요청 소유 산출물만 정리하고 원래 예외를 보존한다. 물리 삭제 실패를 성공으로 보고하지 않고, 재시도에 필요한 메타데이터가 실제 서비스 계약에서 유실되지 않는 방향을 택한다. 신규 백엔드·영속 재시도 큐는 도입하지 않으며 실제 커밋 경계나 장애 복구를 검증한 것으로 보고하지 않는다.
- **운영 기능과 격리 테스트 구분:** 이번 계획은 기본 조합의 안전화와 연결 계약 검증이다. 활성 조합의 등록→조회→삭제는 `@TempDir`와 동작하는 테스트 전용 서비스로 검증한다. 저장소에 없는 신규 운영용 FLM 구현·운영 DB 연동은 다루지 않는다. 따라서 FN-01은 기본 조합 안전화로 **완화**하고, 실제 배포 파일 서비스 제공은 별도 승인과 검증 전까지 미완료로 남긴다.

## 3. 수락 조건

1. 비활성 조합에서 파일 라우트가 등록되지 않는다. 활성 조합에서 유효한 서비스나 인가 구성이 없으면 안전하게 실패하며, 준비된 격리 조합에서는 등록→원본 바이트와 일치하는 조회→삭제가 동작한다.
2. 익명·비관리자와 객체 권한이 없는 관리자에게 파일 작업을 허용하지 않으며, 거부 시 원본 읽기·쓰기·삭제가 호출되지 않는다. CSRF 및 파일 외 기존 관리자 권한 정책은 유지한다.
3. 검증된 썸네일만 인라인으로 제공되고, 정책으로 허용되지 않은 원본 형식은 안전한 다운로드 또는 거부로 처리한다. 정상 썸네일과 대체 이미지 동작을 보존하면서 루트 격리 위반은 반환하지 않는다.
4. 격리된 저장 후속 단계·삭제 오류에서 파일 정리, 원인 보존, 실패 응답 및 재시도에 필요한 상태 보존을 검증한다. 업무 메타데이터·운영 복구는 범위 밖임을 결과에 기록한다.
5. 모듈 테스트·Spotless와 격리 MVC 조합 테스트가 통과하고 단계별 명령·종료 코드·JUnit XML·미실행 사유를 기록한다.

## 4. Batch Stage 1~4

| Stage | 범위 | 검증 및 담당 |
|---|---|---|
| 1 | **활성화·인가:** 기본 비활성, 실서비스/인가 요건, 관리자·객체 권한 경계 적용. | 작업 담당자가 격리 컨텍스트에서 기본 비등록·구성 누락·허용/거부·저장 작업 미호출을 검증. |
| 2 | **콘텐츠·경로:** 원본 및 생성 썸네일의 응답 정책, 실제 저장 경로 검증, 안전한 대체 동작 적용. | 작업 담당자가 임시 파일과 허용·비허용 응답 계약으로 검증. 외부 대상 실험은 하지 않음. |
| 3 | **실패 처리:** 등록 전후 산출물 정리 범위와 삭제 실패 응답·재시도 계약 정립. | 작업 담당자가 통제 가능한 실패 대역과 임시 디렉터리에서 바이트·파일 상태·예외 원인·실패 후 호출 계약을 검증. |
| 4 | **조합 계약 및 회귀:** 관리자 최소 MVC/보안 체인에서 등록→조회→삭제 및 보안·응답 계약 회귀 확인. | 최종 검증 담당자가 확정된 상태의 정적 범위 검사, Gradle 검증 및 테스트 XML을 한 번 확인하고 단계·최종 보고서에 근거 기록. |

단계당 로컬 커밋 1개 및 최종 보고 커밋 1개를 기본안으로 한다. 별도 구현계획, 소스 수정, 단계별 로컬 커밋의 명시적 승인 뒤에만 Stage를 시작한다.

## 5. 예상 영향 범위 및 허용 파일

아래는 최대 허용 목록이다. 새 파일 경로도 고정한다. 구현계획서에서 단계별 소유권을 확정하며, 기존 운영 의존성·버전이나 이 표에 없는 파일은 변경하지 않는다.

| 용도 | 허용 파일 |
|---|---|
| 공통 파일 HTTP | `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileUploadController.java`, `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileDownController.java`, `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java`, `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileDownController.java`, `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileStreamController.java` |
| 서비스·조립 계약 | `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/FileUploadService.java`, `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/FileUploadInfo.java`, `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/FileHttpActivationGuard.java`(신설 후보), `now-inter/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java`, `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java` |
| 모듈 테스트 | `now-cm/now-cm-webmvc-upload/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadControllerTest.java`, `now-cm/now-cm-webmvc-upload/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileDownControllerTest.java`(신설 후보) |
| 관리자 조합 테스트 | `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/SecurityConfigAuthorizationTest.java`, `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java`(신설 후보) |
| 작업 문서 | `aiworks/todos/2026_12/todo_20261206.md`, `aiworks/plans/2026_12/task_m2_214.md`, `aiworks/plans/2026_12/task_m2_214_impl.md`, `aiworks/working/2026_12/task_m2_214_stage1.md`, `aiworks/working/2026_12/task_m2_214_stage2.md`, `aiworks/working/2026_12/task_m2_214_stage3.md`, `aiworks/working/2026_12/task_m2_214_stage4.md`, `aiworks/report/2026_12/task_m2_214_report.md` |
| 워크플로우 상태 | `.scratch/workflow/state/task_github_214.md`(로컬, Git 제외) |

업무 DBML·스키마, 운영 프로필 설정 및 배포 변경, UI, 전면 라우트 개편, 첨부 미디어 식별자나 업로드 상한 정책 개편, 전체 빌드, 의존성 변경은 범위 밖이다. 기존 서비스 메서드와 HTTP 응답 형식의 호환성이 깨지거나 새 공개 API가 필요해지면 확장하지 않고 재승인을 요청한다.

## 6. 검증·중단·복구

- 구현계획 승인 전 후보 검증 경로의 태스크 그래프를 드라이런으로 확인한다. 동일 Worktree에서 회귀 기준선을 확보한다. 원본 평가의 모듈 테스트 4건 통과는 참고이며 이 Worktree의 실행 결과가 아니다.
- 모듈 후보: `.\gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc-upload:test :now-cm:now-cm-webmvc-upload:spotlessCheck`. 관리자 서버는 실제 `SecurityConfig`를 제한된 MVC 컨텍스트에 등록하는 기존 `Ui25dMultiplayerControllerTest` 패턴을 참고해 `SecurityConfigAuthorizationTest` 및 신설 `FileHttpContractTest`만 실행 후보로 한다.
- 관리자 테스트 필터는 타 테스트 실행 범위만 줄이며 테스트 컴파일과 의존 리소스 태스크를 제거하지 않는다. `now-cm-webui`의 리소스 재생성 경로를 드라이런으로 확인해 재생성 없이 안전하게 실행되는 조합만 승인 대상으로 삼는다. 검증 명령이 안전하지 않거나 격리 기준선을 얻을 수 없으면 미실행을 기록하고 Batch 구현으로 진입하지 않는다. 운영 DB, 실제 서버 기동, 전체 테스트, `GenTest`, `spotlessApply`는 실행하지 않는다.
- `git diff --check`, 허용 파일 및 XML을 단계별로 검사한다. 승인된 소스 변경 뒤 Graphify는 저장소 규칙에 맞춰 HTML 없이 갱신하고, 산출물을 승인 없이 커밋하지 않는다.
- 실패·범위 이탈·새 미결 결정·예산 초과·파괴 조작·외부 연동·사용자 변경 충돌이 발생하면 `hold=BLOCKED`로 중단한다. 미완료 Stage는 커밋하지 않는다. 복구는 승인된 Stage 커밋 단위로 검토하고 운영 데이터·원본 작업 트리에는 손대지 않는다.

## 7. Skill 및 승인

- 실행: Hyper-Waterfall(상태·승인), Skill Router(`HIGH` 분류), `verification-planning`(격리 증거 경로), `worktrees`(승인된 작업 공간 분리; 저장소의 경로 규칙 우선). `java-coding-standards`, `tdd`, `code-review`는 구현·검토 단계 후보이며 이번에 소스에 적용하지 않았다.
- 기준: `AGENTS.md`, `docs/manual/architecture.md`, `docs/manual/source-generation-workflow.md`, `GLOSSARY-MAP.md`, `docs/db/dbml/flm.dbml`; 공통·인터·서버의 지도상 경로 `now-cm/GLOSSARY.md`, `now-inter/GLOSSARY.md`, `now-mvc-server/GLOSSARY.md`는 확인되지 않았다. UI 변경이 없어 WebUI 설계 변경은 없다.
- **이 작업은 Batch 모드로 진행됩니다. Stage 1~4 까지는 자동 승인되므로, 이 계획서를 승인하시면 해당 범위가 사전 일괄 승인됩니다. 통합(merge·push)과 Issue 종료는 별도 승인 대상입니다.**
- 위 문구의 자동 승인 효력은 수행계획 v1을 Batch로 명시 승인하고, 별도 구현계획·소스 및 단계 커밋 승인을 받은 뒤 강제 중단 조건이 없는 경우에만 발생한다. 이 계획의 기본안을 수정하려면 승인 전에 범위를 다시 확정한다.
