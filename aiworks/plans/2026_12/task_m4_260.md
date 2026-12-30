---
provider: github
project: NowOne/now-msa
issue: 260
milestone: m4
branch: local/task260
base_commit: 9803a6017e38c03d92d8172e90cc2e1d4390c7fe
version: 1
mode: INTERACTIVE
tier: Standard
risk: MEDIUM
---

# [#260](https://github.com/NowOne/now-msa/issues/260) [품질 05/12] JaCoCo와 PIT로 테스트 범위와 결함 검출력 측정 · 통합계획 v1

2026-12-15 확인한 공식 요구를 따른다. 작업지시자의 #258~267 전체 승인으로 계획·구현·검증·결과 기록을 진행한다. 운영 정책과 배포 구성은 유지한다.

## 목표

기존 테스트가 실행한 코드와 실제로 잘못된 동작을 구별하는 능력을 따로 측정한다.

## 수락 조건

- JDK 25·Wrapper·JUnit 호환성을 작은 AM 표본에서 확인하고 버전과 실행 비용을 기록한다.
- JaCoCo의 분기·행, PIT의 검출·생존·미실행·시간 초과 정의와 분모, 생성 코드 제외 근거를 보고한다.
- 동일 표본 반복 측정과 생존 변이 검토 후 기준을 제안한다. 미지원 환경은 보류하고 초기 임계값으로 병합을 차단하지 않는다.

## 구현 및 검증

1. 직접 작성한 접근 판정 한 클래스와 대응 테스트에 JaCoCo·PIT를 적용한다.
2. 표본을 반복하고 분모·생존 변이·비용을 확인한다.

변경 범위는 now-am-inter-default 빌드와 measurement.gradle, aiworks/report/2026_12/task_m4_260의 측정값 및 이 이슈의 계획·할 일·검증·결과 기록이다. 개발 검증 절차에 영향을 주므로 Standard MEDIUM으로 분류한다. 생성 테스트·운영 DB·게시·유료 실행을 제외한다.

필수 검사는 :now-am:now-am-inter-default:sampleCoverage :now-am:now-am-inter-default:sampleMutation 2회 및 모듈 spotlessCheck, 표본 XML 대조 및 git diff --check다. #257의 서비스 2실패·1비활성은 비교 관찰용으로 유지하고 신규 실패를 구분한다. 전체 변경은 별도 검증자가 verify로 검토하고 [독립 판정](../../working/2026_12/task_m4_260_verify.md)에 남긴다.
