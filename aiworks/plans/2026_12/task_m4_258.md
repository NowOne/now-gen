---
provider: github
project: NowOne/now-msa
issue: 258
milestone: m4
branch: local/task258
base_commit: 45dbdf5315f47fb3c8102bc615918614a65be4e6
version: 1
mode: INTERACTIVE
tier: Standard
risk: MEDIUM
---

# [#258](https://github.com/NowOne/now-msa/issues/258) [품질 03/12] Gradle Quality Gate와 모듈별 검증 범위 구현 · 통합계획 v1

2026-12-15 확인한 공식 요구를 따른다. 작업지시자의 #258~267 전체 승인으로 계획·구현·검증·결과 기록을 진행한다. 운영 정책과 배포 구성은 유지한다.

## 목표

매번 수동으로 조합하는 검증 명령을 변경 범위에 맞춰 반복 실행하고 실패 근거를 보존한다.

## 수락 조건

- qualityQuick, qualityGate -Pdomain=now-am, qualityFull의 대상과 태스크 의존성을 문서화하고 알 수 없는 대상은 거절한다.
- 변경 모듈의 컴파일·포맷·테스트와 소비 모듈 회귀를 구분한다. AM의 경우 두 모듈 인가 검증을 함께 선택한다.
- 검증 실패·실행 오류·필수 결과 누락을 각각 재현한다. 미실행을 성공으로 반환하지 않는다. 초기 CI는 관찰 모드로 운영한다.
- 실행 전후 소스 트리를 대조하고 생성·배포·외부 DB 접속이 포함되지 않음을 확인한다.

## 구현 및 검증

1. Windows에서 기존 수집기와 실패 재현을 복구하고 AM 및 관리자 검증을 등록한다.
2. 오류·미실행 판정과 소스 불변, 필터 및 재실행을 대조한다.

변경 범위는 build.gradle, gradle/quality.gradle, scripts/quality 수집기와 테스트, docs/manual/gradle.md 및 이 이슈의 계획·할 일·검증·결과 기록이다. 개발 검증 절차에 영향을 주므로 Standard MEDIUM으로 분류한다. 생성 테스트·운영 DB·게시·유료 실행을 제외한다.

필수 검사는 python -B -m unittest discover -s scripts/quality 및 qualityQuick, qualityGate -Pdomain=now-am, qualityFull --dry-run, 대상 거절 확인 및 git diff --check다. #257의 서비스 2실패·1비활성은 비교 관찰용으로 유지하고 신규 실패를 구분한다. 전체 변경은 별도 검증자가 verify로 검토하고 [독립 판정](../../working/2026_12/task_m4_258_verify.md)에 남긴다.
