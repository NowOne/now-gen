# #214 최종 결과보고 — 파일 서비스 운영 준비 차단 항목 개선

**승인된 로컬 구현 Stage 1~4 완료 · 최종 결과 승인 대기.** 관리자 기본 파일 API를 안전하게 비활성화하고, 활성 조합의 인가·응답·저장 실패 계약을 검증했다. 신규 운영 백엔드는 제공하지 않으므로 실제 파일 서비스 가동 가능 또는 운영 적합으로 판정하지 않는다.

## 1. 기준과 범위

- GitHub `NowOne/now-msa` [#214](https://github.com/NowOne/now-msa/issues/214) · `m2`(V1.0.0) · `local/task214` · 기준 `0db0adfc85137e383b46259958ebfd7484f078f2`.
- [수행계획 v1](../../plans/2026_12/task_m2_214.md) Stage 1~4, [구현계획 v1](../../plans/2026_12/task_m2_214_impl.md), 소스 변경과 로컬 단계 커밋의 승인 근거는 Workflow State 파일에 기록했다. Stage 1~4는 사전 일괄 승인으로 처리했고, Stage 1 줄바꿈 수정·재실행만 중단 뒤 직접 승인받았다.
- Hyper-Waterfall·Skill Router로 승인/중단을 관리하고, `verification-planning`의 격리 경로와 `java-coding-standards`를 적용했다. 모듈·관리자 회귀 검증과 변경 파일·계약의 소스 검토를 수행했다.

## 2. 완료 결과

| 단계 | 결과 | 보고서 · 커밋 |
|---|---|---|
| 1. 활성화·인가 | 기본 파일 라우트를 비활성화했다. `file-http` 프로필에서는 지정된 비스텁 서비스와 객체 인가 정책을 요구하고 관리자 권한·CSRF 경계를 유지한다. 공개 `/hi/**` 정책은 바꾸지 않았다. | [Stage 1](../../working/2026_12/task_m2_214_stage1.md) · `901854fd2` |
| 2. 응답·썸네일 | 미검증 원본은 바이트를 유지한 다운로드로 제공하고 직접 스트림은 415로 거부한다. 로컬 썸네일은 생성 경로·실제 파일·JPEG 헤더를 검증하고, 정상 부재에만 기존 대체 이미지를 사용한다. | [Stage 2](../../working/2026_12/task_m2_214_stage2.md) · `7a6612c80` |
| 3. 실패 보상·삭제 | 웹 저장 후속 단계가 실패하면 요청 산출물만 정리하고 예외 원인을 보존한다. 서비스 삭제 계약은 물리 삭제 실패 시 재시도에 필요한 메타데이터를 유지하고, 컨트롤러는 유효한 완료 결과만 성공 응답으로 처리한다. | [Stage 3](../../working/2026_12/task_m2_214_stage3.md) · `4a8036578` |
| 4. 격리 조합 | 실제 임시 파일과 테스트 전용 서비스로 등록→비동기 다운로드의 바이트 일치→삭제→재조회 404를 확인했다. 관리자 앱의 대체 JPEG 응답도 확인했다. | [Stage 4](../../working/2026_12/task_m2_214_stage4.md) · `60902dc87` |

## 3. 최종 검증

- [아래 결합 Gradle 명령](#검증-근거)의 최종 실행 종료 코드 **0**, `task214-stage4-test.log`. 관리자 선택 테스트 **26건** 및 Spotless를 실제 실행해 성공했다. 모듈 테스트 **19건** 및 Spotless는 Stage 3 이후 해당 모듈에 변경이 없어 Gradle `UP-TO-DATE` 결과와 동일 JUnit XML을 재사용했다. 총 **45건 통과**, 실패·오류·건너뜀 **0**. 최초 관리자 기준선의 `/hi/**` 기대 불일치 2건은 최종 0건이다. 전체 모노레포 테스트를 실행한 것은 아니다.
- `git diff --check` 및 단계별 정확한 변경 경로 대조 통과. 기준 커밋 대비 변경 파일 21개, Stage 커밋 네 개와 최종 문서 커밋 한 개로 Batch의 허용 파일·커밋 예산 안이다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 최종 종료 0, 43,048 노드. 일부 SQL 파서 누락과 구문 추출 경고는 남았으며 HTML은 생성되지 않았다. 그래프 산출물은 커밋하지 않는다.

## 4. 남은 조건과 최종 승인

- 운영용 `FileUploadService`·권한 서비스 연결, 실제 서비스의 DB 트랜잭션과 장애 복구, 운영 배포·브라우저 동작은 범위 밖 또는 미검증이다. 초기 결함 FN-01은 미구성 조합을 안전하게 비활성화한 **완화**이며 운영 영속화 구현을 완료한 것이 아니다.
- 인라인 원본이나 스트리밍 호환을 보존하려면 신뢰 가능한 미디어 계약을 별도로 설계하고 승인받아야 한다. 현재 기본 조합은 해당 기능을 허용하지 않는다.
- 로컬 구현 결과의 **최종 승인**을 요청한다. `local/devel` 통합, push, Issue 종료 및 Worktree 정리는 수행하지 않았으며 각각 별도 승인 대상이다.

## 5. Stage 1 중단 및 재개 이력

Stage 1 첫 검증은 신설 Java 파일 2개의 Spotless 위반으로 종료 1이었다. 즉시 중단했으며, 별도 승인 후 두 파일의 줄바꿈만 정리하여 동일 명령 종료 0과 두 모듈의 Spotless 통과를 확인했다. 아래는 첫 중단 시점의 이력이다. 이후 Stage 1 결과는 [단계 보고서](../../working/2026_12/task_m2_214_stage1.md) 참조.

- GitHub `NowOne/now-msa` [#214](https://github.com/NowOne/now-msa/issues/214) · `m2`(V1.0.0) · `local/task214` · HEAD `0db0adfc85137e383b46259958ebfd7484f078f2`.
- [수행계획 v1](../../plans/2026_12/task_m2_214.md) Stage 1~4 Batch 승인 및 [구현계획 v1](../../plans/2026_12/task_m2_214_impl.md) 승인 후 Stage 1만 실행한 시점이었다. 당시 상태는 `STAGE_IMPLEMENTING`, `hold=BLOCKED`였고, 완료 및 커밋된 Stage는 없었다.
- 파일 기본 비활성, `file-http` 프로필·명시적 서비스/인가 정책을 요구하는 조립, 관리자 권한 및 객체 접근 검사를 구현한 Stage 1 변경 6개 Java 파일을 Worktree에 미커밋으로 보존했다. 단계별 완료보고서는 생성하지 않았다.
- Hyper-Waterfall·Skill Router로 승인 및 중단 판단, `java-coding-standards`로 Java 변경 검토, 준비 단계의 `verification-planning`에 따라 격리 MVC 검증을 실행했다.

## 검증 근거

```powershell
.\gradlew.bat --offline --console=plain --continue `
  :now-cm:now-cm-webmvc-upload:test `
  :now-cm:now-cm-webmvc-upload:spotlessCheck `
  :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck `
  :now-mvc-server:now-admin-mvc-server:test `
  --tests 'com.nowone.web.mvc.spring.config.SecurityConfigAuthorizationTest' `
  --tests 'com.nowone.web.mvc.controller.Ui25dMultiplayerControllerTest' `
  --tests 'com.nowone.web.mvc.spring.config.FileHttpContractTest' `
  -x :now-cm:now-cm-webui:minifyJS
```

- 종료 **1**. 세션 임시 로그 `task214-stage1-test.log`. 양 모듈의 `build/test-results/test/TEST-*.xml`에서 업로드 4/4, 관리자 인가 11/11, 기존 격리 MVC 4/4, 신규 파일 조합 8/8을 확인했다. 실패·오류·건너뜀 각각 0. 착수 시 인가 테스트의 두 기존 실패는 이 실행에서 재발하지 않았다.
- 실패 태스크: `:now-cm:now-cm-webmvc-upload:spotlessJavaCheck`의 `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/FileHttpActivationGuard.java`; `:now-mvc-server:now-admin-mvc-server:spotlessJavaCheck`의 `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java`.
- 포맷 차이는 두 파일에서 전체 줄의 줄바꿈을 바꾸는 형태다. 두 신설 파일은 LF 전용이고, 기존 비교 파일은 CRLF이며 `core.autocrlf=true`임을 읽기 전용으로 확인했다. 이 원인을 근거로 두 파일만 대상으로 수정할 수 있으나, Batch 중에는 자동 적용하지 않는다. `git diff --check` 종료 0은 Spotless 실패를 대체하지 않는다.
- Graphify는 `GRAPHIFY_VIZ_NODE_LIMIT=0`으로 `graphify update .`를 시작했다. 이후 종료 0, `graph.json` 및 `GRAPH_REPORT.md` 생성, HTML 미생성을 확인했다. 산출물은 커밋하지 않는다.
- 운영 서버·공유 DB·운영 파일 저장소·소스 생성은 실행하지 않았다. 커밋·원격 조작·Issue 수정은 수행하지 않았다.
