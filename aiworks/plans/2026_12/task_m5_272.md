---
mode: BATCH
batch:
  scope: '이 문서의 허용 파일'
  budget:
    max_minutes: 180
    max_files: 30
    max_commits: 9
  forbidden: '외부 서비스 호출, 운영 DB 접근, Git 통합·push, Issue 변경'
---

# #272 생성기 시험의 임시 경로 호환성

2026-12-16 작업지시자가 1차 세 이슈의 공유 예산과 최종 검증·결과 보고를 승인했다. GitHub 원문은 작업지시자의 요청에 따라 기준 커밋의 [로컬 PRD 수락 조건](../../../docs/prd/now-msa/ACCEPTANCE.md#req-39)과 [1차 이슈 대조표](../../../docs/prd/now-msa/ISSUE-MAP.md#v110)로 대체한다. 기준은 `0140a8585`이며 Batch 전체는 Standard MEDIUM으로 관리한다.

## 허용 파일

- DbmlGenerationTest.java (`now-misc/now-cm-gen/src/test/java/com/nowone/cm/gen/`)
- 이 계획, 이슈별 로컬 상태, 작업 목록, 단계·독립 검증·최종 결과 기록, PRD 진행 근거.

## 검증 단계

1. 변경 전 실행 목록과 실패 원인을 확보하고 해당 시험을 수정한다. JUnit이 할당한 임시 디렉터리의 실제 경로를 출력 루트로 사용한다. 기본 경로 및 심볼릭 링크가 포함된 경로에서 미리보기와 충돌 보호를 실행한다.
2. 관련 모듈 Gradle 시험과 품질 검사를 실행하고 기준선과 비교한다. 독립 검증 기록과 최종 보고서를 남긴다. 품질 검사 도메인은 등록된 도메인 없음이다. 변경 범위는 시험 코드와 결과 문서이므로 Graphify 갱신은 생략한다.
