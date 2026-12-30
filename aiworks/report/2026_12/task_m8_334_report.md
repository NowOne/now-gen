# #334 M8 전 now-js 안정화 결과

동일 세션에서 부서 사용자 화면으로 돌아오면 편집과 저장 확인이 이어진다. 접근을 잃으면 화면을 비우고 다시 열도록 안내한다. Chrome의 실패 재현과 격리 관리자 JAR의 권한·쓰기·복원 검사를 대조했다. 독립 FINAL 1회차에서 확인한 결함 3건을 보완했고 2회차 판정은 **PASS**다. 최종 승인과 통합은 대기 중이다.

[상위 #320](https://github.com/NowOne/now-msa/issues/320) · [작업 #334](https://github.com/NowOne/now-msa/issues/334) · [후속 #331](https://github.com/NowOne/now-msa/issues/331) · V1.1.0 · Full HIGH BATCH

[수행계획](../../plans/2026_12/task_m8_334.md) · [구현계획](../../plans/2026_12/task_m8_334_impl.md) · [독립 검증](../../working/2026_12/task_m8_334_verify.md)

## 범위와 실행 결과

`local/devel`의 `2493aa3da`에서 `local/task334`를 분기했다. 추가 승인에 따라 관리자 세션 조회 경로와 A2UI 템플릿, 관련 회귀 시험을 변경했다. DB·스키마·배포 변경은 없다. 업무 권한 확인은 요청하는 메뉴와 GraphQL 작업 각각에서 유지한다. 운영 데이터나 외부 AI 서비스는 사용하지 않았다.

| 단계와 근거 | 같은 입력의 변경 전 | 변경 후 |
|---|---|---|
| [1단계 R1](../../working/2026_12/task_m8_334_stage1.md) · f3b93cbd4 | ① 입력 소실 ② 저장 확인 중단 ③ 미확정 상태에서 재제출 가능 | 편집값과 저장 확인 유지, 미확정 잠금 유지, 자동 재전송 0 |
| 1단계 R2 | ④ A로 바꾼 뒤 B가 확정됨 ⑤ 미제출 J2로 재조회 | A 명시 확정, 행 C의 상세·초점 확인. 저장 후 입력 J2와 조회 J1 유지, 다음 제출 J2 |
| [2단계 R3](../../working/2026_12/task_m8_334_stage2.md) · b4d780713 | 목록·복귀 때 HR HTML 2·7회 | 공통 세션 JSON 각 2회, HR HTML 0, GraphQL 각각 1·3회. 복귀 중 결과를 표시하지 않는 읽기만 묶음 처리 |
| [3단계 R4](../../working/2026_12/task_m8_334_stage3.md) · ee7f876eb | ⑥ 빈 스키마로 통과 ⑦ properties만 있으면 예외 ⑧ 부서 Grid를 Tree로 표시 | 두 오류 모두 INVALID_CATALOG, 선언대로 Grid 두 개 및 열·연결 조건 대조 |
| 3단계 R5 | ⑨ 한 입력에 초안 두 번 저장 | 한 번 기록. 최신 본문과 Revision 복원, 저장 실패 시 편집 유지. 같은 페이지 검사와 Tree 접근성 이름 설정만 공통화 |

[부서 화면](../../../now-ui/now-js/src/domains/hr/department-users.ts)은 저장 후 기존에 제출한 조회 조건으로 목록을 갱신한다. [사용자 선택](../../../now-ui/now-js/src/domains/hr/user-picker.ts)은 목록 선택이 바뀌면 이전 상세 확인을 취소한다.

```diff
 scope.listen(list, 'change', () => {
+    stop();
+    status('');
     confirm.disabled = !candidates.some((row) => row.oid === list.value);
```

### 독립 검증 후 보완 · d08af4e74

1회차에서 열 규칙과 등록 화면, 필드 메타데이터가 빠진 카탈로그의 처리 오류를 확인했다. 재현 시험을 6개 추가하고 문서를 읽기 전에 필수 규칙과 참조를 확인하도록 했다. 기존 게시 화면은 비루트에서 `admin.js`에 컨텍스트 경로를 붙이지 않아 HTTP 404로 멈췄다. [템플릿](../../../now-cm/now-cm-webui/src/main/resources/templates/a2ui/admin.html)의 공통 URL 표현식 한 줄을 고쳤다. [M6 시험](../../working/2026_12/task_m6_329/probe.cjs)에서 루트와 `/case`의 GET·AJAX가 모두 올바른 주소를 한 번씩 지정하고, 이전 Revision 복원 후 소속 6명이 표시됨을 확인했다.

### 세션·권한 대조

| 대상 | 확인한 결과 |
|---|---|
| [세션 증명](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/AdminSessionController.java) | 로그인 사용자·회사·시각과 재로그인 구분값, CSRF 헤더명과 토큰만 전송. 원본 SID 제외. no-store |
| 격리 JAR /proof | HR 메뉴만 비활성화. 공통과 am-menu 증명 및 허용 HTML 200, HR 증명 403 빈 본문, 로그아웃 후 인증 화면으로 302 |
| 과거·현재 HR HTML | #330 통합 JAR 및 현재 선택 JAR에서 모두 500, 마운트 0. 기존 ACCESS_DENIED HTTP 상태 매핑은 별도 검토 대상 |
| M7 실제 JAR | 회사 전환 후 기존 응답 폐기, 복제 탭과 로그아웃, 뒤로 가기 및 복원, AJAX, 자산 실패 복원. GraphQL 403은 브라우저로 주입 |
| 모의 응답 및 실제 Chrome | 탭 숨김·복귀와 연속 이벤트, 401 만료 및 대기 중 쓰기와 실패를 대조. 목록은 기준 62ms, 최종 70ms. 복귀는 기준 168ms, 최종 167ms로 150ms 고정 대기를 포함한다. 1회 관찰이므로 운영 속도 개선으로 해석하지 않는다 |

## 재현 및 검사

- [회귀 시험](../../working/2026_12/task_m8_334/probe.cjs)은 Node 24·playwright-core·Chrome 설치 환경에서 저장소 루트 기준 `node aiworks/working/2026_12/task_m8_334/probe.cjs`로 실행한다. 브라우저 강제 포커스만 시험 프로세스에서 해제한다. 최종 26건 확인. 9개 실패 조건과 정상 대조군은 단계별 근거에 기록했다.
- pnpm codegen:check, typecheck, lint, format:check, test, build, build:sample, test:consumer 모두 통과. Vitest 97 → 109, 서버 MockMvc 3/3 및 Spotless 통과. 카탈로그 61화면과 문서 검사 통과. Graphify AST 경고는 3단계 기록을 참조한다.
- 실제 임시 H2의 추가·수정·해제를 관계 OID로 확인했다. 감사 처리자, 다른 소속과 계정 보존, 대표 변경 이력 증가 0 확인. 일반 이벤트 전체 발행 건수로 확대 해석하지 않는다. HR·A2UI·tenant E2E 각 1건 통과. Studio 이전 Revision 복원 및 모의 AI 읽기 전용, 390px·키보드·한영 전환 통과. M6 회귀 시험에서 두 Grid의 행을 구분해 소속 표 6명과 부서 표를 따로 확인했다.
- 기본·표본·선택 JAR을 분리해 선택 자산 0·3·5개, 기존 base 535개·JS 4개·HR 템플릿 해시 일치를 확인했다. 소스맵 4개는 절대 작업 경로만 정규화했다. 로컬 근거는 `build/334/v2-assets.json`, `v2-path-*/m6.json`, `v2-m71`~`v2-m73`, `v2-permission`, `previous`, `v2-smoke-*`에 보관한다.
- 전체 도메인 단계 검사마다 quick 333건, gate 580건, 경계 10건, 아키텍처 3건이 통과했다. 누적 검사에서 Python 85건, 계약 14건, 경계 10건, 표본 68건이 통과했다. 전체 테스트 1,128건을 두 번 실행해 기준선과 ID·판정이 모두 일치했다. 실패·건너뜀 0건. 독립 검증자는 별도로 JUnit 19건과 카탈로그 정상·손상 8건을 비롯한 필수 검사를 직접 실행했다.
- `python -B scripts/quality/waterfall.py report --base 2493aa3dad5da038b04a6ae286d849fb28c6fb7b --domain all --offline --verify aiworks/working/2026_12/task_m8_334_verify.md`로 2회차 판정을 연결했다. 로컬 대시보드는 `aiworks/quiality/2026-12-19/hyper-waterfall/10-01-15_all/index.html`에 있다.
- 비루트 로그인 시 기존 favicon 404를 확인했다. 업무 자산 실패는 없었다. 기본 JAR 복귀 시험은 최초 실행 인자 오류를 바로잡아 스크립트 기준대로 루트에서 수행했고, 표본과 선택 JAR은 /sample에서 확인했다.

## 복구와 다음 결정

회귀가 발생하면 선택 화면 진입을 해제하고 검증한 기본 화면이나 이전 JAR·설정 조합을 사용한다. 미확정 쓰기는 관계와 감사 이력을 확인한 뒤 처리한다. 자동 재전송·데이터 정정은 하지 않는다. Studio는 호환되는 이전 Revision을 선택한다.

BATCH 사용량은 2026-12-19 09:55~10:56 및 11:01~11:42 KST 기준 약 102/120분, 보고 커밋 포함 25/35파일·5/6커밋이다. 추가 승인 대기 시간은 제외했다. 검증한 구현 커밋은 `d08af4e74b13c2316c38c29eff9df3c746cff024`, 트리는 `a8666145b41fb7aaf4bdf0dd05ba0323eea78a9f`다. 이후 변경은 2회차 검증 기록, 할 일, 이 보고서뿐이다.
최종 승인과 로컬 통합 권한을 확인한 뒤 통합 SHA로 재검증한다. 원격 반영·이슈 기록과 종료는 별도 승인 대상이다. 아직 #331에 착수하지 않았다. SSO 실서버 확인은 #320에서 계속 추적한다.
