# M6 · [#367](https://github.com/NowOne/now-msa/issues/367) Studio AI 초안 생성과 수정

부서 조회 계획을 미리보기로 열고 현재 문서의 소속 열 순서를 바꿀 수 있다. 선택 앱이 지원하는 계획은 TreeGrid와 GridGrid다. 제공자를 해제해도 수동 편집과 업무 조회가 가능하다. [제공자 입력 규격과 예제](../../../docs/manual/a2ui/generation.md)를 확인한다. 모델 자격 정보는 서버 책임이며 기존 권한 카탈로그와 검증 API를 재사용했다. 서버·DBML·GraphQL 스키마 변경은 없다.

## 수락 결과

[계획](../../plans/2026_12/task_m6_367.md)의 여섯 조건을 [단위 검사](../../../now-ui/now-js/src/a2ui/ai.test.ts)와 [Studio 브라우저 검사](../../../now-ui/now-js/examples/verify-studio.mjs)로 대조했다.

| 번호 | 입력과 기대 | 결과 |
| --- | --- | --- |
| 1 | 대역 요청에서 비공개 정보 제외 | prompt, schema, dataSources, entities, relations, patterns, runtime, designTokens와 교정용 feedback을 확인했다. 선택 앱 원본은 departments와 members뿐이다. 행·세션·GraphQL·인증값과 잘못된 초안의 비공개 속성명이 없었다. |
| 2 | 꺼진 상태 0회, 취소 후 늦은 결과 폐기 | 준비 전 도구 0개. 재설치·해제 이벤트·해제 버튼·접기 후 중단 신호와 원문 보존을 확인했다. 가상 시간 30초에 호출 1회로 종료했다. |
| 3 | 새 부서 조회와 기존 소속 열 변경 | 형식 오류 후 2번째 호출로 TreeGrid를 열었다. 필드 오류는 $.widgets[1].columns[0]과 UNKNOWN_FIELD로 교정했다. 열 변경은 1회로 jobName, userName 순서가 되고 나머지 문서가 일치했다. 연속 실패 2회와 예외 1회 후 원문 보존, 게시 0건이었다. |
| 4 | 임의 실행 거부와 미리보기 | 미등록 동작·코드·외부 URL이 있는 계획은 각각 2회 후 거부했다. 정상 초안은 미리보기에서 Research가 보였다. |
| 5 | 해제 후 수동 편집과 조회 | 제목을 Manual로 바꾸고 검증한 뒤 Research 선택 시 Lee가 보였다. 모델 추가 요청과 업무 mutation은 0건이었다. |
| 6 | 공통 후보 비교 | 기준선 169건에 7건을 추가했다. 단계와 고정 커밋에서 전체 단위 검사, 선택 앱·SPA 빌드, 게시 5건과 Studio 9건을 각각 새로 실행했다. |

## 재현과 한계

Node 24.24.0, pnpm 10.34.10, Chrome 159.0.8154.108에서 검증했다. now-ui/now-js에서 pnpm test, typecheck, lint, format:check, build, build:spa, test:consumer와 node examples/verify-publication.mjs 및 node examples/verify-studio.mjs를 실행했다. EVIDENCE는 playwright-core가 있는 build/a2ui-tools 절대 경로다. Windows에서 GraphQL 계약 파일은 Git 원본 LF로 검사했고 소비자 임시 폴더는 오프라인 캐시와 같은 드라이브를 사용했다. 루트에서 python -B scripts/check-docs.py를 실행했다.

작업 폴더 aiworks/.scratch/task_m6_367에 base.log, red.log, red2.log, stage.log와 명령별 원본이 있다. 자동 표는 종류별 마지막 실행이다. 선택 앱은 external/1797742686557786500-build, 게시 검사는 external/1797742689809602100-browser에서 확인한다. 도메인 자동 검사 대상은 없다.

실제 모델과 운영 인증은 호출하지 않았다. 별도 시험 환경에서 제공자별 자격 정보와 접근 권한을 설정한 뒤 같은 요청으로 평가한다. 제공자가 기존 전체 스키마 구조를 읽었다면 축소된 입력 계약에 맞춰야 한다. 문제가 있으면 제공자를 해제하고 수동 편집과 기존 게시본을 사용한다. 승인 후 구현 커밋 단위로 되돌릴 수 있다.

<!-- waterfall:checks f3de22b8fc1af6c05024d51c97db71773ae9718fa1891731b756d3923311e82b -->
## 검사 요약

UI 외부 검사만 수집했다.

후보 `5ff903b61d3019f0314559d2ac33df73184fb28a` · 트리 `66bfe56f707c9004dfc10fdb38a3529f87533be4`

## UI 검사

| 검사 | 출처 | 확인 건수 | 실행 시간(ms) |
|---|---|---:|---:|
| vitest | 실행 | 176 | 3032 |
| build | 실행 | 1 | 1078 |
| browser | 실행 | 9 | 28344 |

원본이 있는 종류만 표시한다. 빌드·브라우저·단위 건수는 합산하지 않는다.

<details>
<summary>UI 실행 원본</summary>

- vitest `1797742682935349300-vitest/run.json`
- build `1797742688212534700-build/run.json`
- browser `1797742693039458400-browser/run.json`

</details>
<!-- /waterfall:checks -->

## 검증 1회차 · FINAL

- 검증 HEAD 5ff903b61d3019f0314559d2ac33df73184fb28a · 트리 66bfe56f707c9004dfc10fdb38a3529f87533be4
- 판정 PASS

구현에 참여하지 않은 /root/verify367이 2026-12-20 13:58:30~13:58:54 KST에 GitHub NowOne/now-msa #367 전체를 확인했다. 승인 범위는 Full HIGH Batch 1단계다. D:/nowworks/wt/task367/now-msa의 local/task367에서 기준과 규칙 c5c343dce642b6e3f9c89e5e2da319379dab5668, 계획 180e93ecb8ed0fac9dab6b5e52dcc85b468846ba를 대조했다. 시작과 종료 시 변경 8파일·인덱스·트리가 일치하고 git diff --check가 통과했다.

1~2번은 공개 계약에 맞춘 단언 변경, 비공개 경로 차단, 30초 제한과 늦은 응답 폐기를 확인했다. 3~5번은 교정·수정·실패 호출 수와 미리보기, 해제 후 수동 조회, 자동 게시·변경 0건을 대조했다. 6번은 Vitest 5.1.2로 fnm exec --using=24 pnpm.cmd --dir now-ui/now-js test src/a2ui/ai.test.ts src/a2ui/catalog.test.ts --reporter=verbose를 직접 실행했다. 18개 모두 통과하고 종료 코드는 0이었다. 나머지 단계 검사 원본과 최종 실행 5건의 후보가 일치했다. 미해결 결함은 없으며 실제 모델 평가는 별도다.

## 승인과 예산

보고서 작성 시점 적극 실행 651 초. 기본 한도 120분·35파일·6커밋 안에서 보고서 포함 9파일·2커밋을 사용한다. 이후 승인과 통합 결과는 아래에 기록했다.

<a id="integration"></a>

## 최종 승인과 로컬 통합

2026-12-20 14:08 KST에 작업지시자가 최종 결과와 local/devel 통합을 승인했다. 독립 검증 후 보고서만 추가한 local/task367의 1596d383e를 a092c59d7로 병합했다. 두 커밋의 트리 483015c141693e8c45e70669665241034afca80a가 일치했다.

Node 24.24.0과 pnpm 10.34.10에서 전체 단위 검사 176건, 선택 앱과 SPA 빌드, 게시 5건과 Studio 9건을 다시 실행해 모두 통과했다. 체크아웃 줄바꿈이 HTML 템플릿과 자산 해시에 반영됐다. 줄바꿈과 파일명 해시 참조를 정규화한 뒤 소스 106개와 자산 16개가 모두 일치했다. 원본 저장소의 aiworks/.scratch/task_m6_367/integration에 검사와 비교 로그를 보관했다. Graphify를 한 번 갱신했다.

승인과 통합 기록까지 9파일, 4커밋이다. 원격 반영·이슈 종료와 작업 공간 정리는 이번 승인 범위에서 제외했다.

## 이슈 종료와 작업 공간 정리

작업지시자의 별도 승인으로 2026-12-20 14:12:08 KST에 [#367](https://github.com/NowOne/now-msa/issues/367)을 완료로 종료했다. 검사 원본과 상태 파일은 원본 저장소의 aiworks/.scratch/task_m6_367 및 aiworks/.scratch/workflow/state에 복사하고 SHA-256으로 대조했다. 병합된 local/task367 브랜치와 전용 Worktree를 삭제하고 등록과 디렉터리가 남지 않았음을 확인했다. 원격 브랜치는 변경하지 않았다.
