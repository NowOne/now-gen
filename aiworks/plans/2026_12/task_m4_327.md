---
mode: BATCH
batch:
  scope: '이 문서 §2'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 DDL·서버 소스 생성·운영 배포·원격 push·최종 승인 없는 통합/종료'
---
# #327 M4 부서 사용자 조회 수행계획

## 1. 재개 승인과 기준

작업지시자 원문 “그럼 #327의 보류를 해제하고, #320과 #327 이슈의 본문과 코멘트를 확인한 뒤 최신 local/devel 기준으로 #327을 BATCH 모드로 진행해줘.” 공식 `github:NowOne/now-msa#327`, 상위 #320, 2026-12-18 조회 `/tmp/task327-resume-{320,327}.json`. #321~326 모두 CLOSED/COMPLETED, #323 복원과 개선/V326-05 공식 A2UI 61개 및 최신 #278 통합 PASS. 공식 재개 코멘트와 작업지시자의 승인에 따라 Full HIGH, BATCH. 이전 중단 시 제품/계획 커밋 없음, 기존 실패한 기준선 결과는 폐기하고 최신 `3ff6a3640428112121d9b14e25cf7c5194951f58`에서 재수집한다. 실행 시간·파일·커밋 기본 상한은 Batch 운영 기준에 따른다.

## 2. 승인 작업 및 허용 경로

- `now-ui/now-js/package.json`, `pnpm-lock.yaml`, `README.md`, 검증용 GraphQL codegen 설정 및 `src/domains/hr/membership*`, `src/graphql-source.js`, `src/generated/graphql/membership.ts`, `src/ui/tree/`, `src/ui/grid/`, 관련 단위 검증. 신규 라이브러리 실제 기존 고정 버전 Wunderbaum 0.14.1, DataTables 3.1.4/Select 4.1.1과 필요한 CSS, `graphql` 16.15.0. 기존 의존성 버전 변경 없음.
- 신규 app `src/app.ts`, 공유 `src/main.js`, `src/department-users.js`(기존 오류 안내 변환 함수 공개·재사용), `src/department-users.html`, `src/style.css`, `src/domains/hr/department-users.ts`, HR ko/en 리소스, 필요한 선택적 웹 산출물 조립 `now-cm/now-cm-webui/nowjs-vite.gradle` 및 `templates/admin/adminHrDeptUser.html`. 기존 JS 표본과 기존 원본/번들 보존, 신규 앱만 M4 읽기 전용 조회. 보조 select는 키보드/좁은 화면에서 동일 선택을 제공하며 중복 조회를 금지한다.
- M4 실제 JAR 독립 검사 `aiworks/working/2026_12/task_m4_327/` (fixture, Java runner, browser probe), 기존 JAR 검증의 실제 신규 앱 경계 반영 필요 시 `scripts/test/nowjs-vite.cjs` 및 기존 M2/M3 fixture의 응답 계약 테스트 보강(기존 단언 유지), `docs/prd/now-msa/STATUS.md`, 수행/구현계획·단계보고·독립보고·최종보고 및 TODO. 파일 범위는 누적 35개 이내로 대조하며 필요한 최소 경로를 선정한다.
- 서버·DB·Schema·원본 base 535경로·dist/js 제품 변경과 원격 반영 금지. 사용자의 #327 재개 요청에 의한 공식 보류 해제 상태 반영을 완료했고 구현 완료 상태는 승인 후 변경한다.

## 3. 수락 조건·단계

1. M4-01 실제 관리자 SDL로 Query 검증, 직접 `oid`, `groupOid`, `userOid`, `jobOid` 구분 및 선택 결과 타입 생성 재현. DEPT/ENABLED 부서 조회와 소속 서버 페이지, 안정 정렬, 정확한 ID·총건수·빈/거부. 이름 표시는 조회값이며 파생 이름 정렬 대신 실제 서버 필드 `jobOid` 및 안정 `oid`를 사용한다. 실제 격리 #322 fixture 연구소 6개와 필터 1개 및 여러 페이지·경계 비교.
2. M4-02 Wunderbaum Tree. 초기 미선택(소속 요청 0), 루트 및 하위 지연 조회, DEPT/ENABLED 고정, 명시 해제→진행 소속 요청 폐기·목록0, 재선택 일회 조회. 같은 노드 중복, 늦은 응답/종료 폐기와 기존 jsTree 테마·LESS 근거 추적. 신규 Tree 자산은 Wunderbaum만 사용한다.
3. M4-03 DataTables serverSide Grid. draw와 0 기반 page, page size, 정렬 허용 필드, 응답 총건수 및 행 ID 일치. 필터 초기화, 마지막 일부 행, 행 선택/해제와 종료, 이전 draw 응답 무효화. 실제 Select 플러그인 등록 주체·이벤트 횟수 확인.
4. M4-04 `hr.departmentUsers` 화면 통합. 왼쪽 Tree+보조 선택, 오른쪽 직무 코드/읽기 전용 Grid. 기존 실행 수명, 필수/readonly/IME/취소/오류/빈, 메시지·Dialog/초점/좁은 화면 유지. M2 소유자 경계: 읽기 요청 화면 scope 및 owner 식별 변화 시 응답 폐기, 업무 데이터 캐시 미사용. 기존·A2UI·표본·신규의 실제 ID 동등성, 직접 GET 및 실제 메뉴 AJAX POST/뒤로/재진입 시 새 root 일회 mount, 이전 요청 취소 및 동일 조작 1회. 선택 플래그 비활성 복원.

## 4. 검증 및 복원

변경 전 quality baseline, 패키지 42/42 및 직전 통합 실제 M0~M3/278 evidence. 각 Stage 실패 테스트→최소 구현→동일 GREEN·회귀·quality stage 및 커밋, 마지막 전체 quality final과 별도 구현 미참여 검증자가 실제 JAR에서 모든 수락 조건, 신규/기존·A2UI·표본, HR E2E, A2UI 공식 61개 및 catalog, #278 기존 권한, 기본·표본·앱 JAR 자산 및 원복을 독립 확인한다. 공식 M0 기준과 과거 A2UI 실패 이력은 보존하며 최신 공식 A2UI 61 PASS를 직접 재검증한다. 독립보고 `aiworks/working/2026_12/task_m4_327_verify.md`. 소스 생성·운영 DB 사용 없음. 최종 승인 후 통합한다.
