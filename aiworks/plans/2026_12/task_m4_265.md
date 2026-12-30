---
provider: github
project: NowOne/now-msa
issue: 265
milestone: m4
branch: local/task265
base_commit: 5709392c988416265774d9534bdfd1334b725355
version: 1
mode: INTERACTIVE
tier: Standard
risk: MEDIUM
---

# [#265](https://github.com/NowOne/now-msa/issues/265) [품질 10/12] AI Benchmark 격리 실행과 반복 측정·비교 구현 · 통합계획 v1

2026-12-15 확인한 공식 요구를 따른다. 작업지시자의 #258~267 전체 승인으로 계획·구현·검증·결과 기록을 진행한다. 운영 정책과 배포 구성은 유지한다.

## 목표

같은 조건에서 한 번에 한 변수만 바꾸고 작업 성공률과 시간·비용을 함께 기록한다.

## 수락 조건

- 작업별 독립 공간과 합성 데이터, 접근 가능한 문서·도구·시간·비용 상한을 고정한다. 기존 저장소와 사용자의 미커밋 파일을 보호한다.
- 후보를 고정한 뒤 분리된 채점 단계에서 결과를 기록한다. 중단·환경 실패·비용 미확인을 구별한다.
- AM 시범 과제로 동일 조건 반복과 단일 변수 비교를 검증한다. 표본 수·실패·재작업·사용자 개입과 측정 가능 비용을 제시한다. 유료 실행은 별도 승인 범위로 둔다.

## 구현 및 검증

1. 과제별 격리·합성 입력·비용 제한과 후보 해시 검사를 구현한다.
2. 고정된 무상 시범에서 규칙만 바꾸어 반복하고 독립 채점 결과를 비교한다.

변경 범위는 scripts/quality/benchmark.py 및 테스트, docs/manual/quality/benchmark.md와 회차별 시범 기록 및 이 이슈의 계획·할 일·검증·결과 기록이다. 개발 검증 절차에 영향을 주므로 Standard MEDIUM으로 분류한다. 생성 테스트·운영 DB·게시·유료 실행을 제외한다.

필수 검사는 python -B -m unittest discover -s scripts/quality 및 AM-01 공개 묶음, 제출 해시와 시범 6회 검산 및 git diff --check다. #257의 서비스 2실패·1비활성은 비교 관찰용으로 유지하고 신규 실패를 구분한다. 전체 변경은 별도 검증자가 verify로 검토하고 [독립 판정](../../working/2026_12/task_m4_265_verify.md)에 남긴다.
