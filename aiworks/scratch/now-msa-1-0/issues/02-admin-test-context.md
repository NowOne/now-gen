# [1.0 안정화 02] 관리자 기본 컨텍스트와 이벤트 리스너 시험 설정 분리

Status: ready-for-agent

공식 이슈 [#271](https://github.com/NowOne/now-msa/issues/271) · 등록 전 초안 보관용

[작업 순서](../README.md) · [요구사항](../../../../docs/prd/now-msa/PRD.md#req-179) · [기능 기준](../../../../docs/prd/now-msa/ACCEPTANCE.md#req-179) · [검증 현황](../../../../docs/prd/now-msa/STATUS.md#quality)

- 대상　now-admin-mvc-server
- 관련 조건　REQ-179.1 · 서버 시험 재현
- 선행 관계　다른 안정화 작업과 독립적으로 재현하고 검증할 수 있다.

## 개선할 동작

BdsHrWebServerApplicationTests.contextLoads가 이벤트 시험용 InventoryConfig와 기존 amRoleSubjectJPAdapterRepository의 빈 정의 충돌로 실패했다. 실제 실행 JAR은 기동한 기록이 있어 시험 구성의 차이부터 확인한다.

기본 서버 컨텍스트에는 운영 조립이 유지되고 이벤트 시험에서만 필요한 대역이 쓰이도록 시험 설정의 적용 범위를 좁힌다.

## 수락 조건

- [ ] 기본 컨텍스트 단독 실행과 이벤트 리스너 시험을 함께 실행한 경우를 비교해 충돌 원인을 재현한다.
- [ ] 기본 컨텍스트가 정상으로 로드되고 이벤트 시험 전용 대역이 기본 구성에 들어가지 않는다.
- [ ] RegisteredEventListener 계열의 등록·이력·트랜잭션·롤백 시험은 기존 단언을 유지하며 기본 컨텍스트와 함께 통과한다.
- [ ] 관리자 서버 모듈 전체 시험을 재실행해 새 실패와 누락이 없음을 확인한다. 별도 환경이 필요한 A2UI 브라우저 시험은 결과를 구분한다.

## 검증과 제외 범위

저장소 루트에서 변경 전후 같은 선별 시험을 실행한다. [Gradle 실행 기준](../../../../docs/manual/gradle.md)을 따른다.

```bash
./gradlew --console=plain :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*BdsHrWebServerApplicationTests' --tests '*RegisteredEventListener*Test'
```

전역 빈 덮어쓰기 허용, 운영 리스너 등록 정책 변경, 시험 제외로 충돌을 숨기는 변경은 하지 않는다.

[공통 완료 기준](../../../../docs/prd/now-msa/DOD.md#evidence)에 따라 비교한 커밋, 환경, 테스트별 기대값·결과, 실행·실패·미실행 수와 회귀 근거를 남긴다. 미실행은 통과로 세지 않는다.

## Comments

- 2026-12-16 · [최초 구현 조사](../../../../docs/prd/now-msa/GAP-ANALYSIS.md#evidence) 기준 로컬 초안이다. 착수 시 현재 동작과 기존 이슈의 범위를 다시 비교한다.
