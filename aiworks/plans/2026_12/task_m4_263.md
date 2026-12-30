---
provider: github
project: NowOne/now-msa
issue: 263
milestone: m4
branch: local/task263
base_commit: 71b5e7fa8983e9e8ecb9847b0917d1525bb493e5
version: 1
mode: INTERACTIVE
tier: Standard
risk: MEDIUM
---

# [#263](https://github.com/NowOne/now-msa/issues/263) [품질 08/12] evaluate와 verify의 상태·발견 이력을 대시보드에 연동 · 통합계획 v1

2026-12-15 확인한 공식 요구를 따른다. 작업지시자의 #258~267 전체 승인으로 계획·구현·검증·결과 기록을 진행한다. 운영 정책과 배포 구성은 유지한다.

## 목표

단계 완료, 발견 해결, 독립 검증 판정을 서로 분리하고 동일 발견의 중복 집계를 방지한다.

## 수락 조건

- 평가 회차 README, 프로젝트별 보고서, 독립 검증 결과에서 원본 위치와 기준 커밋을 보존한다.
- 회차 내 발견 ID는 한 번만 집계한다. 타 회차와의 연속성은 명시적 재사용 근거가 있을 때만 연결한다.
- PARTIAL·HOLD·N/A·STALE 및 검증 생략은 통과로 환산하지 않는다. AM 재평가와 다른 도메인이 공유하는 ID로 대조하고 원문은 수정하지 않는다.

## 구현 및 검증

1. 평가 README의 회차별 ID·단계 이력과 원문 보고서 커밋을 분리한다.
2. 검증 판정을 별도 표시하고 재평가·타 도메인·상태 표본과 대조한다.

변경 범위는 scripts/quality/history.py, test_history.py, dashboard.py와 dashboard.md 및 이 이슈의 계획·할 일·검증·결과 기록이다. 개발 검증 절차에 영향을 주므로 Standard MEDIUM으로 분류한다. 생성 테스트·운영 DB·게시·유료 실행을 제외한다.

필수 검사는 python -B -m unittest discover -s scripts/quality 및 python -B scripts/quality/dashboard.py build/quality/history.html 'aiworks/report/2026_12/task_m4_257/[AB][12].json' --round aiworks/agents/evaluation/reports/2026-12-12 --verify aiworks/working/2026_12/task_m4_257_verify.md 및 git diff --check다. #257의 서비스 2실패·1비활성은 비교 관찰용으로 유지하고 신규 실패를 구분한다. 전체 변경은 별도 검증자가 verify로 검토하고 [독립 판정](../../working/2026_12/task_m4_263_verify.md)에 남긴다.
