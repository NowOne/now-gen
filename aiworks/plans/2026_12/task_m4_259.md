---
provider: github
project: NowOne/now-msa
issue: 259
milestone: m4
branch: local/task259
base_commit: 9803a6017e38c03d92d8172e90cc2e1d4390c7fe
version: 1
mode: INTERACTIVE
tier: Standard
risk: MEDIUM
---

# [#259](https://github.com/NowOne/now-msa/issues/259) [품질 04/12] ArchUnit으로 모듈 의존 규칙과 예외 검증 · 통합계획 v1

2026-12-15 확인한 공식 요구를 따른다. 작업지시자의 #258~267 전체 승인으로 계획·구현·검증·결과 기록을 진행한다. 운영 정책과 배포 구성은 유지한다.

## 목표

서비스가 저장소 계약을 통하고 도메인 간 호출이 공개 경계를 지키는지 자동으로 확인한다.

## 수락 조건

- 아키텍처 매뉴얼과 실제 Gradle 구성을 대조해 AM 서비스·저장소·인터페이스 규칙을 확정한다. AM의 HR JPA 의존 등 기존 예외는 근거와 적용 범위를 기록한다.
- 격리한 허용·위반 예제로 규칙을 검증하고 검사한 클래스가 0개인 경우를 탐지한다.
- 기준선의 기존 예외와 신규 위반을 분리해 클래스·참조 경로·수정 방향을 출력한다. 테스트 의존성만 추가한다.

## 구현 및 검증

1. AM 서비스·저장소·inter 및 외부 업무 의존을 검사하는 허용·위반·빈 입력 표본을 만든다.
2. 실제 AM 클래스 디렉터리와 Gradle 선언에서 기존 HR 예외를 분리한다.

변경 범위는 now-am-persistence-jpa의 빌드와 AmArchitectureTest, docs/manual/quality/am-architecture.md 및 이 이슈의 계획·할 일·검증·결과 기록이다. 개발 검증 절차에 영향을 주므로 Standard MEDIUM으로 분류한다. 생성 테스트·운영 DB·게시·유료 실행을 제외한다.

필수 검사는 :now-am:now-am-persistence-jpa:test --tests com.nowone.am.architecture.AmArchitectureTest :now-am:now-am-persistence-jpa:spotlessCheck 및 git diff --check다. #257의 서비스 2실패·1비활성은 비교 관찰용으로 유지하고 신규 실패를 구분한다. 전체 변경은 별도 검증자가 verify로 검토하고 [독립 판정](../../working/2026_12/task_m4_259_verify.md)에 남긴다.
