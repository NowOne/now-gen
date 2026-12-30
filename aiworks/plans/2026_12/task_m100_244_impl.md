---
provider: github
project: NowOne/now-msa
issue: 244
milestone: m100
release_milestone: V1.0.0
branch: local/task244
base_commit: 5dc52cfa154d634f97ad8b232b28139c43231d0c
version: 1
mode: BATCH
risk: HIGH
status: IMPL_PLAN_APPROVED
approval_status: APPROVED
approved_on: 2026-12-14
---

# [#244](https://github.com/NowOne/now-msa/issues/244) HR-05 소속 변경 이력과 장애 복구 · 구현계획 v1

대표 부서가 바뀌거나 퇴사로 미래 소속 예약이 무효화되면 HR이 업무 커밋 후 Share에 이력을 남긴다. 저장 실패 시 처음 발급한 키로 최대 두 번 더 시도한다. **승인 대상은 아래 1~4단계의 소스·테스트·문서 수정과 검증·커밋이다.** [수행계획 v1](task_m100_244.md) §5의 허용 파일, §6의 검증 명령과 120분·35파일·6커밋 상한을 그대로 적용한다.

## 1. 기록 경로와 책임

1. [소속 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)의 두 발행 메서드에서 기존 이벤트 발행을 유지한다. 여기서 이력에 필요한 값만 복사하고 현재 업무 트랜잭션에 커밋 후 실행할 작업을 등록한다. 기존 [HR 설정](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/HrBeanConfig.java)과 리스너 목록은 유지한다. [#182 결정](https://github.com/NowOne/now-msa/issues/182#issuecomment-7425852368)에 따라 다른 이름의 리스너도 추가하지 않는다.
2. HR 내부의 `HrGroupUserHistory`가 사건별 값 구성과 커밋 후 호출을 담당한다. 발행 당시의 처리자, 사용자, 변경 전후 키, 시각, 요청 문맥을 고정한다. 변경 가능한 원본 DTO나 요청 객체를 콜백에서 다시 읽지 않는다. 미등록 [소속 리스너](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupUserEventListener.java)의 직접 호출 검사에서도 같은 변환 규칙을 사용한다.
3. `TransactionSynchronization.afterCommit`에서 같은 스레드의 기존 문맥으로 실행한다. 롤백 시 호출하지 않는다. 트랜잭션이 없는 호출에 즉시 저장하는 우회 경로를 만들지 않는다. 콜백 처리 시간이 요청 응답에 더해지므로 대기 반복이나 무제한 재시도는 두지 않는다.
4. `HrGroupUserHistoryRecorder`는 저장 한 번과 실패 후 확인 조회를 각각 별도 공개 메서드로 제공하는 HR 내부 빈이다. 외부에서 Spring 프록시를 통해 `@Transactional(propagation = REQUIRES_NEW)`로 호출한다. 조회는 읽기 전용이다. 커밋 중 발생한 예외까지 호출자가 관찰한다. [서비스 트랜잭션 기준](../../../docs/manual/persistence-jpa-guide.md)에 따라 서비스에서 직접 트랜잭션을 열거나 같은 객체의 내부 호출로 경계를 우회하지 않는다.
5. [기존 Share 인터페이스](../../../now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareEventHistoryInterService.java)의 `addEvent`와 `listEvent`를 사용한다. 체크섬은 Share가 계산하고 [저장소](../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareHistoryJPAdapterRepository.java)가 잠금 안에서 대상 버전을 정한다. 새 쿼리·DDL·스케줄러·공개 API는 추가하지 않는다.

### 사건별 저장값

| 조건 | 대상과 보조 키 | 검증할 값 |
|---|---|---|
| 다른 부서로 대표 교체 | HrGroupUser, 사용자 OID, 이전 부서, 새 부서 | SERVICE, 변경 시각, 처리자, 선택 사유. 등록 시 수정자가 없으면 기존 발행 규칙대로 등록자 |
| 삭제 또는 OUT으로 대표 해제 | 동일 유형과 사용자, 이전 부서, 새 부서 없음 | REMOVE 또는 OUT. 비활성 행에 남아 있는 부서 OID를 새 부서로 기록하지 않는다. |
| 퇴사 시각 이후 시작할 예약 무효화 | 동일 유형과 사용자, 관계 OID, 그룹 OID | 실제 발행값 ENABLED → DISABLED, 퇴사 기준 시각, 처리자. 예약마다 한 건 |
| 최초 대표 지정·동일 부서 교체·비대상 관계 | 두 이력 모두 생성하지 않음 | 진행 중·종료·시작 시각과 퇴사 시각이 같은 관계는 미래 예약에서 제외 |

### 재시도 판정

- 사건당 이력 OID를 한 번 발급한다. 세션·요청 ID와 `nextRequestSeq()` 결과를 한 번만 얻는다. 문맥이 없거나 요청 ID가 합성 기본값이면 Share의 기존 방식처럼 사건 OID를 붙여 요청 키 충돌을 방지한다. 하나의 요청에서 서로 다른 예약 두 건을 재처리해도 각각 처음 키를 유지한다.
- 정상 저장은 추가 조회 없이 끝낸다. 예외가 나면 실패한 트랜잭션 밖에서 유형·사용자·이벤트 종류로 조회한다. 이력 OID, 요청 ID·순번, 처리자, 시각, 보조 키와 사건 내용을 대조해 동일한 행 하나가 확인되면 종료한다. 같은 사용자와 같은 부서로 다시 바뀐 별도 사건을 합치지 않는다.
- 저장 확인이 안 되면 같은 키로 다시 시도한다. 다른 사건과의 충돌은 성공으로 처리하지 않는다. 조회 자체가 실패해도 저장 횟수는 **최대 3회**다. 마지막 예외 뒤에도 저장 여부를 확인한다. 조회 실패와 저장 실패를 구분해 최종 확인 불가를 기록한다.
- 마지막까지 확인하지 못하면 사건 OID, 종류, 시도 횟수, 예외 유형을 오류 로그에 남긴다. 원문 예외 메시지에 포함될 수 있는 SQL·요청값, 전체 DTO, 세션, 변경 사유는 출력하지 않는다. 한 건의 장애가 다른 예약의 콜백 실행이나 이미 커밋된 업무 결과에 영향을 주지 않게 한다.

## 2. 단계별 변경과 검사

### 1단계 · 이력 값과 키

- `HrGroupUserEventListenerTest`에서 미래 예약의 변경 후 표본을 DISABLED로 바로잡고 이력의 변경 결과, 필수 요청값과 해제 시 새 부서가 비어 있는지 검증한다. 기존 변환이 해당 값을 누락하거나 기존 부서를 새 부서로 쓰는 실패를 먼저 확인한다.
- `HrGroupUserEventListener`의 변환을 `HrGroupUserHistory`와 공유한다. 이력에 필요한 항목만 JSON으로 직렬화한다. `HrGroupUserHistoryTest`에서 요청 문맥 유무, 복수 사건 키, 처리자, 출처, 선택 사유와 발행 뒤 입력값 변경을 검사한다.
- 직접 호출 결과는 필드 매핑의 근거로만 사용한다. 서버 등록·커밋 여부는 2·4단계에서 따로 확인한다.

### 2단계 · 커밋 후 실제 경로

- `HrGroupUserIntegrationSupport`에서 직접 생성한 소속 리스너의 호출만 제거한다. 발행·커밋 관찰과 기존 단언은 유지한다. `HrGroupUserConcurrencyIntegrationTest.changeDepartmentOnExistingRow`에서 발행은 됐지만 Share 호출이 없는 실패를 확인한다.
- `DefaultHrGroupUserService`에서 이력 처리를 연결한다. `HrGroupUserHistory`가 커밋 후 `HrGroupUserHistoryRecorder`를 호출한다. 생성자 변경을 `DefaultHrGroupUserServiceTest`, `HrGroupUserPeriodOverlapTest`, 격리 테스트 준비 코드에 반영한다.
- `HrGroupUserHistoryIntegrationTest`와 기존 동시성 검사에서 커밋 전 0건, 커밋 후 사건별 1건, 업무 롤백과 커밋 실패 시 0건을 확인한다. 대표 해제와 복수 미래 예약이 한 번에 발생하는 OUT, 최초 지정·동일 부서 교체·퇴사 경계 시각을 포함한다. HR의 상태도 새 트랜잭션에서 확인한다.

### 3단계 · 장애 복구와 중복 방지

- `HrGroupUserHistoryRecorderTest`에서 첫 저장이 실패하고 다음 호출이 성공하는 상황을 만든다. 단일 시도로 복구되지 않는 실패를 확인한 후 콜백 호출부에 재시도·확인 조회·추적 로그를 적용한다.
- 최초 성공, 두 번째·세 번째 성공, 저장 직후 응답 유실, 다른 사건과의 충돌, 확인 조회 장애와 지속 장애를 구분한다. 횟수·동일 키·최종 로그 내용과 민감한 값의 부재를 검증한다.
- `HrGroupUserHistoryIntegrationTest`에서 첫 예약의 실패 후 두 번째 예약이 기록되고 OUT과 관계 무효화가 유지되는지 확인한다. 4단계에서 실제 Share 트랜잭션까지 검증한다.

### 4단계 · 관리자 조립, Share 저장·조회와 회귀

- [기존 관리자 격리 구성](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/event/RegisteredEventListenerTestConfig.java)과 [Share JPA 구성](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/event/RegisteredEventListenerHistoryTest.java)을 재사용한다. 필요한 테스트 설정만 분리해 기존 검사와 등록 목록을 유지한다.
- `RegisteredEventListenerHrMembershipTest`에서 Spring 프록시를 거친 HR 서비스와 실제 Share 연동·서비스·JPA를 연결한다. 격리 DB의 독립 조회와 `listEvent` 결과를 함께 확인한다. 저장 전 실패와 저장 커밋 직후 응답 유실을 주입해 행 수·처리자·대상·버전·체크섬과 업무 커밋 여부를 대조한다. 중복 방지는 실제 기본 키로도 점검한다.
- `RegisteredEventListenerHrFailureTest`에서 기존 사용자·그룹·사용자 메타·그룹 메타 리스너의 비동기 작업 완료와 예외를 관찰한다. 실패 전후의 해당 캐시 키, 업무 커밋, 이력 건수와 격리 재전달 결과를 기록한다. 회사가 다른 캐시 키와 롤백 시 캐시는 유지해야 한다. 기존 리스너의 자동 복구 여부와 테스트에서 수행한 재전달을 구분한다. #39·#40의 다른 동작은 수정하지 않는다.
- [소속 문서](../../../docs/reference/now-hr/membership.md)와 [이벤트 이력 문서](../../../docs/reference/event-history.md)에 발행·기록·조회 경로, 예외, 장애 확인법, 자동 복구 한계를 적는다. 변경한 코드와 테스트에는 정책 또는 검증 이유를 주석으로 남긴다.

## 3. 검증 순서와 예산

각 단계에서 생성 작업이 없는지 같은 명령에 `--dry-run`을 붙여 확인한다. 기능 변경은 아래 지정 검사에서 예상한 이유의 실패를 확인한 뒤 같은 명령을 다시 실행한다. 컴파일 오류나 테스트 누락은 실패 재현으로 인정하지 않는다. 4단계는 조립·장애 검증과 문서 작업이다.

```sh
# 1단계
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupUserEventListenerTest'
# 2단계
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupUserConcurrencyIntegrationTest.changeDepartmentOnExistingRow'
# 3단계
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupUserHistoryRecorderTest'
# 4단계
./gradlew --offline --console=plain :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*RegisteredEventListener*Test' -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources
```

1. 단계별 대상 검사 후 [수행계획 §6](task_m100_244.md)의 A를 실행한다. 기존 176건과 새 검사 전부 통과해야 한다. B는 기존 188건과 추가 검사를 비교한다. `HrGroupEventListenerTest`의 기존 실패 4건은 이름과 원인까지 대조한다. 누락·새 실패·검증 약화 시 중단한다.
2. 구현 변경 후 [Graphify 절차](../../../docs/manual/graphify.md)를 적용한다. 변경 파일을 수행계획 §5에 대조하고 `git diff --check`와 스테이징한 변경의 공백 검사, 코드 리뷰를 마친다. 실패한 단계는 커밋하지 않는다.
3. 단계별 보고서와 변경을 한 커밋으로 묶고 1단계에 계획서와 할 일 기록을 포함한다. 최종 검증·보고 커밋까지 기본 5개로 계획한다. 모든 실행과 독립 검증은 승인된 예산을 공유한다.
4. 4단계 자동 승인 후 별도 검증자가 공식 이슈 원문과 기준 커밋 `5dc52cfa1` 이후 전체 변경에 대해 A·B와 차이 검사를 수행한다. `aiworks/working/2026_12/task_m100_244_verify.md`에서 FINAL PASS와 검증 대상을 확인한 뒤 최종 보고서를 작성하고 사용자 승인을 받는다.

## 4. 복구와 한계

재시도 소진 또는 커밋 후 기록 전 프로세스 종료 시 이력이 빠질 수 있다. 영속 대기열과 재시작 복구는 이번 범위에 없다. 같은 OUT 처리를 다시 실행해 누락 이력을 만들지 않는다. 복구가 필요하면 영향받은 단계 커밋을 역순으로 되돌리는 방안을 검토하고 이미 저장된 이력은 보존한다. 통합·푸시·이슈 종료는 별도 지시가 필요하다.
