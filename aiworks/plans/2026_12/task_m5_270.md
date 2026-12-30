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

# #270 개인 설정을 쓰지 않는 클라이언트 계약 시험

2026-12-16 작업지시자가 1차 세 이슈의 공유 예산과 최종 검증·결과 보고를 승인했다. GitHub 원문은 작업지시자의 요청에 따라 기준 커밋의 [로컬 PRD 수락 조건](../../../docs/prd/now-msa/ACCEPTANCE.md#req-179)과 [1차 이슈 대조표](../../../docs/prd/now-msa/ISSUE-MAP.md#v110)로 대체한다. 기준은 `0140a8585`이며 #270은 암호화 수신 동작 추가 승인과 함께 Full HIGH로 재분류했다. [구현계획](task_m5_270_impl.md)을 적용한다.

## 허용 파일

- ClientHttpApiTest.java, CmClientApiManagerTest.java, ClientApiContractFixture.java (`now-cm/now-cm-client/src/test/java/com/nowone/cm/client/`)
- 이 계획, 이슈별 로컬 상태, 작업 목록, 단계·독립 검증·최종 결과 기록, PRD 진행 근거.

- ClientHttpApi.java의 응답 복호화만 추가한다. 2026-12-16 작업지시자가 기존 예산 안에서 이 파일의 수신 처리 수정을 추가 승인했다.

## 검증 단계

1. 변경 전 실행 목록과 환경 실패 원인을 확보한다.
2. 계약 시험을 수정하고 확인된 암호화 응답 수신 결함을 수정한다. 클라이언트 시험 9건의 요청 경로, 필드, 암호화 계약과 응답을 루프백에서 검증한다. 기본·명명 설정과 공개키 조회를 확인한다.
3. 관련 모듈 Gradle 시험과 품질 검사를 실행하고 기준선과 비교한다. 독립 검증 기록과 최종 보고서를 남긴다. 품질 검사 도메인은 all이다. 프로덕션 응답 처리 변경으로 Graphify 갱신을 적용한다.
