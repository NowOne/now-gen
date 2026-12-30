# [#245](https://github.com/NowOne/now-msa/issues/245) HR-06 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- GitHub NowOne/now-msa #245 원문은 Batch 시작 전 09:53 KST에 보관한 작업 상태 파일 §1에서 확인했다. [통합계획 v1](../../plans/2026_12/task_m100_245.md) §5·6, Standard MEDIUM, Batch 1~4단계 및 수동 줄바꿈 수정 후 재개 승인을 대조했다.
- 브랜치 `local/task245` · `/Users/nowone/.codex/worktrees/task245/now-msa`
- 최초 기준 커밋과 규칙 버전 `b20545eef6b68c4e8657886c39804f338d38d8bd`
- 검증 당시 HEAD `82ea6159780e67d022e00fd35c2fa3b46f93d1f9`
- 후보 트리 `a156d45cc4a989c9802f1540480ce0610e7754af`
- 검증자 `/root/verify245`는 구현에 참여하지 않았다. 최초 검증 시각은 2026-12-15 10:19:19~10:22:28 KST다. macOS, OpenJDK 25.0.2, Gradle 9.1.0 오프라인, 격리 H2를 사용했다.
- 시작·종료 시 `git rev-parse HEAD 'HEAD^{tree}'` 값이 같았다. `git status --short --untracked-files=all`은 빈 출력, `git diff --cached --quiet <후보 트리>`와 `git diff --quiet`는 종료 0이었다. `git diff <기준 커밋> <후보 트리> | shasum -a 256`은 전후 모두 `8d450ee42c462358bc1e0f690490220a1b61440c03f5b877f2b5c009c63236a2`였다. 4커밋의 29개 파일이 모두 승인 경로 안에 있다.

### 2. 수락 조건과 설계 검토

| ID | 원본 요구사항·설계 | 코드·테스트 위치 | 확인 방법과 실제 결과 | 판정 |
|---|---|---|---|---|
| 1 | 대표 자격·기간·종료 | HrGroupUserValidator, HrGroupUserPeriodPolicy, HrGroupUserEndPolicy, DefaultHrGroupUserService | 사용자·부서 오류, 무기한·인접·중복·부분 수정, 퇴사 전·동일·후 및 시작 누락을 대조했다. DefaultHrGroupUserServiceTest 41건, HrGroupUserPeriodOverlapTest 6건, 동시성 24건 통과 | PASS |
| 2 | 프로필과 상태 전환 | DefaultHrUserService.edit, HrUserProfilePatch, prepareTransition | 잠금, ID 보호, 반복 연락처 제외, 복직 검사, OUT 정리 후 저장과 발행 순서가 같다. 사용자 서비스 27건, 생명주기 통합 36건, 상태 서비스 9건 통과 | PASS |
| 3 | 그룹 계층·생명주기·캐시 | DefaultHrGroupService.placeUnderParent, publish, HrGroupValidator | 유형 불일치 시 발행 없이 거부한다. 경로·깊이, 대표 부서와 가상그룹 제약, 이벤트 전후 값과 캐시 인자를 보존했다. 그룹 서비스 14건, 생명주기 8건, 캐시 4건 통과 | PASS |
| 4 | 트랜잭션·롤백·순서 | HrGroupUserConcurrencyIntegrationTest, HrGroupUserHistoryIntegrationTest, HrUserLifecycleIntegrationTest, cleanupPreservesEventOrderAcrossBoundary | 대표 해제 후 및 커밋 시 실패, OUT flush 후 롤백을 확인했다. 대표 해제와 미래 예약을 차례로 한 번씩 발행하고 경계 행은 추가 발행하지 않았다. 기존 @Transactional 25개 유지 | PASS |
| 5 | DTO·조회 보존 | HrDtoMapper, JPA 어댑터 3개, HrGroupUserQueryIntegrationTest | 기존 빌더와 공통·개별 변환을 합친 필드 및 값 식은 사용자 직접 39개·중첩 35개, 그룹 직접 20개·중첩 17개 모두 같았다. 원문·표시·암호문, 연관 누락, 페이지 순서·번호·크기·총수와 빈 페이지 등 전후 9건 통과 | PASS |
| 6 | 공개 계약·주입·테스트 | 서비스·저장소 계약 6개, 구현·검증기·어댑터 8개 | 인터페이스 선언과 기존 public/protected 생성자·메서드 100개의 타입 및 순서, 빈·한정자를 보존했다. 추가 테스트 6개의 Javadoc을 확인했다. 단언 삭제·완화, 템플릿·스키마·의존성·쿼리 변경 없음 | PASS |

### 3. 검사와 회귀 비교

[계획 §6](../../plans/2026_12/task_m100_245.md)의 명령 원문을 A, C, B 순으로 각각 `--dry-run` 후 실행했다. 세 사전 검사는 모두 종료 0이었고 생성·자동 포맷 적용·번들 태스크가 없었다.

| 구분 | 실제 명령·방법 | 종료 코드 | 통과 | 실패 | 건너뜀·누락 | 근거·판정 |
|---|---|---:|---:|---:|---:|---|
| 필수 | `git diff --check <기준 커밋> <후보 트리>` | 0 | — | — | — | PASS |
| 필수 | §6 A, 12초 | 0 | 270 | 0 | 0 | 서비스 229, 연동 14, GraphQL 12·15. 4개 모듈 compileJava·spotlessCheck UP-TO-DATE, JPA 단독 NO-SOURCE |
| 필수 | §6 C, 17초 | 0 | 53 | 0 | 0 | 등록 리스너 48, SNS 가입 5 |
| 비교 회귀 | §6 B, 12초 | 1 | 281 | 14 | 0 | 서비스 240/254, 연동 14, GraphQL 12·15. 기준과 같은 실패만 남았다. |

`/private/tmp/now245.042uyDDc/xml/`의 기준 289건과 B XML을 클래스·메서드별로 대조했다. 기존 275건은 통과했고 실패 14건은 예외 타입·메시지·스택까지 동일했다. 신규 6건은 모두 통과했다. B는 승인 시 필수 검사와 구분한 비교용 회귀이며 A와 합산하지 않았다.

[계획 §6](../../plans/2026_12/task_m100_245.md)에 각 실패의 테스트명과 예외가 있다. HrGroupEventListenerTest의 캐시 호출 3건·부모 경로 1건, DefaultHrGroupMetaServiceTest의 제거 전 값 1건, DefaultHrUserMetaServiceTest의 제거 전 값 1건·부서 오류 미발생 6건·미사용 설정 2건이다.

`/private/tmp/now245.042uyDDc/mapping-before.xml`과 A·B의 Hibernate 통계를 대조했다. SQL/연관 추가 조회는 목록 1행 1/0, 목록 2행 1/0, 페이지 1행 3/1, 페이지 2행 4/2로 전후 동일했다. 페이지에서는 서로 다른 사용자별로 추가 조회하는 기존 동작이 남아 있다.

### 4. 결함과 재검증

신규 차단 결함은 없다. DefaultHrGroupUserService의 보호 메서드 `isStartedAt`과 `isFutureReservedAt`은 선언을 유지하지만 퇴사 분기는 HrGroupUserEndPolicy가 직접 판단한다. 저장소에서 이를 재정의하는 소비자는 발견되지 않았다. 외부 하위 클래스가 이 분기나 변경된 보호 필드명에 의존한다면 호환성을 보장할 수 없다.

### 5. 추가 테스트와 미검증 항목

독립 테스트 파일을 추가하지 않고 기존·신규 테스트를 재실행하고 코드와 대조했다. 합성 암호문에 시험용 복호화를 적용했다. 운영 키, 실제 운영 DB, 관리자 전체 기동과 소스 생성은 승인 범위 밖이다.

### 6. 회차 판정

**PASS**. 필수 검사 종료 0, 비교 회귀의 신규 실패·누락·건너뜀 0건, 검증 전후 대상 일치를 확인했다. 주관자는 승인 요청 전에 검증 커밋 이후의 차이를 대조한다. 허용한 결과 기록 외에 변경이 있으면 재검증한다.

## 검증 2회차 · FINAL

### 1. 대상과 독립성

[NowOne/now-msa #245](https://github.com/NowOne/now-msa/issues/245)의 Batch 진입 전 확보 원문과 [v2](../../plans/2026_12/task_m100_245_v2.md), [v1](../../plans/2026_12/task_m100_245.md) §5·6 및 직접 복원 지시와 기록 예산 승인을 확인했다. 1회차 PASS 뒤 어댑터 변환을 복원했으므로 Standard MEDIUM Batch 1~4단계 전체를 재검증했다.

- 구현 미참여 검증자 `/root/verify245b` · 2026-12-15 10:39:22~10:42:18 KST · macOS arm64, OpenJDK 25.0.2, Gradle 9.1.0 오프라인, 격리 H2
- `local/task245` · `/Users/nowone/.codex/worktrees/task245/now-msa`
- 최초 기준과 규칙 `b20545eef6b68c4e8657886c39804f338d38d8bd`
- HEAD `a84232824e9ad0875abb1618841e8af775166fa3` · 후보 트리 `6d3ec4d00316c0fd4656a2e6c57b72d17772f2f3`

전후 HEAD와 트리가 일치했다. `git status --short --untracked-files=all`은 빈 출력, `git diff --cached --quiet <후보 트리>`와 `git diff --quiet`는 종료 0이었다. `git diff <기준 커밋> <후보 트리> | shasum -a 256`은 전후 모두 `f8911fbb4cd4d8ff9edff2cd4c8951d2cc0b3f0c60be9a1816b0b875cac96729`였다. 6커밋 누적 32파일, 최종 차이 31파일 모두 승인 범위이며 유일한 삭제는 최초 구현에서 추가한 HrDtoMapper.java다.

### 2. 수락 조건과 설계 검토

| ID | 요구사항 | 코드·테스트 위치 | 확인 결과 | 판정 |
|---|---|---|---|---|
| 1 | 소속 | HrGroupUserValidator, HrGroupUserPeriodPolicy, HrGroupUserEndPolicy | 대표 자격·잠금·기간·퇴사 경계·시작 누락 대조. 소속 41건, 기간 6건, 동시성 24건 통과 | PASS |
| 2 | 사용자 | HrUserProfilePatch, DefaultHrUserService.edit, prepareTransition | ID 보호, 연락처 재전송, 동시 변경, 복직 및 OUT 순서 보존. 서비스 27건, 상태 9건, 생명주기 36건 통과 | PASS |
| 3 | 그룹 | DefaultHrGroupService.placeUnderParent, publish, HrGroupValidator | 부모 유형, 깊이·경로, 비활성화·삭제, 이벤트·캐시 인자 유지. 그룹 14건, 생명주기 8건, 캐시 4건 통과 | PASS |
| 4 | 롤백·발행 | rollbackAfterRelease, rollbackAtCommit, rollsBackOutAfterFlush, rollsBackAllMembershipHistory, cleanupPreservesEventOrderAcrossBoundary | 실패 시 대표·소속 복원, 대표 해제 후 예약별 발행, 동시 시작 행 추가 발행 없음 | PASS |
| 5 | DTO 복원 | HrGroupJPAdapterRepository 97행, HrGroupUserJPAdapterRepository 120·125행, HrUserJPAdapterRepository 162행 | convertToDTO 4개 원문이 바이트 단위로 일치한다. 추적 파일명·Java 참조·배포 JAR에 공통 변환기가 없다. HrGroupUserQueryIntegrationTest 9건에서 연락처·그룹 상세·빈 연관·페이지 결과를 대조했다. | PASS |
| 6 | 계약과 회귀 | 서비스·저장소 인터페이스 6개 및 변경 구현·테스트 | 기존 public/protected 생성자·메서드 100개 타입·순서, 트랜잭션 25개와 빈·한정자 유지. 기존 단언 완화 없음. 신규 6건 Javadoc 확인. 스키마·쿼리·의존성·템플릿 변경 없음 | PASS |

### 3. 검사와 회귀 비교

v1 §6 A·C·B 원문 각각에 대해 `--dry-run` 종료 0을 확인한 뒤 실행했다. 생성·번들·자동 포맷 적용 태스크는 없었다.

| 구분 | 명령·방법 | 종료 | 통과 | 실패 | 건너뜀·누락 | 확인 결과 |
|---|---|---:|---:|---:|---:|---|
| 필수 | `git diff --check <기준 커밋> <후보 트리>` 전후 | 0 | — | — | — | 공백 오류 없음 |
| 필수 | §6 A · 12초 | 0 | 270 | 0 | 0 | 서비스 229, 연동 14, GraphQL 12·15. 4개 모듈 컴파일과 Spotless UP-TO-DATE, JPA 단독 NO-SOURCE |
| 필수 | §6 C · 16초 | 0 | 53 | 0 | 0 | 등록 리스너 48, SNS 가입 5 |
| 비교 회귀 | §6 B · 12초 | 1 | 281 | 14 | 0 | 서비스 240/254, 연동 14, GraphQL 12·15 |

1회차와 같은 기준 XML 289건을 클래스·메서드별로 비교했다. 기존 275건 통과와 14건 실패의 식별자·예외·메시지·스택이 모두 같았다. 전역 캐시 3건·부모 경로 1건·메타 삭제 2건·부서 오류 6건·미사용 설정 2건이다. 추가 6건이 통과했다. 승인된 비교 회귀 B는 A와 합산하지 않았다. mapping-before.xml과 A·B의 SQL/연관 조회는 목록 1·2행 모두 1/0, 페이지는 3/1과 4/2로 일치했다.

### 4. 결함과 재검증

신규 차단 결함이 없다. 1회차의 외부 하위 클래스 호환성 위험은 남는다. 등록 정규화와 퇴사 분기에서 effectiveEndTime도 내부 정책이 직접 계산한다. 저장소 내부의 재정의 소비자는 발견되지 않았다.

### 5. 추가 테스트와 미검증 항목

독립 테스트 파일 추가 없이 재실행했다. 복호화는 합성값을 사용했다. 운영 키·운영 DB·전체 서버 기동·소스 생성은 제외했다. Gradle의 build/tmp 내부 백업은 배포 대상에 포함되지 않는다. 1회차 최종보고서의 삭제된 변환기 링크는 결과 기록에서 교체한다.

### 6. 회차 판정

**PASS**. 필수 명령이 종료 0이고 신규 실패·누락·건너뜀이 없다. 복원 메서드 4개와 검증 전후 트리가 일치했다. 주관자가 7번째 커밋과 검증 대상의 차이를 확인한다. 결과 기록 외에 변경이 있으면 재검증한다.

## 검증 3회차 · FINAL

### 1. 대상과 독립성

[NowOne/now-msa #245](https://github.com/NowOne/now-msa/issues/245)의 Batch 진입 전 원문과 상태 기록의 승인, [v3](../../plans/2026_12/task_m100_245_v3.md) 및 [v1](../../plans/2026_12/task_m100_245.md) §5·6을 대조했다. 2회차 이후 퇴사 처리를 통합하고 후속 지시로 매퍼를 복원한 Standard MEDIUM Batch 1~4단계 전체를 재검증했다.

- 구현 미참여 검증자 `/root/verify245c` · 2026-12-15 11:02:07~11:04:51 KST · macOS arm64, OpenJDK 25.0.2, Gradle 9.1.0 오프라인, 격리 H2
- `local/task245` · `/Users/nowone/.codex/worktrees/task245/now-msa`
- 최초 기준 및 규칙 `b20545eef6b68c4e8657886c39804f338d38d8bd`
- HEAD `b94f2a088ad31596d3f795c193c249c574193056` · 트리 `0ba41b5467f54afe92590af1831892a01dd09bb0`

검증 전후 HEAD·트리가 일치했다. `git status --short --untracked-files=all`은 빈 출력, `git diff --cached --quiet <후보 트리>`와 `git diff --quiet`는 종료 0이었다. 최초 기준과 후보 트리 간 diff의 SHA-256은 전후 모두 `a271b835d7fbd76d6472d3ee91ad7805865fe054f2444d62b91bf11325978770`이었다. 8커밋 누적 33파일, 최종 차이 32파일 모두 승인 범위 안이다.

### 2. 수락 조건과 설계 검토

| ID | 요구사항 | 코드·테스트 위치 | 결과 | 판정 |
|---|---|---|---|---|
| 1 | 소속·퇴사 정책 | DefaultHrGroupUserService 368~395행, HrGroupUserPeriodPolicy, HrGroupUserValidator | 잠금과 대표 해제 후 종료·시작 누락 보존, 현재 소속 종료, 동시 시작 무효화, 미래 예약만 발행한다. 기존 보호 메서드 판단을 반영한다. 소속 42건, 중복 6건, 동시성 24건 통과 | PASS |
| 2 | 사용자 변경 | DefaultHrUserService.edit, prepareTransition, HrUserProfilePatch | ID 보호, 연락처 반복 제외, 복직 검사, 퇴사와 저장·발행 순서 유지. 사용자 27건, 상태 9건, 생명주기 36건 통과 | PASS |
| 3 | 그룹 이동·캐시 | DefaultHrGroupService.placeUnderParent, publish, HrGroupValidator | 유형 오류 시 저장·발행 없음. 경로·깊이·활성 소속 검사와 회사별 캐시 인자 유지. 그룹 14건, 생명주기 8건, 캐시 4건 통과 | PASS |
| 4 | 롤백·발행 순서 | rollbackAfterRelease, rollbackAtCommit, rollsBackOutAfterFlush, rollsBackAllMembershipHistory, cleanupPreservesEventOrderAcrossBoundary | 대표 해제·커밋·OUT flush 실패 시 복원, 대표 해제 후 예약 발행, 경계 행 추가 발행 없음 | PASS |
| 5 | 매퍼·페이지 | HrDtoMapper, JPA 어댑터 3개, HrGroupUserQueryIntegrationTest | 4파일이 `82ea6159780e67d022e00fd35c2fa3b46f93d1f9`와 동일하다. 사용자 직접 39개·중첩 35개, 그룹 직접 20개·중첩 17개 필드와 값 식이 최초 기준과 같다. 연락처, 연관 누락, 페이지 등 9건 통과 | PASS |
| 6 | 계약·개발 규칙 | 인터페이스 6개와 기존 구현·검증기·어댑터 8개 | 기존 public/protected 생성자·메서드 100개 타입과 순서, 트랜잭션 25개, 빈·한정자 보존. 신규 7건 Javadoc 확인. 기존 단언 완화나 삭제, 스키마·쿼리·의존성·템플릿 변경 없음 | PASS |

### 3. 검사와 회귀 비교

v1 §6 A·C·B 원문 각각의 `--dry-run`은 종료 0이었다. 생성·자동 포맷 적용·번들 태스크가 없음을 확인하고 같은 명령을 직접 실행했다.

| 구분 | 명령·방법 | 종료 | 통과 | 실패 | 건너뜀·누락 | 근거 |
|---|---|---:|---:|---:|---:|---|
| 필수 | `git diff --check <기준 커밋> <후보 트리>` 전후 | 0 | — | — | — | 공백 오류 없음 |
| 필수 | §6 A · 13초 | 0 | 271 | 0 | 0 | 서비스 230, 연동 14, GraphQL 12·15. 4개 모듈 컴파일·Spotless UP-TO-DATE, JPA 단독 NO-SOURCE |
| 필수 | §6 C · 18초 | 0 | 53 | 0 | 0 | 등록 리스너 48, SNS 가입 5 |
| 비교 회귀 | §6 B · 13초 | 1 | 282 | 14 | 0 | 서비스 241/255, 연동 14, GraphQL 12·15 |

`/private/tmp/now245.042uyDDc/xml/`의 기준 289건과 B를 클래스·메서드별로 비교했다. 기존 275건 통과와 실패 14건의 예외 타입·메시지·스택이 같았다. 캐시 호출 3건, 부모 경로 1건, 메타 삭제 2건, 부서 오류 미발생 6건, 미사용 설정 2건이다. 신규 7건 모두 통과했다. 승인된 비교 회귀 B는 A와 합산하지 않았다.

mapping-before.xml과 A·B의 SQL/연관 추가 조회 횟수는 목록 1·2행 모두 1/0, 페이지 1행 3/1, 2행 4/2로 같았다. 기존 페이지의 사용자별 추가 조회는 남아 있다.

### 4. 결함과 재검증

2회차의 퇴사 분기 재정의 우회를 해소했다. v3red.log에서 cleanupRespectsOverriddenPeriodChecks 단독 실패를 확인했고 이번 A·B에서는 저장과 발행 0회, 변경 목록이 비었음을 확인했다. 퇴사 분기의 effectiveEndTime 호출은 코드로 대조했다. JAR에는 HrDtoMapper.class가 있고 HrGroupUserEndPolicy.class는 없다.

신규 차단 결함은 없다. 등록 정규화에서 effectiveEndTime을 재정의하거나 이전 보호 필드명을 참조하는 외부 하위 클래스에는 호환성 위험이 남는다. 저장소 내 해당 소비자는 발견되지 않았다.

### 5. 추가 테스트와 미검증 항목

별도 테스트 파일 추가 없이 기존·신규 테스트를 재실행했다. 복호화는 합성값을 사용했다. 운영 키·운영 DB·전체 서버 기동·소스 생성은 승인 범위 밖이다.

### 6. 회차 판정

**PASS**. 필수 검사 종료 0, 신규 회귀·누락·건너뜀 0건, 복원 원본 및 검증 전후 대상 일치를 확인했다. 주관자가 9번째 결과 기록 커밋과 검증 커밋의 실제 차이를 확인한다. 결과 기록 외 변경 시 재검증한다.
