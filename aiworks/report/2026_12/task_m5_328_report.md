# #328 M5 소속 변경과 해제 BATCH 결과보고

[#320](https://github.com/NowOne/now-msa/issues/320)의 M0~M4 통합 결과와 [#328](https://github.com/NowOne/now-msa/issues/328)의 공식 수락 조건을 대조했다. 최신 `local/devel` `16355617a07614a62ac729a1262dea91652742bf`에서 전용 `local/task328` 브랜치를 생성해 사용자 선택 및 상세, 소속 추가·수정, 관계 OID에 한정한 해제까지 구현했다. 실제 격리 JAR에서 계정과 다른 소속의 보존, 응답 유실과 중복 요청 방지, 권한 거부 및 시험 데이터 복구를 검증했다.

- 최초 승인 원문 “#320을 참고하여 #328 BATCH 모드 실행”. Full HIGH BATCH, 기본 예산 120분·35파일·6커밋. [수행계획](../../plans/2026_12/task_m5_328.md) 및 [구현계획](../../plans/2026_12/task_m5_328_impl.md).
- 검증 후보 HEAD `5006f27cacad0ee0c88bc133689f33fca2ca9b72`, 트리 `6a05c36b7216d90f52c58f3ea305f358301f96ed`, 제품 및 단계 기록 누적 변경 26개 파일과 Stage 커밋 3개.

## 수락 조건과 단계별 결과

| 단계 | 구현 및 실측 | 커밋·단계 기록 |
| --- | --- | --- |
| M5-01 | 사용자 목록과 권한 자격, 확정 userOid 상세 전달, 취소·재열기·초점, 390px 및 ko/en 전환, 기존 6→1→0→6 조회 | `28841995a` [단계1](../../working/2026_12/task_m5_328_stage1.md) |
| M5-02a | 일반 소속 등록과 직무 부분 수정, 클릭 2회에서 저장 요청 1회, 응답 유실 후 관계 재조회, 동일 기간 중복·권한 거부, 감사 처리자와 기존 데이터 보존 | `ebdcabe83` [단계2](../../working/2026_12/task_m5_328_stage2.md) |
| M5-02b | 관계 OID 한정 확인·해제, 취소 요청 0, 응답 유실 및 재클릭 중 해제 요청 1회, 이미 해제된 관계의 추가 변경 0, 권한 거부, 다른 소속·계정 보존 및 시험 데이터 복구 | `5006f27ca` [단계3](../../working/2026_12/task_m5_328_stage3.md) |

[소속 계약](../../../now-ui/now-js/src/domains/hr/membership-write.ts)은 신규 일반 소속의 OID를 생성하여 저장 응답이 단절되더라도 동일 OID를 조회해 확정한다. 수정은 실제 관계의 그룹·사용자를 대조하여 관계 oid와 직무 변경값만 보낸다. 해제는 확인 뒤 관계 OID를 전송하며 비활성 상태를 조회할 수 있다. 저장 중 중복 클릭을 막고 변경이 미확정이면 재전송하지 않는다. nullable 이전 소속의 필드를 읽을 수 있고, 기존 비활성 계정 상세 조회와 신규 활성 선택의 자격을 구분한다.

## 실제 검증과 회귀

| 검사 | 결과 |
| --- | --- |
| TypeScript/codegen·ESLint·Prettier·Vitest·앱/표본/공개 소비자 | PASS, Vitest 65/65 |
| 변경 전 기준선 및 단계 검사 | 전체 1128/1128, 3단계 quick/gate/boundaries/architecture PASS |
| 누적 FINAL | 전체 1128/1128 두 차례 PASS, contracts 14/14, boundaries 10/10, probes 68/68, Python 85/85, 실패·건너뜀 0 |
| 실제 루트·비루트 앱 JAR | PASS, `build/327/run-4979458196175376420/{root,app}.json` |
| 기본/표본/선택 앱 JAR | PASS, `build/328/restore-{base,sample,app-final}/jar.json`, 기존 자산 해시 일치 `build/328/assets-final.json` |
| 공식 HR 및 A2UI 화면 | HR 1/1, A2UI 1/1(61개 화면), 카탈로그 PASS |
| Graphify 및 문서 | 53,386 노드·135,862 간선, 문서 233페이지·7,626링크·오류 0 |

실제 후보 JAR의 base 535개, 구 JS 번들 4개, 소스맵 4개 및 기존 HR 템플릿의 해시가 기본·표본·앱에서 일치했다. 선택 자산은 기본 0, 표본 3, 앱 4개이고 기존 기본 실행 경로의 HR 조회가 복원됐다. 시험은 `test` 프로필과 루프백의 임시 H2에서 실행했고, 일반 소속 변경에 따른 대표 소속 변경 이력 증가 0과 감사 처리자 및 계정·기존 관계 비변경을 직접 확인했다. 시험 관계는 비활성으로 복원하고 격리 DB를 종료했다.

초기 Windows 실행 환경은 설정된 작업 경로와 다른 실제 저장소 경로에 있었고 Node/pnpm 버전이 고정 값과 달랐다. 전용 Worktree의 build 폴더에 필요한 도구를 준비했다. Git CRLF 변환으로 생성 계약 검사 실패, D/C 드라이브별 pnpm 캐시 차이로 독립 소비자 검사 실패가 발생했다. 실제 LF 원본과 동일 드라이브 임시 디렉터리로 재검증해 통과했다. 첫 전체 기준선은 실행 중 계획 파일 변경으로 후보 대조 BLOCKED였으나 고정 후보에서 재실행하여 PASS했다. 브라우저 검사에서 새 Dialog의 동일 레이블 및 지연 트리 탐색을 구체적 대상과 실제 확장 경로로 보정했다. 기존 수락 단언을 유지했다.

## 독립 검증 및 최종 승인

구현에 참여하지 않은 별도 검증자 `/root/verify328`의 [독립 FINAL 보고서](../../working/2026_12/task_m5_328_verify.md) 판정 PASS. 검증자는 동일 HEAD·트리 및 26개 변경 파일의 구조·계약을 독립 검토하고 실제 M4/M5 JAR 2/2, 별도 HR 1/1 및 A2UI 1/1(61개 화면), 프런트엔드 65/65, 문서 및 JAR 해시 대조를 직접 재실행했다. 차단 결함이나 수락 조건 미검증은 없다. 독립 실행 근거 `build/327/run-12059569911230253261/{root,app}.json`, `build/328/restore-verify/jar.json`, `build/test-evidence/20261218-224929-04e0f9bf` 및 `20261218-225002-fdcf8049`.

누적 FINAL `aiworks/quiality/2026-12-18/hyper-waterfall/21-42-02_all/2026-12-18_22-46-55_final/evidence.json`과 품질 대시보드 `aiworks/quiality/2026-12-18/hyper-waterfall/21-42-02_all/index.html`의 후보·독립 판정을 대조했다. 최초 기준선과 두 FINAL의 1,128개 테스트 ID 및 결과는 모두 일치했다. 보고 기록을 포함한 전체 28개 파일·4개 커밋 범위로 종료 보고를 준비한다.

최종 승인을 요청한다. 작업 브랜치의 제품 및 검증 단계는 완료됐으며 `local/devel` 통합, 통합 검증, 공식 #328 종료 및 #320 진행 갱신은 작업지시자의 최종 승인 범위에서 진행한다. REQ-041 전체 완료 판정은 이후 수락 조건과 최종 승인에 따른다.

<a id="local-devel-integration"></a>

## 최종 승인 및 local/devel 통합 검증

- 작업지시자 최종 승인 원문 “최종 승인합니다. local/devel 통합 및 검증을 진행하고, #328 이슈 종료와 #320 진행 현황 갱신까지 완료해줘.”
- 승인 대상 `fff65c20c77299571347c40d4d8fb700d3ab9a27`, 통합 기준 `16355617a07614a62ac729a1262dea91652742bf`, squash 통합 `1bae0ab5837085699fe38bc5afb5c0f66fb4020f`, 트리 `e05bbdbd3b00f6d3423fd6220f05db318c75055e`. 승인 후보의 전체 트리와 일치했으며 통합 검증 전후 제품 및 검사 소스에 차이가 없었다.

| 검사 | 결과 및 근거 |
| --- | --- |
| 프런트엔드·소비자 | Vitest 65/65, typecheck/codegen·lint·format·app/lib/sample build·consumer PASS |
| 실제 M4/M5 선택 JAR | 2/2 PASS, 두 컨텍스트 사용자 확정·취소·초점·ko/en, 추가·수정·해제·권한·응답 유실·감사·계정/타 소속 보존·시험 데이터 복구. 저장/해제 요청 각각 1회. `build/327/run-11863282149483092250/{root,app}.json`, `build/328/integration-app/jar.json` |
| 기존 기본·표본 복원 JAR | 각각 1/1 PASS `build/328/integration-{base,sample}/jar.json`. 세 변형 기존 자산 544개 해시 일치, 선택 자산 기본 0·표본 3·앱 4개 (`build/328/integration-variants.json`) |
| 승인 후보 자산 대조 | 548개 중 544개 바이트 동일. 소스맵 4개는 작업 트리 절대 경로 정규화 후 mappings/sources 등 전체 필드 동일 (`build/328/integration-assets.json`) |
| 공식 HR·A2UI | 각각 1/1 PASS, 실제 A2UI 61화면. `build/test-evidence/20261218-230834-733c7caf` 및 `20261218-230911-df344b5a` |
| 전체 도메인 | `qualityFull -Pdomain=all` 37개 모듈 1,128/1,128, 실패·오류·생략 0 (`build/328/integration-quality.log`) |
| 문서·카탈로그·Graphify | 문서 233페이지·7,626링크·오류 0, A2UI 카탈로그 PASS, Graphify 53,400노드·135,886간선 PASS |

- #328 공식 CLOSED/COMPLETED, 세 작업 체크 3/3 및 [통합 검증·종료 코멘트](https://github.com/NowOne/now-msa/issues/328#issuecomment-7842952692) 확인.
- #320 공식 OPEN, M5 완료 체크 및 M0~M5 **8/13** 진행 갱신 [공식 코멘트](https://github.com/NowOne/now-msa/issues/320#issuecomment-7842955121) 확인. 다음 단계 #329(M6 A2UI와 AI 도구), REQ-041 전체 완료는 후속 수락 조건 및 승인에 따른다.
