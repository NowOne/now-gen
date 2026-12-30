# [1.0 안정화 01] 개인 설정 파일 없이 클라이언트 계약 시험 9건 실행

Status: ready-for-agent

공식 이슈 [#270](https://github.com/NowOne/now-msa/issues/270) · 등록 전 초안 보관용

[작업 순서](../README.md) · [요구사항](../../../../docs/prd/now-msa/PRD.md#req-179) · [기능 기준](../../../../docs/prd/now-msa/ACCEPTANCE.md#req-179) · [검증 현황](../../../../docs/prd/now-msa/STATUS.md#quality)

- 대상　now-cm-client
- 관련 조건　REQ-179.1 · 기본 검사 재현
- 선행 관계　다른 안정화 작업과 독립적으로 재현하고 검증할 수 있다.

## 개선할 동작

개발자 개인 환경의 bandisnc.clientapi.properties를 읽지 못해 ClientHttpApiTest 4건과 CmClientApiManagerTest 5건이 요청·응답을 확인하기 전에 중단됐다. 새 환경에서도 API 계약이 깨졌는지 확인할 수 있어야 한다.

기본 시험을 전용 설정과 로컬 HTTP 대역으로 재현한다. 외부 연동에서만 검증할 내용은 준비 조건과 별도 실행 방법을 문서화한다.

## 수락 조건

- [ ] 개인 설정 파일과 외부 서버가 없는 환경에서 변경 전 실패 위치와 실행 대상 9건을 기록한다.
- [ ] 동일한 9건이 요청·응답에 대한 기존 검증을 유지하면서 실제로 실행되고 통과한다. 실패 응답이나 잘못된 입력도 기대대로 처리된다.
- [ ] 특정 사용자의 경로·실제 자격 증명·외부 서비스에 의존하지 않는다. 기본 시험에 자격 증명을 추가하지 않는다.
- [ ] 선별 시험과 모듈 전체 시험을 각각 실행한다. 설정을 고친 뒤 드러난 별도 실패는 구분해 기록하고 검사를 삭제하거나 비활성화하지 않는다.

## 검증과 제외 범위

저장소 루트에서 변경 전후 같은 선별 시험을 실행한다. [Gradle 실행 기준](../../../../docs/manual/gradle.md)을 따른다.

```bash
./gradlew --console=plain :now-cm:now-cm-client:test --rerun --tests '*ClientHttpApiTest' --tests '*CmClientApiManagerTest'
```

운영 HTTP 클라이언트 교체, 외부 서비스 접속, 암호 모듈의 별도 실패 복구는 제외한다.

[공통 완료 기준](../../../../docs/prd/now-msa/DOD.md#evidence)에 따라 비교한 커밋, 환경, 테스트별 기대값·결과, 실행·실패·미실행 수와 회귀 근거를 남긴다. 미실행은 통과로 세지 않는다.

## Comments

- 2026-12-16 · [최초 구현 조사](../../../../docs/prd/now-msa/GAP-ANALYSIS.md#evidence) 기준 로컬 초안이다. 착수 시 현재 동작과 기존 이슈의 범위를 다시 비교한다.
