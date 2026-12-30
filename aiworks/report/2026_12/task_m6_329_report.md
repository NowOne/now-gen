# #329 M6 A2UI와 AI 도구 BATCH 결과보고

[#320](https://github.com/NowOne/now-msa/issues/320)의 M0~M5 통합 및 [#329](https://github.com/NowOne/now-msa/issues/329)의 여섯 수락 조건을 대조했다. 전용 local/task329에서 문서 계약 검증, Surface와 HR 선택 Binding, Studio 초안·게시·Revision 복원 및 AI 선택 설치를 구현했다. 실제 격리 JAR와 공식 회귀, 독립 FINAL 2회차 모두 통과했으며 작업지시자 최종 승인을 요청한다.

- 최초 승인: “#320을 참고하여 #329 BATCH 모드 실행”. Full HIGH BATCH, 자동 예산 120분·35파일·6커밋. [수행계획](../../plans/2026_12/task_m6_329.md) · [구현계획](../../plans/2026_12/task_m6_329_impl.md).
- 현재 저장소 D:/nowworks/now-msa, 작업 Worktree D:/nowworks/wt/task329/now-msa. 분기점 090e6a70261d511478dd04080a9756d5e194bc42.
- 독립 승인 대상 제품 후보 d7a768bae38106c2f72d81eb91d82f514e6a002a, 트리 b8b6a32334aed841cc423c18b962d772a082d1bd. 후보 31파일·5커밋, 최종 보고 기록 포함 32파일·6커밋.

## 수락 조건 및 검증

| 세부 조건 | 구현 및 실제 확인 | 근거 |
| --- | --- | --- |
| M6-01a | 61개 공식 템플릿, 고정 정상/거부 문서, v1→v2 관계 변환, 원본 전체 Binding 및 동작 일치, 중복 ID·참조·미등록 동작·순환 거부 위치 확인 | [Stage 1](../../working/2026_12/task_m6_329_stage1.md), [독립 검증](../../working/2026_12/task_m6_329_verify.md) |
| M6-01b | 검증된 HR Surface 시작·종료·재진입, 거부 문서 부작용 0, 등록 동작만 실행 | [Stage 2](../../working/2026_12/task_m6_329_stage2.md) |
| M6-02 | 부서 oid 한 번 전달, 해제 및 종료 후 지연 응답 0, HR/M5 읽기·쓰기·권한 거부·유실·중복·복구 및 계정/타 관계 보존 | [Stage 2](../../working/2026_12/task_m6_329_stage2.md) |
| M6-03a | 두 편집기 동일 Revision 충돌 시 초안 보존, 기존 게시본 변경 0, 검증과 읽기 전용 미리보기와 초안 저장 분리 | [Stage 3](../../working/2026_12/task_m6_329_stage3.md) |
| M6-03b | 실제 게시 1→초안 2→게시 3→이전 Revision 복원 4, 구 실행기 연구소 6명, 무권한 게시 403, 비호환 구성 차단 및 호환표 | [Stage 3](../../working/2026_12/task_m6_329_stage3.md) |
| M6-04 | 명시적 AI 설치 시 선택 청크 1개, 모델 대역 교정 1회, 권한 확대·임의 코드·자동 게시 요청 거부, 재설치·해제·종료 뒤 반영 0, 일반 화면 및 미설치 환경 정상 | [Stage 4](../../working/2026_12/task_m6_329_stage4.md) |

## 최종 검증 결과

| 검사 | 결과 |
| --- | --- |
| Node 24.24.0/pnpm 10.34.10 typecheck/codegen, lint, format, test, app/lib/sample, 공개 JS·TS 소비자 | PASS, Vitest 84/84 |
| 변경 전 기준선 및 단계 검사 | 1,128/1,128, 전체 단계 quick/gate/boundaries/architecture PASS |
| 수정 후보 누적 FINAL | full1/full2 각 1,128/1,128, contracts 14/14, boundaries 10/10, probes 68/68, Python 85/85, 실패·건너뜀 0 |
| 독립 전체 도메인 qualityFull | 1,128/1,128, 기준선 ID·상태·모듈·실패 맵 일치 |
| 실제 선택-v2 M6 통합 JAR | 구현자 및 독립 PASS, HR, Studio, AI, 접근성·좁은 화면 390px·ko/en·재진입, 권한 및 복원 |
| 공식 HR·A2UI E2E 및 카탈로그 | 각 1/1 PASS, 공식 61개 화면 |
| 독립 선택 root/nonroot·기본·표본 JAR | 4/4 PASS |
| 자산·Graphify·문서 | base 535/535, 기존 JS 4/4, 소스맵 4/4, 그래프 53,608 노드·136,366 간선, 문서 233페이지·7,628링크·오류0 |

실행 근거는 build/329/final-v2-root/m6.json, build/329/verify2-root/m6.json, build/329/verify2-{selection-root,selection-app,restore-base,restore-sample}/jar.json 및 build/329/assets-v2.json, verify2-assets.json에 있다. 실제 선택 JAR SHA-256 b969fc8c460ddad98bfb16ee1762cced34ea28cb85ebbd7224273eb2ad775d5e. 공식 HR/전체 A2UI 독립 증거 build/test-evidence/20261219-010231-7fd4400c 및 20261219-010305-3e479452. 개발 및 검증은 루프백 임시 H2와 격리 Worktree에서 수행했다.

## 독립 검증과 제한 사항

독립 /root/verify329의 [FINAL 1·2회차 보고서](../../working/2026_12/task_m6_329_verify.md). 1회차에서 등록되지 않은 subTitle 및 자기 참조 Binding을 허용하는 두 결함이 발견되었다. 계약을 등록 원본 페이지 전체의 위젯 집합·고정 속성·Binding·동작으로 보강해 두 결함 및 부분 동작 맵 거부를 재현·수정했고, 2회차 독립 검증에서 직접 확인하여 PASS했다. 검증 전후 HEAD 및 후보 트리 일치, 필수 미검증·신규 차단 결함 0. 최종 누적 품질 근거 aiworks/quiality/2026-12-18/hyper-waterfall/23-23-48_all/2026-12-19_00-59-40_final/evidence.json 및 대시보드 index.html에 독립 결과를 연결했다.

현재 신규 읽기 미리보기를 지원하는 문서는 HR 템플릿 및 그룹명 한 열을 사용하는 단순 부서→소속 독립 문서다. 현재 미리보기에서 재현할 수 없는 필터·강조·흐름·전문 업무 구성은 전환을 보류한다. 이전 상태 없는 저장본은 #323에서 확인한 범위만 호환 근거로 기록한다. 실제 외부 모델 평가는 별도이며 모델 대역으로 검증했다. 신규 앱 minify 600.95kB/gzip 142.38kB의 Vite 크기 안내는 후속 M10 성능 평가 범위로 남긴다. 비루트 로그인 favicon 404는 기존 기준선과 일치했고 신규 앱 오류는 없었다.

실행 환경은 실제 경로 변경으로 격리 Worktree에서 고정 도구를 사용했다. CRLF 작업본 변환과 드라이브별 pnpm 캐시 문제를 Git 내용 변경 없이 해결했다. Worktree 생성 2026-12-18 23:18:26 KST부터 독립 검증 종료 2026-12-19 01:12:31 KST까지 연속 실행했고 최초 조회 및 최종 보고를 포함한 120분 상한 내 진행했다. 파일 32/35, 커밋 6/6(최종 보고 포함).

최종 승인 후 local/devel 통합·통합 검증·#329 공식 종료 및 #320 진행 갱신을 승인 범위에 따라 수행한다. REQ-041 등 전체 완료 판정은 후속 수락 조건과 승인 뒤 진행한다.

<a id="local-devel-integration"></a>

## 최종 승인 및 local/devel 통합 검증

- 작업지시자 최종 승인 원문 “최종 승인합니다. local/devel 통합 및 검증을 진행하고, #329 이슈 종료와 #320 진행 현황 갱신까지 완료해줘.”
- 승인 후보 `2f68c2bb572d5829794680c713f47d637bce36d0`, 통합 기준 `090e6a70261d511478dd04080a9756d5e194bc42`, squash 통합 `04a277fa32f79ae0f478f81e2719a29d68d4f883`, 트리 `cf858b13fa0ccd12e8ad4a808ef35c5c176672e0`. 후보와 전체 트리 일치 및 검증 전후 소스 변경 0.

| 검사 | 결과 및 근거 |
| --- | --- |
| 프런트엔드·소비자 | 84/84 PASS, typecheck/codegen·lint·format·app/lib/sample·독립 JS/TS 소비자 PASS, `build/329/integration-frontend.log` |
| 전체 도메인 | 37개 모듈 1,128/1,128, 실패·오류·생략 0, `build/329/integration-quality.log` |
| 실제 M6 선택 JAR | PASS, HR Binding·소속 쓰기/권한 거부·초안 충돌·읽기 전용 미리보기·게시/Revision 복원·AI 명시적 설치 및 해제·390px·ko/en 확인, `build/329/integration-m6-root/m6.json` |
| 실제 JAR 회귀 및 복원 | 선택 root/nonroot·기본·표본 4/4 PASS, `build/329/integration-{selection-root,selection-app,base,sample}/jar.json` |
| 기존 자산 | 기존 base 535개·JS 4개·소스맵 4개 일치, 선택 자산 기본 0·표본 3·앱 5개. `build/329/integration-assets.json`, 선택 JAR SHA-256 b921def97b523943d6f225416bad296462da8e7cfcb907904dfcb5bb6b140a62 |
| 공식 HR·A2UI | 각 1/1 PASS, 61개 화면. `build/test-evidence/20261219-012933-69112ce0`, `20261219-013009-9e9a20ff` |
| 문서·카탈로그·Graphify | 233페이지·7,628링크·오류 0, 공식 A2UI 카탈로그 PASS, 53,627노드·136,391간선 갱신 |

- #329 공식 CLOSED/COMPLETED, 작업별 체크 6/6 및 [통합 검증·종료 코멘트](https://github.com/NowOne/now-msa/issues/329#issuecomment-7846706021) 확인.
- #320 공식 OPEN, M0~M6 **9/13** 완료 체크 및 [진행 갱신 코멘트](https://github.com/NowOne/now-msa/issues/320#issuecomment-7846708380) 확인. 다음 단계 #330(M7 세션과 화면 전환). REQ-041 전체 완료는 후속 수락 조건과 승인에 따른다.
