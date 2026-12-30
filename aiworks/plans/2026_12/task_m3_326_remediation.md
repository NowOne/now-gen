---
mode: BATCH
batch:
  scope: '이 문서 §2'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 DDL·소스 생성·원격 반영·병합·최종 승인 없는 공식 이슈 종료'
---
# #320·#326 M0~M3 독립 재검증 개선 수행계획

## 1. 승인과 근거

작업지시자 최초 승인 원문 — “그럼 #327은 보류하고, 발견된 개선 사항을 모두 반영하는 작업을 BATCH 모드로 진행해줘. 수정 후 전체 독립 검증도 다시 수행해줘.” 이전 독립 전체 평가 `now_js_m0_m3_independent_review_20261218.md`의 V326-01~07을 대상으로 한다. 공식 #320~#327 본문·댓글 스냅샷 `/tmp/remediate326-{320..327}.json`. 기준 `a614cf8c936145b6ad95c72a96144e0aa87f0f2e`, Full HIGH, BATCH. 기본 제한은 Batch 운영 규칙에서 자동 적용한다. #327은 별도 보류 상태다. 공식 이슈 정합화는 V326-06의 상태 승인에 연결하여 최종 승인 시 적용한다.

## 2. 허용 범위

- `now-ui/now-js/package.json`, `pnpm-lock.yaml`, `tsconfig.json`, `README.md`, `index.html`, `src/i18n/`, `src/domains/hr/messages/`, `src/domains/hr/messages.ts`, `src/main.js`, `src/department-users.js`, `src/department-users.html`, `src/style.css`, `src/storage/cache.ts`, `src/storage/cache.test.ts`, 관련 공개 타입·기존 소비 예제 및 테스트. 신규 i18next 의존성은 기존 관리자 사용과 동일 25.0.2 고정, 기존 의존성 버전 변경 없음.
- `now-cm/now-cm-webui/nowjs-vite.gradle`, `now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs`. 실제 관리자 선택 JAR과 테스트 입력을 검증한다.
- `aiworks/working/2026_12/task_m3_326/`의 테마·언어·독립 실행 회귀 검사, 이번 수행·구현계획, 단계·독립·최종 보고서, 동일 일자 TODO 및 `docs/reference/now-js-migration.md`, `docs/reference/now-js-hr-baseline.md`, `docs/prd/now-msa/STATUS.md`에 현재 증거 연결. 기존 base 535·dist/js·서버/DB/Schema 보존.
- V326-06 공식 이슈 정합화 초안 및 승인 후 #321~#324 세부 체크·#323 상태, #320 진행 근거, #327 보류 근거를 갱신. 공식 데이터는 BATCH 중 직접 변경하지 않고 결과와 최종 승인 대기 상태를 기록한다.

## 3. 단계 및 수락 조건

1. V326-01~03. 명시 호스트 테마 우선, OS만 있는 독립 실행까지 네 가지 조합 및 Dialog의 키보드 대비. i18next 독립 인스턴스와 공통·오류·HR JSON 네임스페이스, 기존 키·값·ko/en·치환·누락·언어 상태 유지. 루트 접근성 이름 제목 연결. 실제 RED/GREEN 및 M2/M3 회귀.
2. V326-04. JSON 호환 입력만 성공 처리하고 실제 값 보존, 함수·심볼·NaN·중첩 undefined·순환·비표준 값 거부. 현재 소유자·TTL·기존 정상소비와 인증/테마 보존. 향후 M4 연결 시 요청 소유자 고정 확인 조건 기록.
3. V326-05~07. 기본/선택 매핑을 실제 서버와 같은 범위에서 읽고 61개와 레지스트리 양방향 일치·중복 검증, 공식 A2UI 회귀 PASS. M0 대응표에 5건 실측 근거 연결, 승인용 공식 이슈 정합화 초안 및 #327 보류 기록.

## 4. 검증과 복원

변경 전 전체 품질 기준선 및 이전 독립 FAIL 근거, 각 단계 RED/GREEN·package 검사·quality waterfall stage. FINAL all 도메인 quality waterfall, 독립 검증자는 실제 기본→앱→표본→동시→기본 JAR, 7개 브라우저 진입, M2/M3 및 새 테마/언어, 실제 #322/#323 복원, HR·공식 A2UI, 535 원본·기존 JS 해시·문서·Graphify를 재확인한다. 검증 기록 `aiworks/working/2026_12/task_m3_326_verify.md`에 기존 검증 회차를 보존하고 후속 회차를 추가. 전체 제품 후보와 기록을 구분한 단계 커밋으로 복원 가능. 사용자 최종 승인 이후 통합·이슈 갱신.
