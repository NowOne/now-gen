# [#255](https://github.com/NowOne/now-msa/issues/255) 그룹 등록자와 수정자 기록 · 최종 보고

관리자 A가 만든 그룹을 B가 수정하면 최초 등록자는 A, 수정자는 B로 남는다. 부서와 가상그룹 모두 요청에 C를 지정하거나 처리자 값을 생략해도 같은 결과가 저장됐다. HR 367건과 관리자 검사 11건을 통과했다. 독립 검증 1회차 판정은 **PASS**다. 작업지시자의 최종 승인을 요청한다.

## 1. 승인과 범위

V1.0.0 · NowOne · `local/task255` · Full HIGH · Batch

- 작업지시자가 [수행계획 v1](../../plans/2026_12/task_m100_255.md)과 업무 기준·예산을 승인하고 [구현계획 v1](../../plans/2026_12/task_m100_255_impl.md)과 변경·검사 실행을 별도로 승인했다.
- 사전 일괄 승인으로 1~3단계를 진행했다. 개별 단계의 직접 승인은 없었다. 최종 승인과 병합·이슈 종료는 별도다.
- 결과 기록 시점에 적극 실행 약 14분, 기록 포함 12파일·4커밋이다. 승인 상한은 90분·12파일·5커밋이다.
- 단계·승인은 hyper-waterfall과 skill-router, 코드와 검사 작성은 java-coding-standards와 tdd, 최종 독립 검증은 verify를 적용했다.

## 2. 변경 동작

[그룹 GraphQL 컨트롤러](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupMutationGqlController.java#L38)에서 서버의 로그인 사용자 OID를 확인한다. 회사와 그룹 소유자, 처리자는 구분한다.

```text
[회사 선택 확인] → [로그인 사용자 확인] ── OID 없음·공백 → [접근 거부]
                                    └─ 유효 → [감사 필드 정리]
                                              ├─ 등록 → [등록자와 수정자 지정]
                                              └─ 수정 → [수정자만 지정]
```

| 입력 | 변경 전 | 변경 후 |
| --- | --- | --- |
| A가 등록하며 C 지정 | 서비스에 등록자 C가 전달됨 | 등록자·수정자 A |
| B가 일반 수정하며 C 지정 | 요청 수정자가 전달될 수 있음 | 등록자·등록 시각 보존, 수정자 B |
| 처리자 필드 생략 | 입력 변환에 로그인 사용자 적용이 없음 | 두 명령 모두 서버의 로그인 OID 사용 |
| 그룹 컨트롤러에서 유효한 사용자 OID 확인 불가 | 그룹 입력 변환에서 별도 확인 없음 | ACCESS_DENIED, 저장·그룹 이벤트 없음 |

등록은 수정과 같은 입력 변환을 거친 뒤 등록자도 같은 OID로 지정한다. 수정할 때는 등록자와 최초 등록 시각을 전달하지 않는다.

```java
processInput(input);
HrGroup.DTO dto = inputToDTO(input);
return service.add(dto.toBuilder().insertUser(dto.getUpdateUser()).build());
```

기존 GraphQL 입력과 공통 회사 확인, JPA, 전용 이동·상태 변경·삭제 명령은 유지했다. [그룹 처리자 규칙](../../../docs/reference/now-hr/membership.md#24-그룹-등록일반-수정의-처리자)에 적용 범위를 기록했다.

## 3. 검증 근거

| 단계 | 커밋 | 검사 결과 |
| --- | --- | --- |
| [1단계](../../working/2026_12/task_m100_255_stage1.md) | 73ac087ef | R 기대 A·실제 C로 실패 후 같은 검사 통과, A 16건, B 367건 |
| [2단계](../../working/2026_12/task_m100_255_stage2.md) | 651cdc92c | A 16건, I 11건, B 367건 |
| [3단계](../../working/2026_12/task_m100_255_stage3.md) | 8d21e89f0 | A 16건, I 11건, B 367건 |

아래는 실제 실행한 R·A·I·B다. 실행 전 각각 --dry-run으로 소스 생성·자동 포맷 태스크가 없음을 확인했다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrGroupMutationGqlControllerTest.usesLoginActorOnAdd'
./gradlew --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrGroupMutationGqlControllerTest' --tests '*HrGroupUserMutationGqlControllerTest' --tests '*HrUserMutationGqlControllerTest'
./gradlew --offline --console=plain --continue :now-mvc-server:now-admin-mvc-server:spotlessCheck :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*RegisteredEventListenerHrMembershipTest' --tests '*HrGroupAuditIntegrationTest' -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources
./gradlew --offline --console=plain --continue :now-hr:now-hr-graphql-service-default-controller:spotlessCheck :now-hr:now-hr-persistence-jpa:compileJava :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-service-default:test --rerun :now-hr:now-hr-persistence-jpa:test --rerun :now-hr:now-hr-inter-default:test --rerun :now-hr:now-hr-graphql-service-default:test --rerun :now-hr:now-hr-graphql-service-default-controller:test --rerun :now-hr:now-hr-cmm:test --rerun
```

- [GraphQL 검사](../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrGroupMutationGqlControllerTest.java)를 포함한 A는 B의 부분집합이다. B는 기존 359건과 신규 8건이며 서비스 317건, 연동 14건, GraphQL 서비스 12건, 컨트롤러 23건, 공통 1건이다. JPA 자체 테스트는 기존과 동일하게 NO-SOURCE다.
- I는 기존 관리자 소속 5건과 [신규 H2 검사](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/HrGroupAuditIntegrationTest.java) 6건이다. 등록과 수정을 각각 커밋하고 별도 트랜잭션에서 읽었다. 사용자 없음과 OID 누락·빈 문자열·공백 모두 신규 행 없음, 기존 행 보존, 발행 0건을 확인했다.
- 최종 합계는 378건이다. 기존 HR XML의 이름·횟수, 관리자 기준 로그와 기존 소속 검사 5개 메서드를 대조해 누락·실패·오류·건너뜀 0건을 확인했다. 대상 모듈의 포맷 검사와 git diff --check도 통과했다.
- 1단계에서 Graphify 갱신을 완료했다. SQL 파서 미설치와 일부 추출 경고가 있어 관련 코드를 직접 확인했다. 2·3단계는 테스트와 문서만 변경했다.
- [독립 검증 보고서](../../working/2026_12/task_m100_255_verify.md)에서 최초 기준 `ba0d15812312d3dada8c2c942362463a46ce036d`부터 구현 커밋 `8d21e89f0a2815457537040a4c362a830694e03c`까지의 검증 결과를 확인할 수 있다.

## 4. 한계와 복구

오류 코드는 검사 위치에 따라 달라진다. 그룹 컨트롤러에 도달했을 때 유효한 처리자가 없으면 ACCESS_DENIED로 거부한다. [공통 GraphQL 인가 처리](../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspect.java#L59)가 적용되면 비로그인 요청은 컨트롤러 호출 전에 NOT_LOGIN으로 거부될 수 있다.

Spring GraphQL 검사는 최소 스키마로 실행했다. 관리자 검사는 컨트롤러·실제 서비스·JPA와 격리 H2를 연결했고 로그인 정보 제공과 이벤트 발행은 대역을 사용했다. 운영 인증·회사 전환, 전체 서버 기동, 외부 이벤트 전달은 검사하지 않았다. 기존 데이터 정비와 F-06-009 생성기 검증은 이번 범위에 포함하지 않았다.

복구가 필요하면 적용 단계의 커밋을 역순으로 되돌리고 같은 검사를 반복한다. 1단계를 되돌리면 요청값이 처리자로 다시 전달될 수 있다. 운영 스키마 변경은 없다.
