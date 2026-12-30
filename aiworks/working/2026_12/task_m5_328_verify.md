# #328 M5 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- 공식 [#320](https://github.com/NowOne/now-msa/issues/320), [#328](https://github.com/NowOne/now-msa/issues/328)의 Batch 진입 전 확인본 및 [수행계획](../../plans/2026_12/task_m5_328.md), [구현계획](../../plans/2026_12/task_m5_328_impl.md) 기준. 최초 승인 ‘#320을 참고하여 #328 BATCH 모드 실행’, Full HIGH·BATCH·M5-01·M5-02a·M5-02b 누적 FINAL 1회차.
- 기준 `16355617a07614a62ac729a1262dea91652742bf`, `local/task328`, `D:/nowworks/wt/task328/now-msa`.
- 검증 HEAD `5006f27cacad0ee0c88bc133689f33fca2ca9b72`, 후보 트리 `6a05c36b7216d90f52c58f3ea305f358301f96ed`. 기준 대비 26개 파일, 3개 단계 커밋, 시작과 종료 시 HEAD·트리 일치, 검증 대상 추적 파일 및 미추적 제품 파일 변경 없음.
- 검증자 `/root/verify328` (구현 미참여 별도 에이전트). 2026-12-18 22:41~22:52 KST, Windows, Node 24.24.0, pnpm 10.34.10, Java 25, Python 3.11, Playwright Core 1.56.1·Chrome 159.0.8154.108. 임시 H2·루프백 JAR에서만 쓰기 검증. 서버·DB·Schema·원본 base·원격 이력 및 승인 상태 변경 없음.

### 2. 수락 조건과 설계 검토

| ID | 요구사항·설계 | 코드·테스트 | 독립 확인 결과 | 판정 |
| --- | --- | --- | --- | --- |
| M5-01 | 허용 사용자 선택·상세·취소·재열기·초점·기존 조회 | `membership.ts`, `user-picker.ts`, `membership-user.graphql`, `user-picker.test.ts`, M5 브라우저 probe | 서버 페이지 단위 활성 필터, 허용범위 검증, 확정 userOid 상세 조회, 사용자 목록/상세 ID 구별 및 기존 비활성 상세 허용 확인. 실제 root·app에서 취소·재열기·초점 복귀·390px·ko/en·6명 유지, M4 조회 회귀 6→1→0→6 및 제한 계정 사용자 목록 거부 확인. | PASS |
| M5-02a | 일반 소속 등록·수정, 관계 식별자, 사용자 고정·서버 중복/권한·응답 유실 | `membership-editor.ts`, `membership-write.ts`, `membership-write.graphql`, `membership-write.test.ts`, M5 브라우저 probe | 선택 부서/사용자 OID 고정·orgYn=N·시작 시각, 수정 `oid`/직무만 전송, 쓰기 버튼 동기 차단, 성공 또는 동일 관계 OID 재조회로 판정. 실제 root·app 각각 추가 2클릭/요청 1, 서버 커밋 후 응답 단절 체결·재조회, 직무 수정, 중복 요청 거부 및 쓰기 권한 거부·계정/다른 소속 불변·감사 처리자·대표 변경 이력 증가 0 확인. | PASS |
| M5-02b | 관계 OID만 해제·계정 보존·권한·취소·응답 유실·재클릭·복구 | `membership-editor.ts`, `membership-write.ts`, `membership-write.test.ts`, M5 브라우저 probe | 현재 관계 소유자·부서·활성 상태 대조. 실제 root·app 취소 요청 0, 2클릭/해제 Mutation 1, 기존 관계 OID만 전달, 비활성 재조회 성공·계정 및 다른 소속·감사/대표 이력 보존, 권한 거부 관계 불변, 시험 관계 활성 0 복구. nullable 이전 소속 및 이미 비활성 관계 쓰기 생략 단위검사 확인. | PASS |

승인 경로 26개와 단계별 검증 후보를 전수 대조했다. 기존 M4 및 Vite 회귀에서 추가 Dialog와 이름 중복을 해결하는 대상 한정만 변경했으며 기존 조회 조건과 데이터 단언을 유지했다. 서버 DTO/Schema는 기존 관리자 SDL 기반 코드 생성 검사에서 일치했다.

### 3. 검사와 회귀 비교

| 구분 | 실제 명령·방법 | 종료 코드 | 통과 | 실패 | 건너뜀·누락 | 근거·판정 |
| --- | --- | --- | --- | --- | --- | --- |
| 필수·독립 | `git diff --check 16355617a..HEAD`, 인덱스/작업 트리·커밋 해시 확인 | 0 | 일치 | 0 | 0 | 시작/종료 동일 PASS |
| 필수·독립 | `pnpm run typecheck`, `lint`, `format:check`, `test`, `build`, `build:sample`, `test:consumer` | 0 | 65/65 Vitest, 7명령 | 0 | 0 | 고정 도구, 독립 JS/TS 소비 PASS |
| 필수·독립 | `gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests '*M4ViewTest' --tests '*NowJsViteJarTest' --rerun --init-script aiworks/working/2026_12/task_m4_327/fixture.gradle --offline --console=plain` | 0 | 2/2 | 0 | 0 | M4_STAGE=app, M5_STAGE=3. `build/327/run-12059569911230253261/{root,app}.json`; `build/328/restore-verify/jar.json` 에러/실패 자산/네트워크 오류 0. PASS |
| 필수·독립 | `python -B project-test e2e hr --offline` | 0 | 1/1 | 0 | 0 | `build/test-evidence/20261218-224929-04e0f9bf/summary.json`; HR 브라우저 PASS |
| 필수·독립 | `python -B project-test e2e a2ui --offline`, `node scripts/export-a2ui-catalog.mjs --check` | 0 | 1/1, 61화면 | 0 | 0 | `build/test-evidence/20261218-225002-fdcf8049/{summary.json,a2ui/trace.json}`; 카탈로그 PASS |
| 필수·독립 | `python -B scripts/check-docs.py` | 0 | 233p, 7626 links | 0 | 0 | errors=0 PASS |
| 필수·독립 | Python zipfile/sha256으로 `build/328/{base,sample,app}.jar`와 독립 app build 비교 | 0 | 공통 544 파일 해시 동일, 선택 자산 0/3/4, 최신 app 독립 build JS/CSS/manifest 동일, `build/327/app.jar` 동일 | 0 | 0 | 기본·표본·앱 복원 evidence `build/328/restore-{base,sample,app-final}/jar.json` 대조, 앱 직접 재실행 PASS |
| 필수·주관자 실행·독립 확인 | `python -B scripts/quality/waterfall.py final --base 16355617a07614a62ac729a1262dea91652742bf --domain all --offline` | 0 | full1/full2 각각 1128, Python 85, contracts 14, boundaries 10, probes 68 | 0 | 0 | `aiworks/quiality/2026-12-18/hyper-waterfall/21-42-02_all/2026-12-18_22-46-55_final/evidence.json` 전체 검사 판정 PASS, 대상 HEAD/tree·before/after 일치 |

기준선 `21-42-02_all/2026-12-18_21-43-53_baseline/evidence.json`의 1128 테스트 ID별 상태를 FINAL full1/full2의 사례 사전과 독립 Python 비교하여 값까지 전부 동일함을 검증했다. 3개 stage `21-59-50`, `22-19-34`, `22-40-49`의 quick/gate/boundaries/architecture 각각 0/PASS 및 후보 트리를 확인했다. Graphify 갱신 근거 53,386 노드·135,862 간선 확인.

### 4. 결함과 재검증

| 결함 ID | 심각도·차단 여부 | 위치와 재현 방법 | 기대값·실제값 | 이전 회차 대비 결과 |
| --- | --- | --- | --- | --- |
| 없음 | 차단 없음 | 전체 diff 및 실제 JAR 기반 수락 조건 독립 재현 | 요구별 결과 일치 | 최초 회차 |

### 5. 추가 테스트와 미검증 항목

독립 JAR ZIP 비교, 반복 full1/full2·baseline 사례 ID 대조를 추가 실행했다. 독립 필수 검사는 전부 수행되었으며 적용 대상에서 미검증 조건은 없었다. 실 쓰기 데이터는 테스트 fixture 전용이고 운영 배포 및 DB 조작은 승인 범위 밖이다.

### 6. 회차 판정

- 검증 HEAD 5006f27cacad0ee0c88bc133689f33fca2ca9b72 · 트리 6a05c36b7216d90f52c58f3ea305f358301f96ed
- 판정 PASS

전체 M5 수락 조건·단계/최종 품질 검사·독립 재실행·기준선 대조를 통과했다. 검증 대상 유지 여부를 주관자가 최종 승인 요청 전 다시 확인한다.
