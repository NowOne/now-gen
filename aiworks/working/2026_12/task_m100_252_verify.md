# [#252](https://github.com/NowOne/now-msa/issues/252) 부모 검증과 경로 보존 독립 검증

## 검증 1회차 · FINAL

**PASS**. 세 단계 전체의 수락 조건과 회귀를 검증했다. 기존 자식의 정렬 순번과 충돌하는 경우는 검증 범위 밖으로 별도 기록했다.

### 1. 대상과 독립성

- github:NowOne/now-msa#252 원문과 [추가 의견](https://github.com/NowOne/now-msa/issues/252#issuecomment-7723973454), 작업지시자의 확정 기준 및 승인은 Batch 진입 전 확보한 작업 상태 §0~3과 이후 승인 기록으로 대조했다.
- [수행계획](../../plans/2026_12/task_m100_252.md)과 [구현계획](../../plans/2026_12/task_m100_252_impl.md) v1, 기준 커밋의 AGENTS.md·verify·verification.md를 적용했다. Full HIGH, Batch 1~3단계 전체다.
- 구현 미참여 검증자 `/root/verify252` · 2026-12-15 14:18:04~14:20:09 KST · Darwin arm64, Homebrew OpenJDK 25.0.2, Gradle Wrapper 9.1.0 오프라인
- local/task252 · `/Users/nowone/.codex/worktrees/task252/now-msa`
- 최초 기준 `fd44cd1188ff8802efca9d5ccb5fd4262fc80860` · 검증 HEAD `cc10afc53eefab168c44ef49321c3e3671d9c99f` · 후보 트리 `b415ddbd0a79ed6cb289202e285c83c47b32dec1`
- 검증 전후 브랜치·HEAD·후보 트리가 같고 git status --short --untracked-files=all 출력이 없었다. 인덱스·파일 일치와 기준 대비 git diff --check 종료 0을 확인했다. 3커밋, 11파일, 569줄 추가·8줄 삭제로 허용 범위 안이다.

### 2. 수락 조건과 설계 검토

| ID | 요구사항 | 코드·검사 근거 | 확인 결과 | 판정 |
|---|---|---|---|---|
| REQ-01 | 자기·자손·다른 유형·없는 부모 거부 | [서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L85), [단위](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L153), [H2](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L193) | 저장된 대상과 부모에 validateTreeMove와 유형 검사를 적용한다. B·C는 INVALID_STATUS, V는 TYPE_MISMATCH, 미존재는 DATA_NOT_FOUND다. 저장·하위 갱신·발행 없이 재조회 결과가 유지됐다. | PASS |
| REQ-02 | 유형·상태 변경 거부 | [서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L95), [유형 변경](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L176) | DEPT→VG와 동반 이름 변경 모두 거부했다. 미등록 유형과 #251 상태 보호를 유지했다. | PASS |
| REQ-03 | 기존 구조 보존 | [단위](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L179), [H2](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L213) | 부모 생략·동일 부모에 /D/B, 깊이 8, 순서 0을 보내도 B는 /A/B·1·7, C는 /A/B/C·2·3이다. 이름 변경, 하위 갱신 0회, EDIT 1회를 확인했다. | PASS |
| REQ-04 | 정상 이동과 롤백 | [호출 순서](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L211), [실제 이동과 롤백](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L236) | 저장 후 updateChildrenPath("B", 0) 1회와 EDIT 1회를 확인했다. 원래 관리자 H2 XML 쿼리로 새 경로와 롤백 후 두 경로 복원을 확인했다. | PASS |
| REQ-05 | 계약·소비자 회귀 | [서비스 설명](../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupService.java#L17), [소속 규칙](../../../docs/reference/now-hr/membership.md#L50) | 깊이 증가, 이름 수정, 루트 이동, 동일 부모 정렬, 이벤트와 캐시 회귀를 확인했다. DTO와 GraphQL 선언 및 화면 입력을 검토했다. 변경 문서의 로컬 링크 112개가 유효했다. | PASS |

기존 단언의 삭제·완화가 없고 신규 테스트에 한국어 Javadoc이 있다. 공통 검증과 HR 내부 유형 검사를 재사용했다. 쿼리·스키마·공통 구현·UI·설정 변경은 없다. 단계 역순 복구 시 1·2단계를 취소하면 기존 잘못된 입력이 다시 허용될 수 있다.

### 3. 검사와 회귀 비교

[수행계획 §5](../../plans/2026_12/task_m100_252.md#5-검증과-중단-기준) 각 명령을 --dry-run으로 확인하고 소스 생성 없이 --rerun을 포함한 원문 명령을 독립 실행했다.

| 구분 | 방법 | 종료 | 통과 | 실패·오류 | 건너뜀·누락 |
|---|---|---:|---:|---:|---:|
| R | 부모와 유형 거부 | 0 | 4 | 0 | 0 |
| S | 오래된 경로·깊이·순서 무시 | 0 | 4 | 0 | 0 |
| A | 그룹 서비스·이벤트·캐시 | 0 | 46 | 0 | 0 |
| I | 부분 수정 H2 통합 | 0 | 16 | 0 | 0 |
| B | HR 전체, 컴파일·Spotless | 0 | 339 | 0 | 0 |

- B는 서비스 297, 연동 14, GraphQL 서비스 12, 컨트롤러 15, 공통 1건이다. 선별 검사는 중복 합산하지 않았다. 4개 모듈의 컴파일·Spotless는 UP-TO-DATE, 5개 테스트 태스크는 재실행했다. JPA 단독은 기준선과 같은 NO-SOURCE였다.
- `/private/tmp/now252.Juu76Md7/xml/`과 재실행 XML 36개의 식별자별 횟수를 대조했다. 기존 324건 유지, 신규 15건, 비교 예외 없음. Rxml 4건의 CmException 미발생과 Sxml 4건의 경로 불일치가 수정 후 모두 통과했다.
- Graphify 로그의 48,970·48,976개 노드 및 prepareTreeEdit와 공통 검증 반영을 확인했다. 일부 파서 경고가 있어 Java와 H2 SQL을 직접 검토했다. 3단계는 인터페이스 주석·검사·문서만 변경했다.

### 4. 결함과 재검증

차단 결함과 새 회귀 0건이다. 첫 회차로 이전 결함은 없다.

### 5. 추가 검사와 미검증 항목

별도 테스트 파일은 만들지 않았다. 운영 DB별 방언, 동시 이동, 기존 손상 데이터, HTTP와 비동기 전달은 승인 범위 밖이다.

[HR DBML](../../../docs/db/dbml/hr.dbml#L69)은 (parent_oid, sort_order)에 유일 제약을 선언한다. [그룹 엔티티](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrGroupEntity.java#L31) 기반 H2에는 이 제약이 없고 이동 대상 D에는 기존 자식이 없었다. 유일 제약이 있는 DB에서 새 부모 아래에 동일 순번이 있으면 이동이 실패할 수 있다. 실제 제약 적용 여부와 충돌 시 처리는 검증하지 않았다.

### 6. 회차 판정

**PASS**. 모든 필수 검사 종료 0, 수락 조건 충족, 범위와 검증 전후 대상 일치. 주관자는 결과 기록을 추가한 뒤 코드·테스트·설계·검사 기준에 추가 변경이 없는지 대조한다. 검증 대상이 달라지면 전체 재검증이 필요하다.
