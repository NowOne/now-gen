# [#255](https://github.com/NowOne/now-msa/issues/255) · 1단계 · 그룹 등록·수정의 로그인 처리자

A가 등록하고 B가 수정하면 서비스에 전달되는 등록자는 A, 수정 처리자는 B다. 컨트롤러 검사와 HR 367건으로 확인했다. 사전 일괄 승인 범위이며 추가 승인 요청은 없다.

V1.0.0 · local/task255 · Full HIGH · Batch 1~3단계 · [수행계획 v1](../../plans/2026_12/task_m100_255.md) · [구현계획 v1](../../plans/2026_12/task_m100_255_impl.md)

## 변경과 자체 검토

[그룹 컨트롤러](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupMutationGqlController.java)에서 요청 컨텍스트의 회사 확인 → 로그인 사용자 확인 → 감사 필드 정리 → 서비스 호출 순서를 유지한다. 등록 단계에서만 로그인 OID를 등록자에도 적용한다. 수정에는 최초 등록자를 넘기지 않는다.

```java
processInput(input);
HrGroup.DTO dto = inputToDTO(input);
return service.add(dto.toBuilder().insertUser(dto.getUpdateUser()).build());
```

[검사](../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrGroupMutationGqlControllerTest.java)는 두 유형에서 다른 사용자 입력과 생략, 대상·소유자 보존, 요청 시각 제거, 회사 누락과 로그인 불가 시 거부를 확인했다. Spring GraphQL의 등록 및 상속된 수정 매핑을 실행했다. 공통 처리와 기존 테스트는 변경하지 않았다.

## 검증 결과

기준은 HR 359건(서비스 317·연동 14·GraphQL 서비스 12·컨트롤러 15·공통 1)과 관리자 소속 5건이다. 기존 실패는 없으며 JPA 모듈 자체 테스트는 NO-SOURCE다.

[수행계획 §5의 명령](../../plans/2026_12/task_m100_255.md#5-검증과-중단-기준)마다 --dry-run으로 생성·자동 수정 태스크가 없음을 확인했다. XML과 로그는 `/private/tmp/now255.PI2acXdS/`에 실행별로 분리했다.

- [R](../../plans/2026_12/task_m100_255_impl.md#2-1단계--컨트롤러와-graphql-계약)의 red255R은 등록자 기대 A, 실제 C로 종료 1이었다. 같은 검사 green255R 1건 통과. one255A 16건, one255B 367건 통과. 신규 컨트롤러 8건이 추가됐다.
- 필수 검사 종료 0. B의 기존 식별자와 횟수를 대조했다. 실패·오류·건너뜀·누락이 없다. git diff --check 통과.
- GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update . 실행 완료. SQL 파서 미설치와 일부 추출 경고가 있어 Java 변경을 직접 대조했다.

## 진행 판단

승인과 단계 확인에 hyper-waterfall 및 skill-router를 적용했다. Java 동작과 회귀 기준은 java-coding-standards 및 tdd로 검토했다. 2026-12-15T17:03:12+09:00 기준 적극 실행 누적 323초, 승인 상한 5400초·12파일·5커밋 이내다. 2단계에서 실제 저장값을 확인한다. 이 커밋을 되돌리면 요청값이 다시 감사 필드에 전달될 수 있다.
