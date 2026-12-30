# [#395](https://github.com/NowOne/now-msa/issues/395) now-js 단독 빌드

[통합계획](../../plans/2026_12/task_m6_395.md) · Full HIGH Batch · 최종 승인 대기

now-js만 복사한 환경에서 오프라인 설치와 전체 UI 검사를 통과했다. 제품 4곳과 시험 14곳의 외부 import를 제거했다. 소비자·렌더러·스튜디오 검사도 내부 카탈로그를 사용한다. 서버·라우팅·스키마·생성 타입과 공개 경로는 유지했다.

## 검사와 복원

- Node 24.24.0과 pnpm 10.34.10에서 변경 전 `python -B scripts/worktree.py ui --install`, 변경 후 `python -B scripts/worktree.py ui`를 실행했다. 양쪽 모두 29파일 176건이 통과했다. 허용 목록 18건을 먼저 지운 시점에는 구조 검사가 app.ts의 외부 카탈로그를 거부했다.
- [입력 목록](../../../now-ui/now-js/inputs/manifest.json)에 원본 커밋과 소유 모듈, LF 기준 SHA-256을 고정했다. 저장소 UI 검사에서 [원본 대조](../../../scripts/nowjs_inputs.py)를 실행한다. 복사본의 카탈로그나 SDL 원본에 공백을 추가하면 입력 불일치로 실패한다. 격리본에서 SDL 해시를 0으로 바꾸면 codegen:check가 실패한다. 각 입력 복원 후 통과했다.
- [단독 빌드 절차](../../../now-ui/now-js/README.md)에 따라 node_modules와 dist 없이 격리했다. 로컬 근거는 build/ui395.log, build/isolated395.log, build/drift395.log와 build/workflow395.log다. 배포 패키지 57파일 중 시험 유출 0건이다. README만 이전 버전으로 바꾸고 다시 묶어 기준 해시 `aee5fa74b536109d27aa7601f5a9e8bd68cac779772e030e2917a7dc274c8aff`를 재현했다.
- 등록된 품질 도메인이 없어 scope가 NOT_APPLICABLE을 반환했다. UI 전체 회귀와 `python -B scripts/check_workflow.py --base 9dd0c5f74`로 검사했다. 문서 검사는 기본 Python의 graphql 모듈 누락을 확인하고 기존 docs-tools로 재실행해 오류 0건이었다.
- 원격 CI와 운영 배포는 실행하지 않았다. 앱 715.13 kB 경고와 실제 첫 전송량은 #396에서 구분한다. 장애 시 직전 검증 커밋의 입력과 소비 코드를 함께 복원한다.

## 검증 1회차 · FINAL

- 구현 미참여 검증자 /root/verify395 · 2026-12-20 21:03~21:03:42 KST · Windows · 위 고정 도구
- #390 반영 후 Batch 계속 지시와 기준 커밋의 운영 규칙을 적용했다. local/task395 · D:/nowworks/wt/task395/now-msa · 1단계 누적 26파일
- 기준 커밋 `9dd0c5f74e4d0ca77eebe666e762e05ce3e08fb8`
- 검증 대상 커밋 `9bf89e574c4d1e237e8decdc9e5c72b460287d82`
- 검증 대상 트리 `e087ff80fe82243d52727ca552d7b99111f82401`

| 조건 | 독립 확인 결과 | 판정 |
|---|---|---|
| AC-01 | 격리 구조 재검사에서 외부 참조 0건. 시험 7파일의 import만 변경했다. TS·JS 포함과 단언 유지. | PASS |
| AC-02 | 원본 검사와 격리 codegen 일치 검사 재통과. SDL 60개와 세 가지 실패 및 복원 근거 확인. | PASS |
| AC-03 | 양쪽 타입·린트·형식·176건·빌드·소비자 통과. 입력 160개와 앱 9개·라이브러리 54개·SPA 15개가 바이트 단위로 일치했다. CSS와 exports 유지. | PASS |

- 두 패키지의 SHA-256은 `116b6f95d4b1526b1cec9a324a8869b886a26990a81e4b3b8d92aae73565b8ff`로 같다. 검증 전후 HEAD와 트리가 일치했다. 신규 실패와 누락은 없다.
- 판정 PASS

도구 회귀 232건과 문서 검사 오류 0건을 확인했다. 보고서 포함 27파일과 2커밋, 사전 점검을 포함한 적극 실행 약 11분을 사용했다. 기본 한도는 35파일·6커밋·120분이다.

최종 승인과 로컬 통합은 대기 중이다. #396은 #393·#394·#395 반영 후 진행한다.

## 최종 승인과 로컬 통합

작업지시자가 #395 최종 승인과 local/devel 통합을 명시했다. #393·#394가 포함된 0b1aedeb2의 구조 검사 기준에서 외부 참조 18개만 제거해 충돌을 해결했다. 후보 f7ce97620e35f3f41c9f740c10eee0a9dee4bec9에서 python -B scripts/worktree.py ui --install로 30파일 177건, 앱·SPA와 공개 소비자 검사를 통과했다. 근거는 build/395integration/ui.log에 있다. 원격 변경·이슈 종료·작업 트리 정리는 보류한다.

## 이슈 종료와 작업 트리 정리

작업지시자 승인에 따라 GitHub #395 종료를 확인했다(COMPLETED, 2026-12-20T13:54:03Z). 통합된 local/task395 브랜치와 작업 트리를 삭제했다. 원본 저장소 build/closed-issues/395 아래에 검증 자료를 보존했다. 자동 대조 도구가 승인본의 커밋·트리 두 줄 표기를 인식하지 못해 승인 당시와 통합 후 보고서의 FINAL 1회차 PASS, 커밋과 트리 해시, 승인 전 보고서 단독 변경을 Git 원본과 직접 대조했다.
