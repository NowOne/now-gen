# M6 · [#364](https://github.com/NowOne/now-msa/issues/364) A2UI Studio 편집과 게시 결과

선택 앱에서 새 부서 사용자 초안을 nowone.page/2로 연다. 시각 편집과 JSON이 같은 원문과 오류 목록을 사용한다. 편집하면 미리보기를 닫고 게시 가능 상태를 해제한다. 이력에서 버전을 여는 동작과 게시본을 복원하는 동작을 분리했다. 서버·DBML·GraphQL 변경은 없다.

## 수락 결과

[계획](../../plans/2026_12/task_m6_364.md)의 8개 조건을 한 후보에서 확인했다. 원본은 전용 Worktree의 aiworks/.scratch/task_m6_364 아래 stage.log, docs.log, external에 있다.

| 번호 | 입력과 기대값 | 관찰 결과 |
| --- | --- | --- |
| 1 | Row와 userName·jobName을 Column과 역순으로 바꾸고 두 번 왕복 | Team ko/en, dept·staff, selectionChanged 및 groupOid ← oid 유지. 전체 JSON 일치 |
| 2 | 중복 ID, password 열, 사라진 연결 | $.widgets[1]의 id, columns[0], binding.source에 각각 duplicate, UNKNOWN_FIELD, UNREACHABLE 표시. 시각 편집으로 교정 |
| 3·6 | ko/en 각각 390·1280px에서 키보드로 편집하고 재진입 | 패널 가로 넘침 없음. 재진입 시 패널 1개, 검증 요청 1회, 예측한 403·409 외 새 콘솔 오류 없음 |
| 4 | 검증·조회 후 원문 변경 | 게시 비활성, 기존 미리보기 제거. 업무 mutation과 자동 게시 0건 |
| 5 | 두 편집자와 조회자, 잘못된 이력, 종료 후 응답 | A의 초안 2 뒤 B의 게시 409와 원문 B 보존. 게시본 1 유지 후 1을 명시적으로 복원해 3 생성. 조회자 403, 비호환 복원 및 늦은 응답 차단 |
| 7 | 선택 앱 게시 결과를 SPA에서 조회 | Column에서 Research 선택 후 Manager → Lee 순서 일치 |
| 8 | 기준선과 전체 회귀 비교 | Node 24.24.0 기준 166건에서 3건 추가. 기존 게시 브라우저 5건과 Studio 검사 통과. 생략·재사용 없음 |

## 재현과 한계

now-ui/now-js에서 pnpm test, pnpm exec tsc -p tsconfig.json, pnpm lint, 변경 파일 Prettier 검사, pnpm build:app 및 pnpm build:spa 후 node examples/verify-publication.mjs와 node examples/verify-studio.mjs를 실행했다. EVIDENCE는 playwright-core가 설치된 build/a2ui-tools 절대 경로다. Chrome 159.0.8154.108의 모의 세션·API로 검증했다. 운영 인증과 실제 회사 간 접근은 실행하지 않았다. 별도 도메인 검사 대상은 없다. 저장소 루트에서 python -B scripts/check-docs.py를 실행했다.

자동 표의 build는 최신 SPA 빌드다. 선택 앱 빌드는 external/1797738190961026500-build/run.json에 있다. 브라우저 로그에 두 번들의 전체 자산 SHA-256과 편집 전후 원문을 남겼다.

| 진입 JS | SHA-256 |
| --- | --- |
| 선택 앱 | 0b422dcf4c70a82d99dcbc301c20afc1343c1ddce5ce8f768f5291625acd5346 |
| SPA | 66fad1b09540e91b8d94448e59c5428fa84a32e57a7ef0cab09107bff1159eef |

검증 중 원문을 변경했다가 되돌린 경우와 요청과 다른 이력을 받은 경우에 기존 테스트 대상이 성공 응답을 수용했다. 브라우저에서는 시각 편집 버튼이 0개였다. 편집 세대와 이력 응답을 대조하고 시각 편집기를 연결한 뒤 같은 검사를 통과했다. 충돌 시 원본을 보존하며 복구에는 호환 버전의 명시적 복원을 사용한다. 코드 복구 단위는 구현 커밋 하나다.

<!-- waterfall:checks b7fbe2f0eca1c6c91f652945b0e5a7053fc0a271612d24e0f1887f819b12e7f0 -->
## 검사 요약

UI 외부 검사만 수집했다.

후보 `23352ffc3e7af5a52ec57ca34721788a9c1bc3dc` · 트리 `c86abb7d4436aa0c20a8cc6b0e3d280eb94adcc4`

## UI 검사

| 검사 | 출처 | 확인 건수 | 실행 시간(ms) |
|---|---|---:|---:|
| vitest | 실행 | 169 | 2891 |
| build | 실행 | 1 | 1110 |
| browser | 실행 | 8 | 17282 |

원본이 있는 종류만 표시한다. 빌드·브라우저·단위 건수는 합산하지 않는다.

<details>
<summary>UI 실행 원본</summary>

- vitest `1797738187549651300-vitest/run.json`
- build `1797738192663423800-build/run.json`
- browser `1797738194283942300-browser/run.json`

</details>
<!-- /waterfall:checks -->

## 검증 1회차 · FINAL

구현에 참여하지 않은 /root/verify364가 2026-12-20 12:43:33~12:44:07 KST에 Full HIGH BATCH 1단계 전체를 확인했다. local/task364의 기준 417de965c4a645eff39aff06811b7ac507d54100, 계획 ece6252691d2b92e4faafdae85a1817ff283f064 및 최초 요청을 대조했다. 검증 전후 HEAD·트리 동일, 미커밋 변경 없음. 허용 파일 12개와 기존 검증·Surface 재사용을 확인했다.

- 검증 HEAD 23352ffc3e7af5a52ec57ca34721788a9c1bc3dc · 트리 c86abb7d4436aa0c20a8cc6b0e3d280eb94adcc4
- 판정 PASS

| 계획 번호 | 독립 검증 결과 |
| --- | --- |
| 1~3·6 | verify-studio.mjs로 두 언어와 두 화면 폭에서 왕복 후 ID·연결과 세 오류 위치 일치, 재진입 단일 요청 및 새 콘솔 오류 0건 확인 |
| 4~5 | studio.test.ts와 브라우저에서 수정 후 게시 차단, 업무 쓰기와 자동 게시 없음, B 원문 유지, 1→3 복원과 조회자·종료·비호환 거절 확인 |
| 7~8 | Column과 jobName·userName이 SPA에서 Manager·Lee로 재현됨. 전체 회귀, 문서 검사와 외부 원본 4건의 트리 및 로그 SHA-256 대조 |

같은 Node와 Chrome에서 pnpm.cmd exec vitest run src/a2ui/studio.test.ts 8/8 및 node examples/verify-studio.mjs 8/8을 독립 재실행했다. 모두 종료 코드 0이며 누락과 차단 결함은 없다. 실서버 권한 검사는 위와 같은 범위 제한이 있다.

## 승인과 예산

2026-12-20 작업지시자의 #364 전체 Batch·P4 누적·UI 수집 요청을 최초 승인으로 기록했다. 최종 승인 요청 시점에는 통합·원격 반영·이슈 종료를 수행하지 않았다. 기본 상한 120분·35파일·6커밋 중 보고서 포함 13파일·2커밋이다. P4 공통 목록에는 승인 요청 시점까지의 시간을 기록하고 자동 표는 직접 작성량에서 제외한다.

<a id="integration"></a>

## 최종 승인과 로컬 통합

2026-12-20 작업지시자가 결과를 최종 승인하고 local/devel 통합을 요청했다. 승인본 46484916a를 d75476263에서 병합했다. 기존 개발 분기의 독립 보고서 한 건을 보존했고 승인된 UI 소스의 Git 트리는 동일하다. 원격 반영·이슈 종료·작업 공간 정리는 수행하지 않았다.

Node 24.24.0에서 통합 커밋으로 전체 UI 169건, 선택 앱과 SPA 빌드, Studio 8건과 게시 회귀 5건을 새로 실행해 모두 통과했다. 실행 원본은 원본 저장소의 aiworks/.scratch/task_m6_364/integration에 있다. Graphify를 한 번 갱신했다.

체크아웃의 LF·CRLF 차이가 HTML 템플릿을 포함하는 JS와 연결된 자산 파일명에 반영됐다. 줄바꿈과 파일명 해시 참조를 정규화해 소스 105개와 자산 16개의 내용 일치를 확인했다. 통합 진입 JS의 SHA-256은 다음과 같다.

- 선택 앱 9bf867821f6670afd41b70ca56bc33b86b5567d4ca2f86d8254247e8da766633
- SPA f868dc7777e5a3da7d1e4644130a5d8f6daabcdc1e7a1a33d0ca45241d1530bc

승인 요청 때 P4 한 행을 확정했다. 순처리 702초, 계획 1,125자, 보고 2,585자이며 직접 편집 시간과 중복 전사는 미측정이다. 통합 후에도 기존 측정값을 유지했다. 통합과 기록까지 총 13파일, 4커밋이다.

## 이슈 종료와 정리

작업지시자의 별도 승인으로 2026-12-20 12:53:28 KST에 GitHub [#364](https://github.com/NowOne/now-msa/issues/364)를 완료로 종료했다. 검사 원본과 상태 파일 12개의 복사본을 해시로 대조한 뒤 전용 Worktree와 병합된 local/task364를 삭제했다. 기존 검사 원본은 원본 저장소의 aiworks/.scratch/task_m6_364에서 통합 검사와 함께 확인할 수 있다. P4는 기존 한 행을 유지했다. 원격 브랜치에는 변경이 없다.
