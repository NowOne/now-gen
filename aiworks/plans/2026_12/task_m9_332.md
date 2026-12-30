---
mode: BATCH
batch:
  scope: '§2 허용 파일'
  budget:
    max_minutes: 200
    max_files: 40
    max_commits: 8
  forbidden: '운영 DDL · Issue 조작 · push/merge · 승인되지 않은 배포'
---
# #332 M9 전문 기능과 UI25D 수행계획 (Full HIGH)

[공식 Issue](https://github.com/NowOne/now-msa/issues/332), [상위 #320](https://github.com/NowOne/now-msa/issues/320), [#331 통합 결과](../../report/2026_12/task_m8_331_report.md). 2026-12-19 확인. 기준은 dfc71fd0625bb5c8be8de30130367b327b9bb417이다. #331 M8-05a 조회 통합, #325 M2-02, #326 M3-02, #324 M1-03, #330 M7-03b 완료 근거가 #320에 있다. #335~#338 후속 계약은 별도 추적한다.

## 1. 수락 조건과 작업 범위

기본 6개 조건(M9-01a~c, M9-02, M9-04~05)을 단계별 검증한다. 조건부 M9-03a~e는 실제 사용 화면 및 데이터 계약 확인 후에만 진행하며 미확인 항목은 보류한다. FLM 서버 조립·실서비스 및 객체/회사 권한은 Telegram 승인 56ae2ee8-6cf5-47b4-ab12-2e5da5f5e618에 따라 포함한다. 서버 변경은 파일 기능에 한정한다. CMS·UI25D 기존 서버 계약을 재사용한다. 승인 조건은 실제 Uppy 송수신, 취소·재시도, 동일 파일 다중 연결, 권한 회수 후 기존 링크의 본문 미노출, 원문·표시 HTML/Revision 충돌/초안 복구, 장면 종료·재연결과 자산 출처 및 일반 화면 번들 분리이다.

## 2. 허용 파일

- FLM HTTP: `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/FileHttpActivationGuard.java`, `DefaultFileUploadController.java`, `abst/AbstractFileUploadController.java`; `now-inter/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java`; `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/FileHttpConfiguration.java`, `src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java`, `FileHttpConfigurationTest.java`.
- FLM 도메인: `now-flm/now-flm-service-default/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileService.java`, `DefaultFlmAttachService.java`, 대응 단위 테스트 2개, `now-flm/now-flm-inter-default/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileInterService.java`.
- 프런트엔드: `now-ui/now-js/src/app.ts`, `style.css`, `domains/management/cms.ts`, `management.ts`, `management-page.ts`, `management.test.ts`, 신규 `domains/flm/` 및 `ui/file/adapters/uppy.ts`, 해당 단위 시험 파일 및 `domains/management/cms-editor.ts`, 대응 테스트, UI25D의 지연 연결 파일·시험. 기존 base와 dist/js 원본을 보존한다. 선택 JAR 진입에서 필요한 경우 기존 now-js 선택 템플릿과 `adminFlmAttach.html`, `adminFlmFileManager.html`의 선택 분기만 수정한다.
- 이 계획서·구현계획서, 오늘 할 일, 단계별 보고, 독립 FINAL과 최종 결과보고, PRD STATUS/원본 대응 문서, 실제 JAR 브라우저 probe `aiworks/working/2026_12/task_m9_332_probe.cjs` 및 기존 격리 실행기 `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/NowJsViteJarTest.java`. 총 40개 추적 파일·8개 커밋 상한 내에서 단계별 대상 파일을 구현 전에 고정한다. 범위 확대가 예상되면 승인 요청한다.

## 3. 단계 및 검증

| 단계 | 구현·검증 | 복원 |
| --- | --- | --- |
| 1 | M9-01a 실 HTTP 및 Uppy 계약, 임시 업로드 취소/재시도, 제거된 FLM 문서·청크·블록 0 | 임시 자원 정리, 파일/버전 확인 |
| 2 | M9-01b,c 첨부 확정·분리·다운로드/미리보기 권한 회수 | 관계와 원본 보존, 접근 재확인 |
| 3 | M9-02 CMS 편집·원문/HTML·Revision 충돌·입력 복구 | 저장/게시본 비교 및 이전 Revision |
| 4 | M9-03a~e 사용처 판정 및 M9-04 UI25D 실장면 진입/종료 | 장면·자원 복구, 지연 로드 |
| 5 | M9-05 자산 근거 및 전체 실제 JAR, 공식 E2E, 최소·기본·표본·선택 JAR | 원본 535개, 기존 dist/js 4개 해시 및 기존 JAR 복원 |

기준선: 전 도메인 waterfall baseline PASS (18-04-30), Vitest 128/128. 단계별 RED→GREEN, 품질 stage, 후보 tree, 커밋 대조. 최종 waterfall final/report 및 독립 검증 `aiworks/working/2026_12/task_m9_332_verify.md`, 공식 CMS/HR/tenant/A2UI E2E, #334 Chrome 26건, 키보드/390px/ko-en. 최종 승인 이후 통합 권한을 확인한다.

## 4. M9-01b 범위 결정 (Telegram 2026-12-19)

작업지시자는 요청 765ec5ee-150a-44f7-bb1d-8d96e23cbf53에 미디어 연결은 보류하고 독립 가능한 M9 검증을 계속을 선택했다. CMS mediaOid의 고정 버전 식별자, 실제 미디어 확정·동일 파일의 다수 업무 연결 및 업무별 상속 정책은 BLOCKED로 유지한다. 보류는 완료로 집계하지 않는다. M9-01c 일반 파일·폴더/조회·다운로드 권한·파일 독립 API 대조, M9-02 미디어 없는 CMS 원문 편집/Revision/복구, M9-03 사용처 확인, M9-04~05 UI25D 독립 검증은 승인 범위로 이어간다. 서버 권한 판단은 기존 계약과 확인 가능한 객체의 소유자·메뉴 기준을 유지하고 미디어 연결 정책을 임의로 확정하지 않는다.

일반 파일 선택 화면 범위에서 `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/FileHttpBrowseController.java`, `now-ui/now-js/src/domains/flm/file-manager.ts`를 추가한다. 기존 GraphQL 조회 계약의 별도 관리자 용도와 선택 화면의 서버 객체 권한을 구분하고 미디어 연결을 보류한다.

M9-02 Markdown 표시용 렌더러는 설계에 지정된 markdown-it 15.1.1을 CMS 편집 청크에만 추가한다. `now-ui/now-js/package.json`과 `pnpm-lock.yaml`의 신규 패키지·전이 잠금 항목만 허용한다. 기존 의존성의 버전 변경은 없다.

Stage 4는 기존 `ui25d/test.html`에 Stage 3 런타임 선택 분기(`runtime=stage3&nowJsApp=true`)를 추가하고 `now-ui/now-js/src/domains/ui25d/scene-adapter.ts`에서 기존 서버 Stage 9 작성 문서의 stage-marker 행동·표시 콘텐츠를 실제 Stage 3 장면과 연결한다. 기존 일반 장면·기존 페이지 스크립트 및 base 자산은 유지한다. M9-03a~e의 사용처 미확인 근거는 Stage4 보고서에 기록한다.

Stage 5 작업지시자 선택(원래 Codex 채팅, 2026-12-19): 선택 JAR에서 Spineboy 및 관련 런타임을 제외하도록 범위 확대. 예산 40파일·150분·6커밋으로 확대 승인. `now-cm/now-cm-webui/nowjs-vite.gradle` 선택 패키징, 이미 허용된 `ui25d/test.html`과 실제 probe/기존 테스트에 해당 라이선스 제한 샘플 진입 및 직접 자산 제외를 반영한다. 기본·표본 JAR의 기존 Stage6 표본은 이전 승인 로컬 시험 범위에 따라 유지하고, 선택 앱 JAR만 제한 자산을 포함하지 않는다.

선택 앱에서 신규 markdown-it 및 실제 번들 의존성의 라이선스 전문을 Vite 내장 license 산출물로 포함하기 위해 `now-ui/now-js/vite.config.js`에 선택 앱 옵션을 추가한다. 기존 표본 빌드 옵션은 유지한다.
## 5. FINAL 1회차 결함 및 작업지시자 보수 승인

2026-12-19 Codex 채팅 선택: 200분·8커밋으로 확대해 결함 수정 및 FINAL 재검증 계속(40개 추적 파일 유지). 독립 검증자 verify332가 실제 전송 완료/응답 미수신 전 취소 시 알려진 tempId로 조회/정리가 수행되지 않고 재추가에서 새 ID가 부여되는 결함을 재현했다. 물리 파일 선행 삭제 후 DB 실패 시 활성 메타데이터가 남는 문제도 확인했다. M9-01a 보수 범위로 기존 Uppy/첨부 선택 화면·실제 FLM 서비스 및 HTTP 계약 테스트를 수정한다. 기존 DELETE에 임시 그룹 ID를 함께 전달할 수 있도록 `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/FileUploadService.java` 계약 보완 1개를 추가 허용한다. 원격 배포·업무 첨부 확정·정규 파일 삭제·M9-01b 보류는 유지한다.
