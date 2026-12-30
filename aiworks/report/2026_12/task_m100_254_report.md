# [#254](https://github.com/NowOne/now-msa/issues/254) · 그룹 이동의 순번 충돌 방지

일반 이동에서 목적지에 같은 순번이 있으면 이름 수정까지 함께 거부한다. 전용 명령은 형제를 한 칸씩 밀고 요청한 자리에 배치한다. HR 359건과 [독립 검증](../../working/2026_12/task_m100_254_verify.md)으로 결과를 확인했다. 작업지시자의 최종 승인을 요청한다.

## 1. 승인과 범위

V1.0.0 · NowOne · `local/task254` · Full HIGH · Batch

- **직접 승인**　1안과 [수행계획 v1](../../plans/2026_12/task_m100_254.md), [구현계획 v1](../../plans/2026_12/task_m100_254_impl.md) 및 소스·테스트·문서 변경과 검사 실행
- **사전 일괄 승인**　1~4단계 자동 진행. 별도 단계별 직접 승인은 없었다. 최종 승인과 병합·이슈 종료는 대기 중이다.
- **예산**　기록 작성 시점까지 적극 실행 약 24분, 결과 기록 포함 21파일·5커밋이다. 상한은 120분·21파일·6커밋이다.
- 단계와 승인 확인에는 skill-router와 hyper-waterfall, 실패 재현과 Java 변경에는 tdd와 java-coding-standards, 최종 독립 검증에는 verify를 적용했다.

## 2. 동작

| 입력 | 변경 전 | 변경 후 |
| --- | --- | --- |
| A의 3번 B를 D로 이동, D의 3번 사용 중 | 유일 키에 따라 DB 오류 또는 중복 저장 가능 | 요청 순번 0도 무시하고 `sortOrder` 업무 오류로 거부 |
| D의 3번이 비어 있음 | 저장 순번으로 이동 | 같은 순번 유지, 하위 경로·깊이와 EDIT 확인 |
| 부모 생략 또는 동일 부모 | 기존 위치 유지 | 동일. 자기 순번을 충돌로 보지 않음 |
| 전용 명령으로 0·1번 앞에 삽입 | 한 문장으로 일괄 증가 | 1 → 2, 0 → 1 순으로 변경 후 맨 앞에 저장 |

```text
[일반 수정] ── 부모 유지 ──→ [기존 위치 보존]
          └─ 부모 변경 ──→ [목적지 잠금 및 검증] ── 순번 점유 ──→ [전체 거부]
                                              └─ 통과 ──→ [저장 및 하위 갱신 → EDIT]
```

[그룹 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L124)는 목적지 부모를 잠근 뒤 저장된 숫자 순번으로 검사한다. 비활성 형제도 포함한다.

```java
Long order = before.getSortOrder();
if (order != null && hrGroupRepository.isSortOrderOccupied(parentOid, order)) {
    throw new CmException("sortOrder", CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"sortOrder"});
}
```

[전용 정렬](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L223)은 [JPA 저장소](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupJPARepository.java)에서 범위별로 잠근 행의 OID를 사용한다. 같은 부모 안의 재정렬은 하위 갱신과 PATH_CHANGE가 없고, 부모가 달라지면 각각 한 번이다. 공통 트리·소속 정책·공개 GraphQL·엔티티와 운영 DDL은 변경하지 않았다.

## 3. 검증

| 단계 | 커밋 | 선별 검사 | 전체 HR |
| --- | --- | --- | --- |
| 변경 전 | 6c62b28ed | 기준 XML 36개 | 344 |
| [1단계](../../working/2026_12/task_m100_254_stage1.md) | 976bf0567 | R1 예외 미발생 → 1건 통과, A 52건 | 345 |
| [2단계](../../working/2026_12/task_m100_254_stage2.md) | c70e34f8f | R2 전후 각 8건, A 52건, I 24건 | 353 |
| [3단계](../../working/2026_12/task_m100_254_stage3.md) | 6699499c4 | R3 3건씩 3회, A 52건, I 27건 | 356 |
| [4단계](../../working/2026_12/task_m100_254_stage4.md) | 756d86698 | A 52건, I 30건 | 359 |

B 실행 명령은 아래와 같다. 나머지는 [수행계획 §5](../../plans/2026_12/task_m100_254.md#5-검사와-중단-기준)와 [구현계획 §4](../../plans/2026_12/task_m100_254_impl.md#4-명령과-판정)에 기록했다.

```sh
./gradlew --offline --console=plain --continue :now-hr:now-hr-service:spotlessCheck :now-hr:now-hr-persistence:spotlessCheck :now-hr:now-hr-persistence-jpa:compileJava :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-service-default:test --rerun :now-hr:now-hr-persistence-jpa:test --rerun :now-hr:now-hr-inter-default:test --rerun :now-hr:now-hr-graphql-service-default:test --rerun :now-hr:now-hr-graphql-service-default-controller:test --rerun :now-hr:now-hr-cmm:test --rerun
```

- 서비스 302 → 317건, 연동 14건, GraphQL 서비스 12건, 컨트롤러 15건, 공통 1건이다. 단계마다 XML 이름과 횟수를 대조했다. 실패·오류·건너뜀·누락은 없다. JPA 자체 테스트는 NO-SOURCE이며 실제 JPA 검사는 서비스 모듈의 격리 H2에서 실행했다.
- 두 독립 트랜잭션의 같은 목적지·순번 경합은 성공 1건, 업무 오류 1건이고 패자의 원위치가 유지됐다. 일반 이동과 전용 이동의 강제 롤백 모두 형제·자손을 복원하고 커밋 후 처리가 없었다.
- JPA 비교 검사 J는 기존 HrUserMetaJPAdapterRepository.java 175행 공백 8자 한 곳으로 계속 종료 1이다. 변경 파일에 새 위반은 없다.
- Graphify는 운영 코드가 바뀐 1·2단계에 갱신했다. SQL 파서 누락과 일부 추출 경고가 있어 SQL은 파일과 H2 실행으로 확인했다.
- FINAL 1회차의 검증 범위는 `6c62b28eddfd9b247e44dfc8d73ae2f961535fd7`부터 `756d866980dd20a53ccfa8556949f37bb46ef911`까지다. 구현에 참여하지 않은 `/root/verify254`가 A 52건, I 30건과 B 359건을 독립 실행하고 **PASS**로 판정했다.

## 4. 적용 한계와 복원

저장소의 [기존 H2 초기화 DDL](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/sql/h2/db-schema.sql#L22)은 현재 엔티티와 다르다. `now_hr_user.user_id`는 NOT NULL이지만 UNIQUE 선언이 없고, `user_email_hash` 열과 `now_hr_group` 테이블 정의도 없다. [관리자 서버 설정](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/application.yml#L112)에서 이 파일의 schema-locations 지정은 주석 처리돼 있다. 이 파일을 실제 배포 제약의 근거로 삼지 않았다.

- [유일 키 실측 및 이행 절차](../../../docs/reference/now-hr/membership-migration.md#5-그룹과-사용자의-유일-키)에 따라 대상 DB마다 먼저 중복과 실제 DDL을 확인한다. H2에서 네 업무 키의 중복을 거부했지만 같은 루트 순번, NULL 순번과 NULL 이메일 해시가 허용됐다. 운영 제약과 중복 건수, 다른 DB의 잠금과 NULL 동작은 미확인이다.
- 형제 N건을 조정하면 한 번의 잠금 조회와 N번의 갱신이 필요하다. 형제가 많은 부서에서 실제 잠금 시간을 확인해야 한다.
- 이번 작업에 데이터 이행은 없다. 복구가 필요하면 적용한 단계 커밋을 역순으로 되돌리고 같은 회귀 검사를 반복한다.
