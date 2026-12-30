---
provider: github
project: NowOne/now-msa
issue: 262
milestone: m4
branch: local/task262
base_commit: 94996d61489cb457a5094b29037925c19d36e9a2
version: 1
mode: INTERACTIVE
tier: Standard
risk: MEDIUM
---

# [#262](https://github.com/NowOne/now-msa/issues/262) [품질 07/12] 검증 이력과 도메인별 상태를 표시하는 Quality Dashboard 구축 · 통합계획 v1

2026-12-15 확인한 공식 요구를 따른다. 작업지시자의 #258~267 전체 승인으로 계획·구현·검증·결과 기록을 진행한다. 운영 정책과 배포 구성은 유지한다.

## 목표

개발자가 측정 결과를 커밋과 모듈별로 비교하고 원인 보고서까지 열 수 있게 한다.

## 수락 조건

- 로컬 JSON을 읽어 네트워크 연결 없이 열리는 HTML을 만든다. 수집 결과에 포함된 텍스트를 안전하게 표시한다.
- 현재 수치·분모·누락·실행 시각과 원문 근거를 보여준다. 비교 가능한 두 실행에서만 증감을 표시한다.
- 비교 대상 없음, 부분 결과, 실패 및 잘못된 입력을 검증한다. 색상 없이도 상태를 구별할 수 있게 한다.

## 구현 및 검증

1. JSON v1 통계·근거·상태를 안전한 로컬 HTML로 변환한다.
2. #257 자료로 비교 표시·보류·잘못된 입력·링크를 확인한다.

변경 범위는 scripts/quality/dashboard.py와 테스트, docs/manual/quality/dashboard.md 및 이 이슈의 계획·할 일·검증·결과 기록이다. 개발 검증 절차에 영향을 주므로 Standard MEDIUM으로 분류한다. 생성 테스트·운영 DB·게시·유료 실행을 제외한다.

필수 검사는 python -B -m unittest discover -s scripts/quality 및 python -B scripts/quality/dashboard.py build/quality/index.html aiworks/report/2026_12/task_m4_257/[AB][12].json 및 git diff --check다. #257의 서비스 2실패·1비활성은 비교 관찰용으로 유지하고 신규 실패를 구분한다. 전체 변경은 별도 검증자가 verify로 검토하고 [독립 판정](../../working/2026_12/task_m4_262_verify.md)에 남긴다.
