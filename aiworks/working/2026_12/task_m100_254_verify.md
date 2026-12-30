# 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- [GitHub NowOne/now-msa #254](https://github.com/NowOne/now-msa/issues/254) · V1.0.0 · F-04-013 그룹 이동 시 정렬 순번 충돌 방지 및 DB 유일 제약 정합성 확인
- `aiworks/.scratch/workflow/state/task_github_254.md` §1의 Batch 진입 전 공식 본문과 §3의 승인 기록, [수행계획 v1](../../plans/2026_12/task_m100_254.md), [구현계획 v1](../../plans/2026_12/task_m100_254_impl.md)을 대조했다. 1안과 1~4단계 소스·테스트·문서 변경 및 실행을 승인받은 Full HIGH Batch의 전체 검증이다.
- 작업 브랜치 `local/task254` · `/Users/nowone/.codex/worktrees/task254/now-msa`
- 최초 기준 및 규칙 `6c62b28eddfd9b247e44dfc8d73ae2f961535fd7`
- 검증 HEAD `756d866980dd20a53ccfa8556949f37bb46ef911`
- 검증 트리 `7a27b0ff3304949e106398f494d744e15795c862`
- 검증자 `/root/verify254` · 구현 미참여 별도 에이전트 · 2026-12-15 16:27:17~16:29:43 KST · Darwin 27.2.0 arm64, Gradle Wrapper 9.1.0 오프라인, 격리 H2 2.4.240 READ_COMMITTED
- 시작·종료 시 `git rev-parse HEAD HEAD^{tree}`가 지정값과 일치했다. `git diff <기준> <트리>`의 SHA-256은 두 시점 모두 `f294401639d32affbda5df8790e7280ea3da474dfd6db47e004d40f32c5b1753`이다. `git diff --cached --quiet <트리>`, `git diff --quiet`, `git diff --check <기준> <트리>`가 모두 종료 0이고 `git status --short --untracked-files=all`은 출력이 없었다.

### 2. 수락 조건과 설계 검토

| ID | 원본 요구사항·설계 | 코드·테스트 위치 | 확인 방법과 실제 결과 | 판정 |
| --- | --- | --- | --- | --- |
| REQ-01 | 일반 이동의 충돌 시 전체 거부 | DefaultHrGroupService.java 89~136행, HrGroupJPAdapterRepository.java 210~220행, HrGroupJPARepository.java 27~30행, rejectsOccupiedOrderOnMove, rejectsDisabledSibling | 목적지 부모의 쓰기 잠금 후 상태·유형 필터 없이 저장 순번을 잠금 조회한다. 요청 순번 0과 이름 변경을 함께 보낸 경우에도 기존 3번이 점유됐으면 sortOrder의 ALREADY_REGISTERED_VALUE로 거부했다. 저장·하위 경로 갱신·발행이 없고 이름과 트리가 유지됐다. | PASS |
| REQ-02 | 정상 이동, 부모 생략·동일 부모의 순번과 경로 보존 | DefaultHrGroupService.prepareTreeEdit, HrGroupOrderIntegrationTest.keepsFreeOrder, keepsOwnOrder, HrGroupPartialEditIntegrationTest | 목적지 0번이 사용 중이고 3번이 비었을 때 3번을 유지했다. 본인·자손 경로와 깊이가 갱신됐고 EDIT 한 건이 확정됐다. 위치 유지 시 하위 갱신이 없었다. HrDtoMapper와 어댑터에서 NULL 순번을 0으로 변환하지 않음을 확인했다. | PASS |
| REQ-03 | 전용 이동 및 같은 부모 정렬 | HrGroupJPARepository.java 32~54행, HrGroupJPAdapterRepository.java 224~235행, HrGroupOrderIntegrationTest 109~155행 | 기준 뒤의 형제를 잠그고 증가 시 큰 순번부터 OID별 갱신한다. 연속 순번 앞·사이 삽입, 같은 부모 재정렬, 루트 이동을 실제 키가 있는 H2에서 커밋 후 재조회했다. 부모 변경 때만 하위 갱신과 PATH_CHANGE가 각각 한 번 발생했다. | PASS |
| REQ-04 | 동시 이동과 실패 시 복구 | HrGroupOrderIntegrationTest 157~243행, HrGroupUserIntegrationSupport 143~155행 및 225~268행 | 독립 트랜잭션의 목적지 잠금 호출 진입을 동기화했다. B만 성공하고 X는 지정 업무 오류로 거부됐다. D의 3번은 한 건이며 X·Y의 원위치와 EDIT 한 건을 확인했다. 일반·전용 이동 모두 flush 및 재조회 후 강제 실패시켜 본인·자손·형제 복원과 커밋 후 처리 0건을 확인했다. | PASS |
| REQ-05 | 네 유일 키, 기존 중복, NULL과 DB별 차이 구분 | docs/db/dbml/hr.dbml 69~72행 및 208~209행, HrGroupEntity, HrUserEntity, unique-keys-h2.sql, HrGroupOrderIntegrationTest 59~65행 및 245~385행 | 엔티티 생성 H2에서는 OID만 유일하고 합성 중복이 각 키에서 한 조합씩 검출됐다. 네 키 설치 후 JDBC 열 조합이 일치하고 직접 중복 쓰기가 각각 SQLState 23505로 거부됐다. 같은 순번의 루트 두 개, 동일 부모의 NULL 순번 두 개, NULL 이메일 해시 두 개는 허용됐다. | PASS |
| REQ-06 | 이행·롤백 및 관련 HR 회귀 | docs/reference/now-hr/membership.md §2.2, membership-migration.md §5, HR 전체 검사 B | 상태와 무관한 중복 조사, NULL 분리, 쓰기 중단, 단계별 적용과 역순 해제, 원본·신규 데이터 보존 기준을 확인했다. 두 문서의 로컬 링크와 앵커도 대조했다. #241 소속 기간·대표 정책과 #251~253 관련 기존 검사에 누락이 없다. | PASS |

관리자 서버의 `src/main/resources/sql/h2/db-schema.sql` 22~62행도 대조했다. 이 구형 H2 스크립트는 now_hr_user.user_id를 필수로 선언하지만 유일 키가 없고 user_email_hash 열과 now_hr_group 정의가 없다. application.yml 112~113행에서 해당 스키마 파일 연결은 주석 처리돼 있다. 운영 적용 근거로 사용할 수 없다. MariaDB·MySQL·Oracle·SQL Server의 dbquery 파일과 배포 DDL의 증거 범위를 구분했다.

최초 기준 이후 4커밋·19파일이 모두 승인 경로에 포함된다. 남은 허용 경로는 독립 검증 및 최종 보고서 두 개다. 공통 트리·엔티티·소속 정책·공개 GraphQL·UI·빌드 설정·운영 DDL 변경이 없다. JPQL은 대상 JPA 저장소에 선언했고 변경 쿼리의 flush·clear, 서비스 트랜잭션 경계, Java 타입·주석과 모듈 의존성을 확인했다. 기존 테스트는 잠금 경로에 맞춘 대역 변경과 실제 H2 SQL 연결 도우미 공유가 주된 차이이며 기존 단언 삭제·완화는 없다.

### 3. 검사와 회귀 비교

[수행계획 §5](../../plans/2026_12/task_m100_254.md#5-검사와-중단-기준)의 A·I·B·J 명령을 그대로 사용했다. 각 명령에 먼저 `--dry-run`을 추가하여 생성·자동 포맷 태스크가 없음을 확인한 뒤 검증자가 직접 실행했다.

| 구분 | 실제 명령·방법 | 종료 코드 | 통과 | 실패 | 건너뜀·누락 | 근거·판정 |
| --- | --- | --- | --- | --- | --- | --- |
| 필수 | A·I·B·J 각각 --dry-run | 모두 0 | 4명령 | 0 | 0 | verify{A,I,B,J}.dry에서 선택된 태스크 확인 |
| 필수 | A · 서비스, 그룹 이벤트·캐시 테스트 --rerun | 0 | 52 | 0 | 0 | 서비스 36, 이벤트 12, 캐시 4 |
| 필수 | I · 부분 수정·순번 통합 테스트 --rerun | 0 | 30 | 0 | 0 | 기존 부분 수정 16, 새 순번 통합 14 |
| 필수 | B · HR 컴파일·Spotless·전체 테스트 --rerun | 0 | 359 | 0 | 0 | 서비스 317, 연동 14, GraphQL 서비스 12, 컨트롤러 15, 공통 1 |
| 필수 | 기준 XML과 B의 (classname, name)별 횟수 대조, A·I와 해당 B 집합 양방향 비교 | 0 | 기존 344, 추가 15 | 0 | 0 | 신규 서비스 단위 1건과 순번 통합 14건만 추가됐다. 오류·건너뜀도 없다. |
| 필수 | git diff --check 및 검증 전후 일치 검사 | 0 | 일치 | 0 | 0 | 범위 밖 파일·신규 미추적 파일 없음 |
| 비교용 회귀 | J · `:now-hr:now-hr-persistence-jpa:spotlessCheck` | 1 | 해당 없음 | 기존 1 | 신규 위반 0 | HrUserMetaJPAdapterRepository.java 175행 공백 8자만 동일하게 검출 |

기준선과 독립 검증 근거는 `/private/tmp/now254.flrZST6d/`에 있다. 변경 전 xml/ 36개와 verifyB/ 37개를 직접 비교했다. 선별 결과는 verifyA/, verifyI/에 분리했고 실행 로그는 verify{A,I,B,J}.log다. B의 JPA 자체 테스트는 기준선과 같은 NO-SOURCE이고 나머지 다섯 테스트 태스크는 재실행했다. JPA 컴파일과 세 모듈의 Spotless는 UP-TO-DATE다.

J는 승인된 수행계획 §5와 구현계획 §4에서 사전에 비교용으로 분리했다. jpabase254.log와 verifyJ.log의 실패 태스크·파일·위반 구간이 같고 해당 소스 175행의 실제 공백 8자도 확인했다. 다른 차이는 처리 시간과 태스크 재사용 상태뿐이다. redR1/에서 CmException 미발생 실패, oneR1/에서 후속 통과, beforeR2/와 twoR2/에서 각 8건 통과, threeR3{,b,c}/에서 각 3건 통과를 추가로 대조했다.

### 4. 결함과 재검증

| 결함 ID | 심각도·차단 여부 | 위치와 재현 방법 | 기대값·실제값 | 이전 회차 대비 결과 |
| --- | --- | --- | --- | --- |
| 기존 형식 위반 | 승인된 비교 항목 · 비차단 | HrUserMetaJPAdapterRepository.java 175행, J 실행 | 기존 공백 8자 위반 한 건과 일치 | 최초 회차, 변경 전 대비 추가 0건 |

이번 변경으로 발생한 차단 결함은 발견하지 않았다.

### 5. 추가 테스트와 미검증 항목

별도 테스트 소스는 추가하지 않았다. 독립적으로 기존 XML의 식별자·횟수와 모든 실패·오류·건너뜀, 비교용 형식 오류의 실제 행, 문서 링크·앵커, 구형 H2 스크립트와 테스트 프로필 연결 여부를 확인했다. Graphify 갱신 로그에 일부 추출 경고가 있어 변경한 Java 코드와 SQL도 직접 대조했다.

운영·공유 DB와 H2 외 제품의 실제 제약·기존 중복·격리 수준·잠금 동작은 승인 범위 밖이다. 루트 전체에 대한 잠금은 없으며 H2의 복합 키는 NULL 부모의 순번 중복을 차단하지 않는다. 전용 이동은 대상 형제 수만큼 갱신하므로 대규모 조직의 잠금 시간은 해당 제품의 격리 환경에서 확인해야 한다. 커밋 후 처리는 트랜잭션 동기화 관찰과 기존 이벤트 회귀로 확인했으며 운영 연동은 실행하지 않았다.

### 6. 회차 판정

**PASS** · 승인된 1~4단계 수락 조건을 충족했고 모든 필수 명령이 종료 0이다. 사전 분리한 J의 기존 위반 한 건 외에 새 실패·누락·단언 약화·승인 범위 이탈이 없다.

작업 주관자는 검증·최종 보고 및 할 일 기록을 반영한 뒤 검증 HEAD와의 차이가 허용된 결과 기록뿐인지 확인하고 최종 승인을 요청한다. 코드·테스트·설계·검사 기준·작업 대상 문서가 달라지면 전체 독립 검증을 다시 수행한다. 최종 승인 및 통합 여부는 작업지시자가 결정한다.
