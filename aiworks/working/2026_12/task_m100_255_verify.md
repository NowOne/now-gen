# 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- [GitHub NowOne/now-msa #255](https://github.com/NowOne/now-msa/issues/255) · V1.0.0 · Full HIGH · Batch 1~3단계. 상태 파일 §1 원문과 §3 승인, [수행계획 v1](../../plans/2026_12/task_m100_255.md)과 [구현계획 v1](../../plans/2026_12/task_m100_255_impl.md)을 대조했다.
- `local/task255` · `/Users/nowone/.codex/worktrees/task255/now-msa`
- 최초 기준·규칙 `ba0d15812312d3dada8c2c942362463a46ce036d`
- HEAD `8d21e89f0a2815457537040a4c362a830694e03c`
- 후보 트리 `0039c4bd4f01e7d1c3c39829575974c69328fbc3`
- 구현 미참여 `/root/verify255` · 2026-12-15 17:08:09~17:10:33 KST · 로컬 Gradle Wrapper 오프라인, Java 25 도구 체인, 격리 H2.
- 시작·종료 HEAD와 트리, 기준 대비 전체 diff SHA-256 `7d0553875bc79bcb14e56cd0c7bbd43a890cb803cb4e64e935d8dc33cabccaa1`이 일치했다. 두 차례 인덱스·작업 파일 일치 검사와 `git diff --check`를 통과했고 미추적 포함 상태 출력이 없었다. 승인 12파일·5커밋 중 10파일·3커밋이다.

### 2. 수락 조건과 설계 검토

| ID | 요구사항 | 코드·테스트 위치 | 실제 결과 | 판정 |
|---|---|---|---|---|
| 01 | 로그인 사용자 기준 등록·수정 | `HrGroupMutationGqlController` 38~62행, `HrGroupMutationGqlControllerTest` | DEPT·VG, C 지정·생략 모두 등록 A/A, 수정 시 최초 정보 미전달·수정자 B. 요청 시각 제거 | PASS |
| 02 | 커밋 후 저장값 | `HrGroupAuditIntegrationTest.persistsLoginActors`, `HrGroupJPAdapterRepository` 90~93·178~183행 | 실제 서비스·JPA와 별도 트랜잭션 조회에서 A/A → A/B, 최초 등록 시각·소유자 보존, 이름 변경, ADD·EDIT 각 1건 | PASS |
| 03 | 무효 처리자 거부 | `rejectsMissingActor`, `rejectsWithoutWriting` | 사용자 없음·OID null·빈 값·공백 모두 컨트롤러에서 ACCESS_DENIED. 서비스 호출·신규 행·추가 이벤트 없음, 기존 행 불변 | PASS |
| 04 | 회사·권한·호환성·그룹 회귀 | `rejectsMissingCompany`, `bindsGroupMutations`, `GqlSchemaMappingAspect`, membership.md §2.4 | 회사 컨텍스트 우선·누락 거부, 매핑과 권한 경로 유지, 상태·유형·이동·정렬 회귀 통과. 공개 SDL·공통 코드·JPA·기존 단언 변경 없음 | PASS |

### 3. 검사와 회귀 비교

[수행계획 §5](../../plans/2026_12/task_m100_255.md#5-검증과-중단-기준) 명령을 각각 `--dry-run` 후 그대로 실행했다. 생성·자동 수정 작업은 없었다. 근거는 `/private/tmp/now255.PI2acXdS/` 아래 `verify{A,I,B}.dry`, `.log`, 동명 폴더 XML이다.

| 필수 검사 | 종료 | 통과 | 실패·오류 | 건너뜀·누락 | 확인 결과 |
|---|---:|---:|---:|---:|---|
| A | 0 | 16 | 0 | 0 | B에 포함 |
| I | 0 | 11 | 0 | 0 | 소속 5·신규 그룹 6 |
| B | 0 | 367 | 0 | 0 | 서비스 317·연동 14·GraphQL 서비스 12·컨트롤러 23·공통 1 |

- `xml/` 37개에서 변경 전 HR 359건의 클래스·검사 이름·횟수가 전부 일치하고 신규 8건만 추가됐다. 관리자 변경 전 XML은 따로 없어 `admin.log` 성공과 기준 커밋의 소속 검사 5개 메서드를 이번 XML과 대조했다. 단계별 XML과도 일치했다.
- `red255R`에서 `usesLoginActorOnAdd()` 기대 A·실제 C 실패 후 `green255R` 동일 검사 통과를 확인했다. JPA 자체 테스트는 기준과 동일한 NO-SOURCE, JPA 컴파일과 대상 Spotless는 UP-TO-DATE였다.

### 4. 결함과 재검증

차단 결함과 신규 회귀가 없다. 단계 역순 복구가 가능하며 1단계 복원 시 요청값을 감사 필드로 사용하는 위험이 돌아온다.

### 5. 추가 테스트와 미검증 항목

별도 테스트를 추가하지 않았다. 관리자 서버 기동·운영 인증 조립·다중 스키마·운영 데이터는 승인 범위 밖이다. `ACCESS_DENIED`는 그룹 컨트롤러 검사 결과이며 기존 공통 Aspect는 비로그인 요청을 먼저 `NOT_LOGIN`으로 거부한다.

### 6. 회차 판정

**PASS**. 필수 검사 종료 0, 수락 조건 충족, 신규 회귀와 범위 이탈 없음. 주관자는 결과 기록 외 변경이 없는지 확인한 뒤 최종 승인을 요청한다. 검증 대상 또는 검사 기준이 달라지면 재검증한다.
