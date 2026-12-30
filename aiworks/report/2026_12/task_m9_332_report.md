# #332 M9 전문 기능과 UI25D 결과보고서 (Full HIGH · BATCH)

[#332 M9](https://github.com/NowOne/now-msa/issues/332)의 작업지시자 승인 독립 범위는 **기본 6개 수락 조건 중 5개 PASS**이며 독립 FINAL 2회차와 전체 도메인 누적 FINAL이 PASS다. M9-01b의 미디어 확정·다중 첨부·업무 상속 정책은 승인에 따라 보류했다. M9-03a~e의 실제 업무 사용처와 입력 계약도 확인되지 않아 조건부 보류한다. 이 결과로 #332 전체 완료로 집계할 수 없으며, 승인 범위의 작업 브랜치 결과를 먼저 제시한다.

## 기준 및 구현 결과

[#320 상위 계획](https://github.com/NowOne/now-msa/issues/320), [#331 M8 통합 결과](task_m8_331_report.md), #334 R1~R5를 기준으로 `dfc71fd0625bb5c8be8de30130367b327b9bb417`에서 `local/task332` 격리 작업 브랜치를 만들었다. 착수 기준선 전체 도메인 PASS, Vitest 128/128을 확인했다.

| 수락 조건 | 구현 및 검증 | 판정 |
| --- | --- | --- |
| M9-01a | Uppy 지연 로드와 실제 HTTP 전송, 동일 TEMP ID 재시도, receipt 유실 취소, 사전 취소 예약, 재진입 복구, 원본·썸네일 실패 정합성 | PASS |
| M9-01b | CMS 고정 미디어 식별자, 첨부 확정·다중 관계 및 업무 상속 권한 | BLOCKED (작업지시자 승인 보류) |
| M9-01c | 일반 파일 폴더 목록·상세·버전, 객체 소유권 회수 후 기존 링크·조회·미리보기·다운로드 거부 및 원래 소유권 복구 | PASS |
| M9-02 | HTML·Markdown·JSON·TEXT 원문 편집, 안전한 HTML 표시, Revision 충돌, 미저장 복구·공개 Revision 보존 | PASS |
| M9-03a~e | Chart·KPI/Dashboard·Calendar·Excel·Report 해당 업무 화면 및 입력 계약 미확인 | 조건부 보류 |
| M9-04 | 실제 선택 UI25D 장면·NPC·Registry·CmA2ui, 중복 클릭·취소·재연결·반복 pagehide 자원 해제, 일반 화면 전용 청크 미로드 | PASS |
| M9-05 | 선택 JAR 제한 자산 6개 제외·직접 접근 거부·대체 장면·MIT 고지, 기존 base 및 dist/js 보존 | PASS |

## 단계별 수행과 품질

| 단계 | 커밋 | 결과·근거 |
| --- | --- | --- |
| 1 | `c2cf89593` | 실제 TEMP 업로드 6/6, [Stage1](../../working/2026_12/task_m9_332_stage1.md), 전체 단계 품질 PASS |
| 2 | `37246140c` | 일반 파일/권한 실제 JAR 9/9, [Stage2](../../working/2026_12/task_m9_332_stage2.md), 전체 단계 품질 PASS |
| 3 | `590eef12d` | CMS 편집 실제 JAR 16/16, [Stage3](../../working/2026_12/task_m9_332_stage3.md), 전체 단계 품질 PASS |
| 4 | `fd0cfb749` | UI25D 실제 JAR 20/20, [Stage4](../../working/2026_12/task_m9_332_stage4.md), 전체 단계 품질 PASS |
| 5 | `d4670d50e` | 실제 22/22, 표본 10/10, 선택 자산 제외, [Stage5](../../working/2026_12/task_m9_332_stage5.md), 전체 단계 품질 PASS |
| 보수 | `4f5a148a8` | 이전 FINAL DEF-01/02 해소, 실제 JAR 25/25, Java 22/22, Vitest 133/133, 전체 단계 품질 PASS |

최초 독립 FINAL 1회차는 응답 미수신 취소에서 알려진 tempId 정리 누락과 물리 파일 선행 삭제에 따른 DB 정합성 결함으로 FAIL이었다. 작업지시자가 40파일·200분·8커밋으로 확대를 승인한 뒤 중복 ID·취소 예약 및 복구를 구현했다. DB 비활성 전이를 먼저 수행하며 부분 물리 삭제 실패를 같은 ID로 멱등 재시도할 수 있다. 실제 저장 후 응답 보류 취소, 저장 전 취소의 늦은 POST 거부, 이탈 중 DELETE 유실 후 재진입 정리까지 세 사례를 새로 검증했다. [독립 검증 1·2회차](../../working/2026_12/task_m9_332_verify.md).

## 최종 검증 및 패키징

- 고정 제품 커밋 `4f5a148a80f1ed352ea408f869efe4913c39a0ed`, tree `8a5846660ea0ebc9385a8404e17bcdcd526db313`. root와 `/nowjs-check` 실제 JAR 각각 25/25, 근거 `build/332/repair-final-root/jar.json`, `build/332/independent-repair-final-context/jar.json`.
- 독립 Gradle 직접 45/45, now-js Vitest 133/133, typecheck/lint/Prettier PASS, UI25D Node 102/102, #334 R1~R5 Chrome Findings 0. 문서 234페이지·7,665링크 오류0, Python 품질 도구 85/85.
- 전체 도메인 누적 FINAL 1,150건 실패·건너뜀0, full1/full2 각각 1,131건, contracts 14, boundaries 11, probes 71 PASS. 동일 후보 독립 FINAL 2회차 PASS. `waterfall.py report` 결과 게이트 PASS. [품질 대시보드](../../quiality/2026-12-19/hyper-waterfall/18-00-04_all/index.html), [FINAL 근거](../../quiality/2026-12-19/hyper-waterfall/18-00-04_all/2026-12-19_20-52-39_final/evidence.json).
- 최종 선택 실행 JAR `build/332/selected-final.jar` SHA-256 `a0871a930d98ecfee4613f90a54294d47e967702373ec655f968391adbee58f9`. #331 기준 기본·표본의 기존 자산은 522개, 선택 JAR은 516개 동일, 승인 제한 6개만 제외. 기존 JS·맵 8개 일치, 중첩 JAR Spine 0, Markdown MIT 고지. `build/332/repair-assets-final.json`.
- 공식 E2E 재실행 HR·tenant·CMS·A2UI 4/4 PASS, 실패·누락·건너뜀0. 보수 커밋에서 직접 실행한 `build/test-evidence/20261219-205452-5deeba35/summary.json`, `20261219-205527-c88890fb/summary.json`, `20261219-205611-534fec89/summary.json`, `20261219-205647-87aadc59/summary.json`.

- 최종 보수 커밋의 #331 선택 앱 HR/AM/회사/Client/공통 및 CMS 실제 회귀 각각 PASS (`build/332/repair-m8-core/jar.json`, `repair-m8-cms/jar.json`). UI25D 기존 표본 10/10 PASS (`repair-ui25d-samples/jar.json`).
- 최신 기본·표본 JAR 각각 기존 HR/A2UI 및 Stage6 실제 Spine 로드·idle·자산 접근 PASS (`repair-base-hr`, `repair-base-stage6`, `repair-sample-hr`, `repair-sample-stage6`의 `jar.json`). 최소 실행 JAR 조립·HR 로그인·접근 거부 10종·로그아웃·퇴직 차단 PASS (`repair-minimal-check.log`).
- 최신 세 패키지 재대조 `build/332/repair-package-comparison.json` 522/522 (기본·표본), 516/516 (선택), 기존 JS·맵 8/8, 승인 제외 6개 외 차이 0. 기본 `repair-base-final.jar` SHA-256 `e5e78224fd82744970d785495ee5c8722296522ec473a1f7b7beb1f28b9c2b19`, 표본 `repair-sample-final.jar` `d02d9b10810d2adbe3c86b8f4d4b86afbb62f0517d1c982437ba04859d642269`, 최소 `now-admin-mvc-server-1.0.0-SNAPSHOT-minimal.jar` `b1308f22e7854252dfefa1b3d749731576546f01fbe003da2945a29f9ba51397`.

## 미완료 범위 및 검증 한계

- M9-01b CMS mediaOid 고정 파일 버전 계약과 첨부 확정·다중 관계·분리 및 업무 권한 상속 정책은 작업지시자가 승인한 이전 결정에 따라 BLOCKED다. 보류 해제 시 승인된 구체 계약과 미디어 포함 CMS 실검증이 필요하다.
- M9-03a~e에 필요한 실제 업무 화면과 데이터 계약은 확인되지 않았다. 사용처가 확인되면 해당 업무 단위 수락 조건으로 이어갈 수 있다.
- 임시 전송 복구는 동일 사용자·회사 및 동일 브라우저 탭 재진입 범위에서 확인했다. 브라우저 종료 또는 세션 저장소 유실 후 강제 정리는 이번 검증에서 확인하지 않았다.
- 기존 Stage9 AI 템플릿의 독립 페이지 매핑 미등록은 제품 기존 상태다. 실제 서버 원본 API·브라우저 생성기 및 실 NPC/A2UI 장면을 검증했다. #335~#338 후속 이슈와 운영 DB/배포는 기존 범위를 유지한다.

## 작업 후보와 승인 상태

- 작업 브랜치 `local/task332`, 작업 트리 `D:/nowworks/wt/task332/now-msa`, 최종 제품 후보는 위 고정 SHA다.
- 예산 최초 35파일·120분·6커밋에서 작업지시자 승인으로 40파일·150분·6커밋, 보수·재검증을 위해 40파일·200분·8커밋으로 확대했다. 최종 결과 문서 포함 38개 추적 파일, 7개 커밋(상한 40개·8개). 17:55 KST 착수 후 21:08 무렵까지 전체 경과 약 193분으로 승인 대기 포함 상한 산정에서도 200분 이내다.
- 승인 독립 범위의 FINAL PASS와 아직 보류 중인 범위를 기록했다. local/devel 통합, push, Issue #332 종료 또는 #320 완료 갱신은 별도 작업지시자 승인 대상이다.

## local/devel 승인 범위 통합 및 통합 검증

2026-12-19 작업지시자가 원래 Codex 채팅에서 승인된 범위의 `local/devel` 통합 및 통합 검증을 지시했으며 M9-01b와 M9-03a~e 보류 유지를 명시했다. 기본 수락 조건 5/6의 제품 변경과 결과 문서를 squash 통합했다. 통합 커밋 `1be9705b9d6c586b1c7edc3dc575ddad17368309`, tree `17de2ab88c381cc6ab024e621fd2f81bb63ee458`. 승인 작업 브랜치 `85f65b9f7250077e613cf1050e7a874f5b7fe750`와 tree 동일, diff 0 및 기준 diff --check 오류 0. 원본 작업 트리의 기존 미추적 파일은 보존했다.

| 통합 SHA에서 직접 실행 | 결과 |
| --- | --- |
| `qualityFull qualityArchitecture -Pdomain=all --offline` | 11개 도메인, 38개 모듈·147개 클래스, 1,131/1,131 PASS, 실패·오류·건너뜀 0, 아키텍처 PASS |
| `FileHttpContractTest`, `FileHttpConfigurationTest`, UI25D API/협업 및 실제 JAR | Java 45/45 PASS |
| now-js | 133/133, typecheck·lint·format·app/lib/sample 빌드·독립 JS/TS 소비 PASS |
| UI25D Node 및 #334 Chrome | 102/102, Chrome 26개 Findings 0 |
| 문서·품질 도구 | 234페이지·7,665링크 오류 0, Python 85/85 |
| 선택 JAR 실제 전체 M9 | root 25/25, `/nowjs-check` 25/25 |
| 기존 선택 앱 #331 및 UI25D 표본 | 핵심 및 CMS 2/2, 실제 UI25D 표본 10/10 |
| 기본·표본·최소 JAR | 기본/표본 HR·A2UI/Stage6 4/4, 최소 HR 인증·접근 거부 10종·로그아웃·퇴직 PASS |
| 공식 E2E | HR·tenant·CMS·A2UI 4/4, 실패·누락·건너뜀 0 |

통합 선택 JAR `build/332-integration/selected.jar` SHA-256 `43de09ca23d4c606e7262d10d7bf01f629c5f2984ce116581d7f766129d0d78a`. 기본/표본 기존 자산 522/522, 선택 516/516, 승인 제한 파일 6개만 제외, 기존 JS 4개 바이트 및 경로 정규화 source map 4개 동일, 중첩 JAR Spine 0, Markdown MIT 고지. 기본 SHA-256 `078fd78736150134ad162f94d99d843ae1757fc4390d428aad0572e9d749ab6a`, 표본 `68f11d32c59b5a7f857930fc912c93eb48f882cb95c7e336eda7acea976575d7`, 최소 `009cb53203e9d8e4856dc4d4d67f290d5e491921a7bc89431a871aae8d58c2a4`. `build/332-integration/quality-all-summary.json`, `root-java-results/`, `root/jar.json`, `context/jar.json`, `assets.json`, `package-comparison.json`, `m8-core/jar.json`, `m8-cms/jar.json`, `ui25d-samples/jar.json`, `base-hr/jar.json`, `base-stage6/jar.json`, `sample-hr/jar.json`, `sample-stage6/jar.json`, `minimal-smoke.log`에 직접 근거를 보존했다. 공식 E2E `build/test-evidence/20261219-211926-f488d312/summary.json`, `20261219-212013-5318487a/summary.json`, `20261219-212101-2a803cf2/summary.json`, `20261219-212139-c7180e67/summary.json` 모두 동일 통합 SHA 기록. 원본 Graphify 증분 55,032노드·140,981 edges·1,999 communities 갱신 PASS(기존 Groovy 모델 경고 포함).

환경 보존 및 재시도: 첫 Gradle 실행은 기존 미추적 `now-mvc-server/now-admin-mvc-server/src/main/resources/a2ui/a2ui-admin.catalog.json`이 생성 자원과 중복되어 실패했다. 기존 파일과 정상 생성물의 SHA-256 `f663af87ce1f1544ab5461d853ca2e0af6f28261fc89e68e342edc9f165b52b9` 동일 확인 후 미추적 파일만 검증 중 일시 격리했다. 전체 검사 후 원래 경로와 해시로 복원했고 백업 `build/332-integration/preserved-a2ui-admin.catalog.json`도 보존했다. 기존 상태에서 새 Gradle 재빌드 시 같은 미추적 생성물 중복이 발생할 수 있다. 독립 소비자는 C 드라이브 임시 디렉터리 오프라인 캐시 실패 후 D 드라이브 기존 캐시에서 재실행 PASS. 소스·빌드 설정 변경은 없다.

**승인 범위 local/devel 통합 검증 PASS.** M9-01b 미디어 확정·다중 첨부·업무 상속 정책 BLOCKED, M9-03a~e 조건부 보류 그대로 유지한다. #332 전체 완료·종료, #320 완료 갱신, 원격 push는 수행하지 않았다. 작업 브랜치 및 독립 검증 근거는 `D:/nowworks/wt/task332/now-msa`에 보존했다.
