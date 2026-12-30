---
provider: github
project: NowOne/now-msa
issue: 266
milestone: m4
branch: local/task266
base_commit: 78d72fb5542ec25b2e6996940147bfbd5764ce8d
version: 1
mode: INTERACTIVE
tier: Standard
risk: MEDIUM
---

# [#266](https://github.com/NowOne/now-msa/issues/266) [품질 11/12] CI에서 품질 검사 실행과 병합 조건의 단계적 도입 · 통합계획 v1

2026-12-15 확인한 공식 요구를 따른다. 작업지시자의 #258~267 전체 승인으로 계획·구현·검증·결과 기록을 진행한다. 운영 정책과 배포 구성은 유지한다.

## 목표

로컬과 CI가 같은 검증 범위를 실행하게 하고 신뢰할 수 있는 검사만 필수 조건 후보로 선정한다.

## 수락 조건

- 깨끗한 러너에서 Wrapper·JDK와 검사 범위를 고정하고 최소 권한으로 실행한다. 생성과 게시·배포를 제외한다.
- 실패해도 요약과 근거를 보존한다. 누락·실패·건너뜀·불안정 검사 및 실행 시간 추이를 관찰한다.
- 필수화 후보와 예외·복구 절차를 정리한다. 브랜치 보호 및 병합 차단 설정은 별도 승인 후 변경한다.

## 구현 및 검증

1. 동일한 AM 표본·아키텍처·계약·검출력을 관찰하고 누락 시 실패한다.
2. 두 회차의 사례 상태·실행 시간과 근거 보존, 예외 및 복구 절차를 검증한다.

변경 범위는 .github/workflows/am-quality.yml, Wrapper 배포 체크섬, scripts/quality/observe.py와 테스트, docs/manual/quality/ci.md 및 이 이슈의 계획·할 일·검증·결과 기록이다. 개발 검증 절차에 영향을 주므로 Standard MEDIUM으로 분류한다. 생성 테스트·운영 DB·게시·유료 실행을 제외한다.

필수 검사는 python -B -m unittest discover -s scripts/quality 및 python -B scripts/quality/observe.py --offline (기존 GraphQL 한 건 및 서비스 두 건 검출은 관찰용), 워크플로 구조 확인 및 git diff --check다. #257의 서비스 2실패·1비활성은 비교 관찰용으로 유지하고 신규 실패를 구분한다. 전체 변경은 별도 검증자가 verify로 검토하고 [독립 판정](../../working/2026_12/task_m4_266_verify.md)에 남긴다.
