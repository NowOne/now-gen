---
provider: github
project: NowOne/now-msa
issue: 267
milestone: m4
branch: local/task267
base_commit: 263c088b52c40ab439b648145853a338f003b082
version: 1
mode: INTERACTIVE
tier: Standard
risk: MEDIUM
---

# [#267](https://github.com/NowOne/now-msa/issues/267) [품질 12/12] 시범 도입 전후 비교와 다음 도메인 확대 판단 · 통합계획 v1

2026-12-15 확인한 공식 요구를 따른다. 작업지시자의 #258~267 전체 승인으로 계획·구현·검증·결과 기록을 진행한다. 운영 정책과 배포 구성은 유지한다.

## 목표

세 도구가 결함 발견과 개발 품질에 미친 효과를 now-am의 동일 범위에서 평가한다.

## 수락 조건

- 동일 조건의 기준선과 최신 결과를 대조해 신규·해결·재발·보류, 검출력 및 수행 시간을 보고한다.
- 모델과 규칙 비교는 같은 과제·예산·도구 조합별로 표본 수와 분산, 재작업·비용을 제시한다. 비교 불가 항목은 따로 표시한다.
- 세 도구별 유지·보완·중단 판단과 다음 도메인 확대 조건을 제시한다. 결과와 원본 증거의 연결을 재검증한다.

## 구현 및 검증

1. 동일 Windows 환경에서 #258과 최신 AM 표본을 두 번씩 실행해 비교한다.
2. 검출력·비용·분산·보류 근거 및 CI 결과를 검토하고 확대 조건을 기록한다.

변경 범위는 aiworks/report/2026_12/task_m4_267의 전후 원문과 분석 및 scripts/quality/test_pilot_evidence.py 및 이 이슈의 계획·할 일·검증·결과 기록이다. 개발 검증 절차에 영향을 주므로 Standard MEDIUM으로 분류한다. 생성 테스트·운영 DB·게시·유료 실행을 제외한다.

필수 검사는 python -B -m unittest discover -s scripts/quality 및 전후 4쌍 JSON의 기준·검사·해시·사례별 일치 검사와 독립 결과 대조 및 git diff --check다. #257의 서비스 2실패·1비활성은 비교 관찰용으로 유지하고 신규 실패를 구분한다. 전체 변경은 별도 검증자가 verify로 검토하고 [독립 판정](../../working/2026_12/task_m4_267_verify.md)에 남긴다.
