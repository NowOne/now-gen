# [#241](https://github.com/NowOne/now-msa/issues/241) 후속 작업 · 소속 변경 JPQL의 저장소 분리

[소속 어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java)의 직접 작성한 JPQL 네 건을 각 엔티티의 Spring Data JPA 저장소로 옮겼다. 변경 전후 소속 테스트 77건이 모두 통과했다. 2026-12-14 작업지시자가 이 대화에서 “local/devel 반영.”으로 JPQL 분리(`528b59b7f`)와 다중 DB 작성 기준(`ab1e042d4`)의 로컬 통합을 승인했다.

2026-12-14 · V1.0.0 · Light / MEDIUM · `local/task241` · [기존 결과보고서](task_m100_241_report.md)

## 변경과 검토

작업지시자가 사용자 행 잠금은 사용자 저장소로, 나머지 세 쿼리는 소속 저장소로 옮기도록 승인했다. 기준 커밋 `e4c5d2e6f`와 통합 커밋 `b0fa9438f`의 파일 트리가 동일함을 확인했다.

- [HrUserJPARepository](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrUserJPARepository.java)의 `findByOidForUpdate`로 첫 소속 등록 시에도 사용자 행을 잠근다.
- [HrGroupUserJPARepository](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java)에서 소유자 OID만 먼저 조회하고, 활성 일반 소속과 대표 소속의 잠금 조회를 각각 제공한다.
- 어댑터가 사용자 OID 순서로 잠금을 획득하고 소속을 다시 읽어 소유자를 확인한다. 쓰기 트랜잭션, `PESSIMISTIC_WRITE`, `EntityManager.refresh`, 예외와 DTO 변환은 유지했다. 대표 중복 확인에는 기존 최대 2건 제한을 적용한다.
- [격리 DB 테스트 준비 코드](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserIntegrationSupport.java)에서 같은 사용자 JPA 저장소를 두 어댑터에 주입한다. DBML과 서비스 계약은 변경하지 않았다.

## 검증

```sh
./gradlew --offline --console=plain \
  :now-hr:now-hr-service-default:test --rerun \
  --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest \
  --tests com.nowone.hr.service.impl.HrGroupUserPeriodOverlapTest \
  --tests '*HrGroupUserConcurrencyIntegrationTest' \
  --tests '*HrGroupUserSchemaIntegrationTest' \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck
./gradlew --offline --console=plain --continue \
  :now-hr:now-hr-service-default:test --rerun \
  :now-hr:now-hr-persistence-jpa:test \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck
git diff --check
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

- 대상 실행과 형식 검사 모두 변경 전후 종료 0. 서비스 40건, 기간 6건, 동시성·업무 24건, 스키마 7건 통과. 기존 테스트 단언은 유지했다.
- 전체 회귀 종료 1. 서비스 179건 중 145건 통과, 기존 34건 실패. [기준선](../../working/2026_12/task_m100_241_stage4.md)의 JUnit XML과 비교한 테스트명·예외 유형·정규화한 메시지 첫 줄의 앞 170자 차이 0건. JPA 모듈 자체 테스트는 NO-SOURCE다.
- 변경분 검사와 Graphify 갱신 종료 0. 격리 H2를 사용했고 운영 DB에서 잠금 동작은 확인하지 않았다. #242는 중지 상태를 유지한다.

## 후속 요청 · 쿼리 작성 기준

작업지시자가 JPQL의 저장소 선언과 네이티브 SQL의 다중 DB 지원을 공통 기준으로 요청했다. [JPA 가이드](../../../docs/manual/persistence-jpa-guide.md#쿼리-작성-위치와-다중-db-지원)에 작성 위치와 DB별 검증 방법을 명시하고 [프로젝트 운영 규칙](../../../AGENTS.md)과 [Java 코딩 규칙](../../../.agents/skills/java-coding-standards/SKILL.md)에서 연결했다.

`CommonSettingConfig`의 공통·DB별 리소스 선언 순서와 XML 6개의 구문을 확인했다. 예시 키 `query.cmm.tree.children.path.update`는 공통·H2 XML 모두 `parentOid`와 `depthOffset`을 받는다. 문서 링크와 변경분을 검사했다. 이번 기준 추가는 문서만 변경해 빌드·DB 실행·Graphify 갱신을 생략했다.
