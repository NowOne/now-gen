# #332 M9 Stage 5 — UI25D 자산 출처·선택 JAR 배포와 누적 회귀 (Full HIGH, BATCH)

기준 Stage 4 fd0cfb749. 작업지시자 원래 Codex 채팅 승인에 따라 선택 JAR에서 Spineboy 및 관련 공급 런타임을 제외했다. BATCH 예산 40파일·150분·6커밋으로 확대. M9-01b 다중 첨부 및 미디어 연결은 앞선 보류 승인 범위다.

## 자산과 배포 정책

| 자산 | 출처 및 확인한 조건 | 패키징 |
| --- | --- | --- |
| `marker.svg` | #127 도입 `780ef4709`; 저장소 자체 등각 마커 벡터 원본 | 기존 원본 사용, 별도 외부 라이선스 문서 미발견 |
| `walker.png` | #128 도입 `ee3c0dab5`; 검증된 로컬 sprite 샘플, 32×40 12프레임 | 기존 원본 사용, 별도 외부 라이선스·공급자 문서 미발견 |
| Stage 5/6 JSON·renderer 및 Stage 1~10 pagejs | 기존 UI25D 단계 정의·프로젝트 구현, `docs/reference/now-js-migration.md#files-m9-05`의 22대상 | 기존 Git 원본·경로 유지 |
| `stage6.webm` | #132 `3b6466ea8`, 외부 콘텐츠 없는 로컬 Chrome MediaRecorder VP9 생성(기존 [Stage 6 결과](../../report/2026_12/task_m100_132_report.md)) | 기존 원본 유지 |
| Spineboy ESS JSON·atlas·png, 라이선스 2종 | #132 Esoteric Software 4.2 예제. 저장소 `license.txt`의 이미지 상업 이용 금지·고지 동반 재배포 조건 및 별도 Spine Runtimes License | 기존 원본·기본/표본 로컬 시험 JAR 유지, 승인된 선택 앱 JAR에서 파일 5개 제외 |
| `spine-phaser-v4.min.js` | #132 공식 4.3.13, Spine Runtimes License, 기존 로컬 시험 승인 | 선택 앱 JAR에서 공급 런타임 1개 제외 |
| 모델·폰트 | UI25D 표본 디렉터리에 별도 3D 모델 및 폰트 파일 없음 | 새로운 파일 도입 없음 |
| 선택 now-js 의존성 | `markdown-it@15.1.1` MIT 및 실제 Vite 번들 의존성의 라이선스 고지 | 앱 전용 `.vite/license.md` 생성, JAR 안 MIT 전문 및 표시된 저작권 직접 검증 |

`nowjs-vite.gradle`의 nowJsApp 선택 패키징에서 제한 파일 6개만 제외한다. 템플릿의 Stage6 표본 활성 플래그는 선택 앱만 끈다. 직접 URL에서 제한 사유와 NPC 안내 장면 링크를 표시하며 요청·실행되지 않는다. 기본·표본 JAR 원래 Stage6 표본은 별도 선택 앱 플래그가 없을 때 정상 동작한다. 외부 출처를 확인하지 못한 기존 로컬 marker/walker의 외부 저작권을 단정하지 않으며 새 복제본·원본 삭제는 없다.

## JAR 및 회귀 증거

- `build/332/stage5-assets-final.json`: #331 통합 실제 JAR SHA-256 `74690ba04a4f059389eb9261da487cad62d9ef85018ea36054458248c1017a7f`의 최신 base는 522개(이전 M0의 535개와 구분). 기본·표본 후보 각각 522/522 해시 일치, 선택 후보 516/516 해시 일치 및 승인 제외 6개. 기존 JS 4개 바이트 동일, source map 4개 checkout 절대 경로 정규화 후 동일. 제한 자산 직접 접근 실패 및 전용 안내 표시, 앱 의존성 라이선스 검증. 최종 선택 JAR SHA-256 `a299853f4b1bebc16140a966fe2c03b20bcdc5b6982b2db1f5d608f1f0c97d04`, base `e6f0e16b7e414c99ff73b891c9bfccf01745759a5245007d99d2043fe6156144`, sample `e6f1255a70d8fde64c93b50ad0b3bab1a5975967f8712e0009ba1c9f4a7de925`.
- `stage5-final-m9/jar.json`, `stage5-final-m9-context/jar.json`: 실제 JAR root 및 `/nowjs-check` 각각 21/21 PASS, JAR 내부 제한 자산/라이선스 직접 검사. Stage6 제한 안내, 런타임·자산 요청 0, 6개 직접 URL 응답 실패, NPC 대체 진입. `stage5-base-stage6/jar.json` 및 `stage5-sample-stage6/jar.json`은 실제 stage6 Spine 로드/idle/자산 HTTP 200 복원 각각 PASS. `stage5-base-hr/jar.json`, `stage5-sample-hr/jar.json` 기존 HR/A2UI 및 표본 기능 PASS. 최소 JAR 조립·격리 HR 로그인/조회·접근 거부 10종·로그아웃/퇴직 차단 PASS.
- now-js 132/132, UI25D Node 102/102, #334 Chrome 26/26 Findings 0. typecheck/lint/format, app/lib/sample 빌드와 독립 JavaScript/TypeScript 소비 PASS. 초기 소비자 오프라인 캐시 실패는 #331과 같은 D 드라이브 temp 저장소로 재실행 완료. 문서 234페이지·7665링크 0 오류(기존 docs-tools로 재실행), Python 품질 도구 85/85 PASS.

## 추가 표본 및 공식 E2E 회귀

- #331 통합의 선택 앱 핵심 HR·AM·회사·Client·공통(`build/332/stage5-m8-core/jar.json`) 및 CMS(`build/332/stage5-m8-cms/jar.json`) 실회귀 각각 PASS. 기존 파일·첨부 선택 범위와 기존 관리자 정책의 후속 이슈 #335~#338은 이 변경에서 별도 해결하지 않는다.
- 추가 표본 최초 실행 `stage5-ui25d-samples/jar.json`은 Stage1에서 Phaser가 자동으로 재시도해 첫 차단 이후 로딩에 성공했다. 누락 자산을 지속 차단·재진입 복구하도록 fixture를 보완했다. 2회차 `stage5-ui25d-samples-2/jar.json`은 Stage0~8(선택 제한 Stage6 제외)까지 PASS 후 Stage9 별도 페이지를 찾지 못했다. #135 기존 구현에는 ai.html 템플릿과 실제 Stage9 원본 API가 있지만 `cfg.template.mappings.xml`에 AI 페이지 매핑이 없다. 미승인 서버 매핑은 추가하지 않고 실제 JAR의 원본 API·브라우저 생성기 및 Stage4 구현의 실제 NPC/A2UI 연결을 검증한다.
- 3회차 `build/332/stage5-ui25d-samples-3/jar.json` 10/10 PASS. Stage0 실제 전환 20회(입력 최대 1, 실패 준비·활성·취소 복구, 타임아웃, 잔여 입력·리스너·타이머·DOM·lease·texture 0), Stage1 실패 자산 요청·재진입·canvas 종료, Stage2 이동·정지·종료, Stage3 기존 실 클릭·업무창, Stage4 카메라·종료, Stage5 구성 전환, Stage7 원본 API, Stage8 실제 편집, Stage9 실제 JAR 원본 API와 브라우저 생성기 모듈, Stage10 실제 서버 협업 참가·이탈·재연결. Stage6 별도 기본/표본 실제 PASS 및 선택 제외 검증을 합하면 실제 제공된 전체 표본과 연결을 점검했다. 최종 선택 BootJar 전체 종속 JAR에서 Spineboy·spine-phaser 자산 이름 일치 0개.
- 공식 E2E HR·tenant·CMS·A2UI 4/4 PASS, 실패·누락·건너뜀 0. 근거 `build/test-evidence/20261219-194816-d423eb45/summary.json`, `20261219-194857-b3710e30/summary.json`, `20261219-194952-7b0a6af3/summary.json`, `20261219-195037-291c87b3/summary.json`.
- Graphify 증분 PASS 54,972 노드, 140,819 edges, 2,010 communities. 기존 Gradle 추출기 문법 모델 경고가 있으나 실제 Gradle JAR 조립 및 실회귀 통과.

## 단계 품질

- 최초 고정 후보 `19837c76841307a8dae69115b16811a22ba65c19` 전체 도메인 단계 품질 PASS (`2026-12-19_19-55-51_stage`). 최종 코드 검토에서 표본 전용 테스트 진입 분기가 HR 복귀 코드에도 두 번 중복 삽입된 것을 확인해 중복 분기만 제거하고 후보를 새로 고정했다. 실행되는 표본 분기와 실제 제품 코드는 동일하다.
- 최종 후보 수명 검토에서 `pagehide` 한 번만 처리하던 연결은 브라우저 문서 캐시 복귀 후 두 번째 이탈을 처리하지 못함을 확인했다. 새 반복 pagehide 검증을 이전 선택 JAR에 실행한 `build/332/stage5-clean-m9/jar.json`은 기존 M9 20항목 뒤 장면 종료 대기에서 RED. Scene adapter의 페이지 이탈 수신을 반복 가능하게 수정하고 TypeScript/lint/format PASS. 실제 동일 브라우저 문서에서 두 차례 이탈·재진입 검증을 추가했다.
- `build/332/stage5-pagehide-green/jar.json` 최종 선택 JAR 22/22 PASS, 동일 문서 반복 pagehide 두 차례·재진입 및 canvas·bubble 해제 확인. 이전 root/context 21/21과 #331 실회귀를 수행한 선택 JAR은 `8bb0a38b04faabf50c9b8a374ff8161969824bb6e45133ef12e30ff8b0e92c40`이며 이후 제품 차이는 pagehide 수신 한 곳이다. `stage5-assets-final.json`의 최종 SHA 및 기존 base 516/516·기존 JS/정규화 source map 8/8·Spine 0·MIT 고지 포함을 재대조 PASS.
- 최종 중복 제거·pagehide 수정 후보의 실제 기존 표본 `build/332/stage5-clean-samples/jar.json` 10/10 PASS. Graphify 최종 증분 54,973노드·140,820 edges·2,069 communities 이후 마지막 페이지 이탈 수정 재추출에서 토폴로지 변경 0. TypeScript/lint/format/probe 구문 PASS.

고정 후보 tree `6f0b3ca9943c8af4395619f00f7f117717272408`. 전체 도메인 quick/gate/boundaries/architecture PASS. 최신 근거 `aiworks/quiality/2026-12-19/hyper-waterfall/18-00-04_all/2026-12-19_20-04-06_stage/evidence.json`. M9-05 승인된 배포 범위와 M9-04 반복 이탈 수정 PASS. M9-01b 및 M9-03 조건부 보류 유지.

## FINAL 1회차 보수 후 실제 선택 JAR

- `build/332/selected-final.jar` SHA-256 `a0871a930d98ecfee4613f90a54294d47e967702373ec655f968391adbee58f9`. DEF-01/02 및 한·영 미확정 취소 동작 포함. `build/332/repair-final-root/jar.json` 25/25 PASS, Vitest 133/133·typecheck·lint·Prettier PASS.
- `build/332/repair-assets-final.json` 직접 검사: 기본 JAR 522개 중 승인 제한 6개 제외, 선택 JAR 기존 516개 추가·변경 0, 기존 dist/js 8개 해시 일치, 모든 중첩 JAR에서 Spineboy/spine-phaser 일치 0, Markdown MIT 고지 PASS.
