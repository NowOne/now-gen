---
provider: github
project: NowOne/now-msa
issue: 264
milestone: m4
branch: local/task264
base_commit: 45dbdf5315f47fb3c8102bc615918614a65be4e6
version: 1
mode: INTERACTIVE
tier: Standard
risk: MEDIUM
---

# [#264](https://github.com/NowOne/now-msa/issues/264) [품질 09/12] AI Benchmark 표준 과제 10개와 독립 채점 기준 설계 · 통합계획 v1

2026-12-15 확인한 공식 요구를 따른다. 작업지시자의 #258~267 전체 승인으로 계획·구현·검증·결과 기록을 진행한다. 운영 정책과 배포 구성은 유지한다.

## 목표

같은 개발 과제로 모델·Skills·기준 코드 변경 효과를 비교할 수 있게 과제와 채점 조건을 고정한다.

## 수락 조건

- 조회·DTO 변경·역할 부여 기간·JPA 매핑·캐시·동시성·GraphQL·REST 교체·관리 화면·작업 재개의 10개 과제를 정의한다.
- 각 과제에 기준 커밋, 공개 요구, 허용 경로, 예산, 회귀 범위, 독립 채점 기준과 실패 조건을 명시한다. AM부터 시범 적용한다.
- 기능 30·회귀 20·구조 15·정합성 및 보안 15·테스트 10·유지보수 5·범위 5점으로 채점한다. 중대 위반은 별도로 실패 처리한다.
- 정답·비공개 검사는 작업자 접근 범위 밖에 둔다. 기존 평가 보고서와 정답 이력의 노출을 점검한다.

## 구현 및 검증

1. AM 과제별 기준과 공개 범위를 고정한다.
2. 경로·가중치·채점 격리와 노출을 검토한다.

변경 범위는 scripts/quality/benchmark.json, test_benchmark_spec.py, docs/manual/quality/benchmark.md 및 이 이슈의 계획·할 일·검증·결과 기록이다. 개발 검증 절차에 영향을 주므로 Standard MEDIUM으로 분류한다. 생성 테스트·운영 DB·게시·유료 실행을 제외한다.

필수 검사는 python -B -m unittest discover -s scripts/quality -p test_benchmark_spec.py 및 git diff --check다. #257의 서비스 2실패·1비활성은 비교 관찰용으로 유지하고 신규 실패를 구분한다. 전체 변경은 별도 검증자가 verify로 검토하고 [독립 판정](../../working/2026_12/task_m4_264_verify.md)에 남긴다.
