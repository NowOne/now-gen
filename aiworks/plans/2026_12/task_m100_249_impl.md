# [#249](https://github.com/NowOne/now-msa/issues/249) HR 회귀 14건 해소 · 구현계획 v1

[승인된 수행계획 v1](task_m100_249.md)의 §5 파일과 §6 검증 명령을 적용한다. 메타 행 보존과 상태 변경의 책임은 HR에 둔다. 승인 요청 대상은 아래 테스트 경계, 1~4단계의 소스·테스트·문서 수정과 실행이다. Full HIGH · V1.0.0 · local/task249 · 최초 기준 `371b1e682b3ab9975e864dffd3f02e7b23cc7644`. 이 작업은 Batch 모드로 진행됩니다 — Stage 1~4 자동 승인.

## 1. 검증할 경계와 한계

| 외부에서 관찰할 경계 | 검출할 문제 | 별도 검증할 사항 |
|---|---|---|
| 사용자 메타 서비스 add·edit | 부서 자격 오류, 잘못된 입력의 저장과 발행 | 단위 검사에서 JPA 반영은 확인하지 않는다. |
| 사용자·그룹 메타 서비스 remove와 HR 어댑터 remove(DTO)·remove(OID) | 행 보존, 결과와 이벤트 전후 값, 직접 삭제 거부 | 관리자 외부에서 직접 실행한 SQL과 Spring Data 자체 API는 범위 밖이다. |
| 입사 확정과 격리 H2 | 대표 지정·예정 부서 정리의 원자성과 실패 복구 | 운영 DB별 특성은 미검증이다. |
| 사용자 정보·그룹 목록 연동 조회 | 현재 정보 캐시에 비활성 메타가 섞이는 오류 | 기존 캐시 전체 일괄 폐기와 서버 사이 전파는 제외한다. |
| 그룹 등록·수정·이동과 이벤트 수신 | 경로·깊이와 갱신 요청의 대상, 횟수와 순서, 발행 회사별 캐시 삭제 | 서비스 호출만으로 DB별 SQL 결과까지 단정하지 않는다. |

## 2. 단계별 구현

### 1단계 · 사용자 메타 부서 검증 8건

[테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserMetaServiceTest.java)의 검증기를 Mockito 초기화 이후 BeforeEach에서 실제 HrGroupRepository 모의 객체로 구성한다. 테스트에 사용한 두 구형 키를 HrConst.UserMeta.PLANNED_DEPT와 MANAGEMENT_DEPT로 맞춘다. 검증기를 우회하는 모의 성공값은 만들지 않는다.

- 수행계획 A1에는 기준선에서 예외가 없어 실패한 6건과 미사용 설정 2건만 포함한다. 실패 이유를 대조하고 입력을 정정한 뒤 같은 8건을 통과시킨다.
- 두 키의 유효·누락·비활성·가상그룹 조건을 확인한다. 거절 시 올바른 업무 오류와 저장·발행 0건을, 허용 시 저장·발행 결과를 검증한다. 일반 메타는 기존 동작을 유지한다.
- 전체 B에서 이 단계와 관련 없는 삭제 2건, 그룹 4건만 기존 실패로 남을 수 있다. 키 인식과 모의 객체 초기화의 문제로 확인되면 운영 검증기를 바꾸지 않는다.

### 2단계 · 메타 삭제와 입사 확정

1. 기존 두 삭제 테스트에서 저장된 원본 조회를 설정한다. 삭제 요청과 저장 행에 다른 값을 넣어 요청값이 보존 대상에 덮어써지면 실패하게 한다. 먼저 한 서비스의 실패를 확인하고 수정한 뒤 다른 서비스에서 반복한다.
2. [사용자 메타](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserMetaService.java)와 [그룹 메타](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupMetaService.java) 서비스에서 조회한 원본이 없으면 null, 이미 DISABLED면 그 행을 반환한다. 두 경우 추가 저장·발행은 없다. 그 외에는 OID·DISABLED·처리자만 담은 부분 변경을 기존 저장소 edit로 전달한다. 메타 값 재검증에 의한 삭제 차단과 별도 EDIT 발행을 피한다. 반환값과 REMOVE의 dto에는 저장 결과, beforeDTO에는 기존 행을 사용한다. 그룹 이벤트의 발행 회사 정보를 보존한다.
3. [사용자 어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserMetaJPAdapterRepository.java)와 [그룹 어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupMetaJPAdapterRepository.java)의 DTO 및 식별자 삭제를 HrUserJPAdapterRepository의 거부 방식과 맞춘다. 실제 행이 남는지 격리 H2에서 검증한다. 필요하면 기존 테스트 지원 구성에 HrGroupMetaEntity를 추가한다. 서비스·저장소 계약에는 삭제 의미와 직접 삭제 제한을 주석으로 설명한다.
4. [입사 확정](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java)은 조회한 메타의 과거 수정자를 재사용하지 않고 확정 처리자를 전달한다. [수명주기 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java)의 기존 행 부재 단언은 동일 OID·소유자·유형·값 보존과 DISABLED 단언으로 대체한다. 강제 실패 전에는 비활성화를 관찰하고 롤백 뒤 ENABLED 복원, 사용자 및 대표 관계 복원, 기존 비활성 행 및 다른 메타 보존을 검증한다.
5. 연동 계층에서 사용자와 그룹의 현재 정보 캐시를 채울 때 DISABLED 메타를 제외한다. 이력 목록과 GraphQL의 상태 필터 의미는 유지한다. 혼합 입력과 캐시 저장값을 검사한다. 일반 삭제의 처리자 출처는 현행 관리자 컨트롤러의 로그인 OID를 따른다.
6. A2와 C·F를 통과시키고 B에서 그룹 4건만 남았는지 대조한다. 앞 단계 검사 중 이미 통과한 요구는 별도 결함으로 간주하지 않는다.

### 3단계 · 회사별 캐시와 등록·수정의 책임

[그룹 리스너 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupEventListenerTest.java)에서 ADD와 EDIT를 발행 회사 A로 구성한다. DEPT·VG별 실제 삭제 키를 확인하고 같은 유형의 중복 및 다른 키의 삭제를 금지한다. [커밋과 롤백 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupCacheInvalidationTest.java)의 회사 누락·발행 시점 보존을 유지한다.

| 과거 단언 | 담당 계층과 대체 증거 |
|---|---|
| ADD 후 부모 또는 루트 OID로 하위 경로 호출 | [그룹 서비스 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java)에서 루트와 자식의 실제 저장 경로·깊이, 하위 갱신 0회와 발행 회사 확인 |
| EDIT 후 새 부모로 하위 갱신 | 일반 수정에서 이동한 행의 OID와 새 깊이에서 이전 깊이를 뺀 값으로 저장 후 1회 갱신. 동일 부모는 0회 |
| ADD·EDIT의 전역 키 | 발행 회사의 영향받은 유형만 1회씩 삭제하고 리스너에서 경로 갱신을 중복 요청하지 않음을 확인 |

기존 테스트의 업무 사례를 모두 유지한다. 이름을 변경하면 A3의 onAdded·onEdited 접두사 필터에 포함되도록 하고 변경 전후 식별자를 보고한다. B에서 PATH_CHANGE의 1건만 남을 수 있다.

### 4단계 · 이동과 하위 경로

[그룹 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java)의 edit와 changeParentOrder를 구분한다. 전용 이동은 AbstractTreeService.processChangeParentOrder에서 갱신한다. 기존 리스너 테스트의 기록되지 않는 필드와 해당 단언을 실제 서비스 호출 검사로 옮기고, 리스너의 DEPT·VG 처리에서는 캐시와 추가 갱신 부재를 검증한다.

- 이동 전후 깊이가 다른 경우, 같은 깊이의 다른 부모, 루트 이동, 동일 부모 정렬을 구분한다. 이동할 노드의 저장 경로·깊이와 updateChildrenPath의 OID·깊이 차이·횟수를 검사하고 경로 갱신이 이벤트보다 앞서는지 확인한다. 부서 이동과 무관한 행을 대상으로 갱신하지 않는다.
- 기존 동작으로 충분하면 테스트와 [규칙](../../../docs/reference/now-hr/membership.md) 및 [ADR](../../../docs/adr/0005-now-hr-group-fullpath-eventual-consistency.md)의 현행 설명만 정리한다. 호출 근거가 부족하면 격리 H2에서 기존 쿼리로 저장 결과를 대조한다. 공통 트리·쿼리·설정 변경이 필요하면 보류한다.
- 최종 B·C·F와 별도 독립 검증으로 누락·실패·건너뜀 0건을 확인한다. 기존 통과 282건, 기존 실패 14건, 추가 HR 공통 1건과 신규 테스트를 구분한다. 관리자 검사는 별도 집계한다.

## 3. 검증과 변경 통제

모든 단계는 [수행계획 §6](task_m100_249.md#6-기준선과-검증-명령)의 실제 태스크로 검사한다. 기존 테스트의 실패를 먼저 확인한다. 새 동작은 공개 메서드에 대한 테스트 한 건을 먼저 실행해 의도한 실패를 확인하고 최소 수정 후 같은 명령으로 통과를 확인한다. 실패 재현은 대상 메서드로 한정하고 필요한 경우 비교 회귀의 XML에서 기존 실패를 대조한다. 원인 불명의 실행 실패를 의도한 실패로 분류하지 않는다.

- 승인된 실패 목록에 없는 신규 실패, 누락·단언 약화, 추가 경로 필요, 예산 초과와 검증 FAIL·BLOCKED는 중단한다. 커밋 전에 git diff --check, 승인 파일 목록 및 변경 전후 단언·테스트 결과를 대조한다.
- 새 Java 테스트에 Javadoc을 붙이고 변경한 코드에는 업무 제약과 분기 이유를 설명한다. 프로덕션 소스 변경 후 Graphify를 갱신한다. 기존 Java 파일만 직접 수정하며 생성기는 실행하지 않는다.
- 각 단계의 변경과 단계 보고서를 함께 커밋한다. 첫 커밋에 계획과 할 일을 포함한다. 수정 전후 실제 실행 명령과 결과, 기존 실패 목록을 단계별로 기록한다. 구현 미참여 검증자가 전체 변경을 독립 검증하고 결과 문서만 별도로 커밋한다.
- 최대 120분·35파일·6커밋이다. 승인된 복구는 단계 커밋 역순으로 수행하며 물리 삭제가 다시 허용되는지 별도 검토한다. 최종 승인 전에는 병합·이슈 종료를 하지 않는다.
