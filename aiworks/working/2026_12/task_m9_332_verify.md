# #332 M9 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- [#332 M9](https://github.com/NowOne/now-msa/issues/332), Full HIGH·BATCH, `local/task332`, 구현 미참여 독립 검증자 `/root/verify332`.
- 기준 `dfc71fd0625bb5c8be8de30130367b327b9bb417`, 2026-12-19 20:05~20:13:44 KST, Windows 격리 관리자 JAR. 승인 독립 범위, 미디어·다중 첨부 M9-01b 보류 및 조건부 M9-03a~e 보류 유지.
- 검증 전후 HEAD/tree·clean worktree 동일, 기준 diff --check 오류 0, 35파일. Stage1~5 후보 검사 기록과 단계 커밋 차이 결과 기록만 확인.

### 2. 수락 조건과 직접 실행

| 조건 | 실제 결과 | 판정 |
| --- | --- | --- |
| M9-01a | Uppy 서버 저장·201 유실 후 동일 ID retry, receipt 취소·링크 차단은 통과; receipt 미수신 취소·재추가 고아 가능 | FAIL |
| M9-01b | 다중 연결·미디어 확정·상속 정책 보류 승인 | BLOCKED |
| M9-01c | 계정·메뉴·폴더 소유권 검사, 회수 후 기존 조회·미리보기·다운로드 거부 및 복구 | PASS |
| M9-02 | HTML/Markdown 표시·원문 분리, Revision 충돌·입력 보존·복귀 | PASS |
| M9-03a~e | 업무 화면·입력 계약 미확인 | 조건부 보류 |
| M9-04 | 실제 NPC/A2UI·재진입·반복 pagehide 해제, 일반 앱 초기 Phaser 미포함 | PASS |
| M9-05 | 선택 JAR 제한 자산 제외, 라이선스 고지, 기본·표본 기존 자산 해시 일치 | PASS |

직접 실행 typecheck, Vitest 132/132, UI25D Node 102/102, 문서 234p·7665링크 오류0, Python 품질 85/85. 독립 `:now-mvc-server:now-admin-mvc-server:test --rerun`의 NowJsViteJarTest 1, FileHttpContractTest 15, FileHttpConfigurationTest 3, Ui25dApiControllerTest 17, Ui25dMultiplayerControllerTest 5 = 41/41, 실패·오류·건너뜀0. 실제 `/nowjs-check` 선택 JAR 22/22 `build/332/independent-final-context/jar.json` PASS. JAR SHA-256 `a299853f4b1bebc16140a966fe2c03b20bcdc5b6982b2db1f5d608f1f0c97d04`, #331 원본 SHA 일치, 기본/표본 522/522, 선택 516/516, 승인 제한6 외 변경 0, 구 JS 4+정규화 map4 동일, MIT 전문 확인. 매니페스트 실제 FLM/CMS/Scene dynamicImports, 앱 entry static imports 없음·Phaser 문자열 0, UI25D 전용 layout에서만 엔진 로드.

부모 누적 FINAL `aiworks/quiality/2026-12-19/hyper-waterfall/18-00-04_all/2026-12-19_20-11-02_final/evidence.json`의 동일 HEAD/tree, full1/full2/contracts/boundaries/probes PASS, 도메인 테스트 1,150개 실패·건너뜀0 대조.

### 3. 차단 결함

- DEF-01 — Uppy `file-removed`에서 receipt가 없으면 uncertain만 보고하고 실제 tempId로 서버 취소/조회하지 않는다. 같은 file.id를 다시 추가할 때 새 UUID 할당. 독립 Node/TS transpile의 실제 createUpload 콜백 재현 `{"removeCalls":0,"reports":[["uncertain"]],"newTempIdOnReadd":true,"idsKnown":2}`. 실제 201 저장 후 응답 유실까지 단계 증거에서 확인됐으므로 최초 TEMP 정리 및 동일 ID 재사용이 누락될 수 있다.
- DEF-02 — `DefaultFileUploadService.removeFile()`에서 물리 원본·썸네일 선행 삭제 후 DB 첨부 상태 변경. 썸네일 또는 DB 처리 실패하면 ENABLED 메타데이터와 실제 물리 파일 불일치 가능. 정적 검토에서 확인, DB 실패 직접 주입은 이 회차 미실행. 수정에서 실패 복원·멱등 재시도 검증 필요.

### 4. 회차 판정

- 검증 HEAD d4670d50e0172637eccff06bf473898fb8559b5e · 트리 8954181a50af4d91b31537856b377784ea76ad30
- 판정 FAIL

승인된 독립 범위에서도 DEF-01 실제 콜백 재현 및 DEF-02 정합성 위험이 있으므로 통합 승인은 보류한다. 작업지시자는 후속 200분·8커밋 및 보수 재검증을 원래 Codex 채팅에서 승인했다. 다음 회차에 이전 결함 재현과 전체 필수 검사를 다시 확인한다.

## 검증 2회차 · FINAL

### 1. 대상과 독립성

- 독립 검증자 `/root/verify332`, 구현·보수 미참여. 기준 `dfc71fd0625bb5c8be8de30130367b327b9bb417`, `local/task332`, 2026-12-19 20:46:51~20:54:33 KST.
- 검증 전후 고정 HEAD·트리·clean 동일, diff --check 오류 0, 37파일. 승인 40파일·200분·8커밋 내 검증. 보수 stage 후보와 실제 commit의 차이는 Stage1 결과 보고서만 확인.

### 2. 차단 결함 재검증

| 결함 | 독립 보수 확인 | 판정 |
| --- | --- | --- |
| DEF-01 | 알려진 임시 ID 사전 기록, receipt 없는 취소, 서버 비활성 취소 예약 및 늦은 POST 거부, 이탈 후 재진입 정리 | 해소 |
| DEF-02 | DB 비활성 전이 후 물리 정리, DB 오류 원본·썸네일 보존, 부분 삭제 오류 뒤 동일 ID 재시도 | 해소 |

이전 실제 Uppy 어댑터 콜백의 Node 독립 재현을 보수 코드에 다시 실행했다. `{"removedOriginal":true,"rememberedBeforeTransfer":true,"cancelled":true,"newIdAfterCancellation":true}`. 실제 JAR에 서버 저장 후 응답 미수신 직접 취소, 저장 전 취소 예약·늦은 POST 거부, 이탈 요청 유실 후 재진입 정리 3개를 추가 검증했다.

### 3. 직접 검증 결과

| 검사 | 결과 | 실패·누락 |
| --- | --- | --- |
| now-js typecheck | PASS | 0 |
| now-js Vitest | 133/133 | 0 |
| UI25D Node | 102/102 | 0 |
| #334 R1~R5 Chrome | PASS, Findings 0 | 0 |
| 문서 | 234페이지·7,665링크 | 0 |
| Python 품질 도구 | 85/85 | 0 |
| Java 독립 Gradle | 45/45 | 0 |
| 실제 선택 JAR `/nowjs-check` | 25/25 | 0 |

독립 Gradle `--rerun --offline`으로 `FileHttpContractTest` 18, `FileHttpConfigurationTest` 4, `Ui25dApiControllerTest` 17, `Ui25dMultiplayerControllerTest` 5, `NowJsViteJarTest` 1 실행. `build/332/independent-repair-final-context/jar.json` PASS. 부모 누적 FINAL `aiworks/quiality/2026-12-19/hyper-waterfall/18-00-04_all/2026-12-19_20-52-39_final/evidence.json`에서 동일 후보 · full1/full2/contracts/boundaries/probes PASS, 누적 1,150건 실패·건너뜀0 대조.

선택 JAR SHA-256 `a0871a930d98ecfee4613f90a54294d47e967702373ec655f968391adbee58f9` 직접 일치. #331 기준 base/sample 522 및 selected 516 기존 자산 해시 동일, 승인 제한 6개만 제외, 기존 JS·정규화 map 8개 동일, 중첩 JAR Spine 0 및 Markdown MIT 고지 확인. 일반 화면 초기 Phaser 미포함 및 dynamic import 확인.

### 4. 승인 범위

M9-01a, 01c, 02, 04, 05 PASS. M9-01b 미디어 확정·다중 관계·상속 정책은 작업지시자 승인 보류, M9-03a~e 실제 사용처/데이터 계약 미확인 조건부 보류. 임시 전송 복구는 동일 사용자·회사 및 동일 브라우저 탭 재진입에서 확인했다. 브라우저 종료 또는 세션 저장소 자체 유실 후 강제 정리는 확인하지 않았다.

### 5. 최종 판정

- 검증 HEAD 4f5a148a80f1ed352ea408f869efe4913c39a0ed · 트리 8a5846660ea0ebc9385a8404e17bcdcd526db313
- 판정 PASS

이전 차단 결함 2건 해소. 승인받은 독립 작업 범위 내 차단 결함 및 새 회귀 없음. #332 전체 완료 여부는 기존 보류 항목 및 최종 사용자 승인과 함께 관리한다.
