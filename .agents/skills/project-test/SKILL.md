---
name: project-test
description: now-msa에서 변경 경로, 도메인, API, 브라우저, PRD 수락 조건에 맞춰 로컬 테스트를 선택하고 실패와 미실행을 구분한다.
---

# project-test 실행

1. [테스트 가이드](../../../docs/now-gen/checks.md), [Gradle 매뉴얼](../../../docs/now-gen/run.md), [생성 작업 구분](../../../docs/now-gen/patterns.md)을 확인한다.
2. 저장소 루트에서 요청한 명령에 `--plan`을 붙여 대상과 누락을 확인한다. 대상이 생략되면 `./project-test changed --plan`으로 범위를 확인한다. 계획만 요청하면 실행하지 않는다.
3. 승인 범위에서 같은 명령을 실행한다. 사용자가 명시적으로 요청할 때만 `visual --update-baseline`을 사용한다. 운영 계정이나 외부 DB를 지정하지 않는다.
4. 실행 경로의 `summary.json`과 `result.md`에서 통과·실패·누락·건너뜀 및 재현 명령을 보고한다. 연관 시험만으로 PRD 완료나 이슈 종료를 판정하지 않는다. 원본 로그와 인증 정보는 공유하지 않는다.
