# #102 Stage 2 완료 보고서 — 게시판 서비스 규칙 구현

> Issue: [#102](https://github.com/NowOne/now-msa/issues/102) · 마일스톤 `m100` · 브랜치 `local/task102` · 커밋 `0a314711c`
> 승인: 사전 일괄 승인(수행계획서 v1 §4 · `approved_stages: 1-5`)

## 1. 단계 목표와 결과

| 목표 | 결과 |
|---|---|
| `CmsBoardService` SPI 확장 | **완료** — 도메인 operation 6종(`disable`/`enable`/`setDefault`/`move`/`listByParent`/`listTree`) + tenant 범위 조회 `findByCompOidAndOid` |
| `DefaultCmsBoardService` 규칙 구현 | **완료** — tenant 검증·깊이 8·자기참조/자손 순환 거부·이동 시 대상+자손 경로/깊이 재계산·`sort_order` 불변·기본 게시판 단일성·상태 전환·DFS pre-order 트리 조회 |
| 저장소 목록 조회 추가 | **완료** — `findDefaultsByCompOid`(기본 게시판 목록, `insert_time`→`oid` 정렬) |
| 신규 테스트 2종 | **완료** — `DefaultCmsBoardServiceTest` 14건(H2 실제 와이링) · `CmsBoardTreeIntegrationTest` 1건(선언적 트랜잭션 프록시 기반 동시 이동) |

## 2. 변경 파일

| 파일 | 구분 |
|---|---|
| `now-cms/now-cms-service/.../CmsBoardService.java` | SPI 확장 |
| `now-cms/now-cms-service-default/.../impl/DefaultCmsBoardService.java` | 서비스 구현 |
| `now-cms/now-cms-persistence/.../CmsBoardRepository.java` | `findDefaultsByCompOid` 추가 |
| `now-cms/now-cms-persistence-jpa/.../repository/CmsBoardJPARepository.java` | 파생 쿼리 추가 |
| `now-cms/now-cms-persistence-jpa/.../CmsBoardJPAdapterRepository.java` | 목록 조회·루트 이동 반영·UNIQUE 오류 변환 |
| `now-cms/now-cms-service-default/src/test/.../DefaultCmsBoardServiceTest.java` | 신규 |
| `now-cms/now-cms-service-default/src/test/.../CmsBoardTreeIntegrationTest.java` | 신규 |
| `aiworks/working/2026_11/task_m100_102_stage1.md` | Stage 1 보고서(지연 커밋) |

## 3. 실행한 검증

| 명령 | 종료 코드 | 결과 |
|---|---|---|
| `service-default:test --tests DefaultCmsBoardServiceTest --tests CmsBoardTreeIntegrationTest` | 0 | 15건 통과 |
| 회귀 5모듈 | 0 | **230건 통과 / 실패 0 / 오류 0 / 스킵 0** (cmm 21 · service-default 134 · persistence-jpa 29 · graphql-controller 36 · inter-default 10) |
| `spotlessCheck` (service-default, service) | 0 | 통과 (기본 GRADLE_USER_HOME, `spotlessApply` 미실행) |

- **회귀 기준선**: Stage 1 종료 시점 215건 → **230건**(신규 15건). **초과 실패 0건**(AC20 충족). 오케스트레이터 독립 재실행으로 확인함.

## 4. 설계 판단 기록

| # | 판단 | 근거 |
|---|---|---|
| D2-1 | 상속 제너릭 `changeParentOrder`/`changeUseYn` 은 `UNSUPPORTED_OPERATION` 으로 **거부**한다 | `compOid` 가 없어 tenant 범위를 보장할 수 없음. 이동은 `move`, 상태 변경은 `disable`/`enable` 사용 |
| D2-2 | 상속 `get(oid)`·`updateChildrenPath` 는 base 내부용으로 유지하고, tenant 범위 조회는 `findByCompOidAndOid` 로 분리 | base `processAdd`/`processEdit` 가 부모 조회에 사용 |
| D2-3 | `add`/`edit`/`remove` 는 base 계약을 유지하되 **DTO 의 `compOid` 를 요청 회사**로 사용하고, 부모의 `comp_oid` 와 불일치 시 `ACCESS_DENIED` | base 계약에 compOid 인자가 없음 |
| D2-4 | `default_yn` 단일성은 (a) 대상 row lock + (b) 현재 기본 게시판 row lock 을 **oid 오름차순**으로 획득(deadlock 방지) → 해제/지정 → (c) 자기 조정(회사 default 목록 재조회 후 가장 오래된 1건만 유지) | 회사 공통 잠금 앵커 부재 대응. 자기 조정은 항상 마지막 단계 |
| D2-5 | 어댑터 `remove` 가 **실제 물리 삭제**임을 확인 → 계약대로 `DELETED` 마킹은 `super.edit(processRemove(...))` 로 구현 | 생성 스켈레톤과 어댑터 동작 불일치. 물리 삭제면 자식 게시판이 고아가 되어 계약 위반 |
| D2-6 | 어댑터 `add`/`edit` 에 `flush()` 후 UNIQUE 위반을 `ALREADY_REGISTERED_VALUE` 로 변환 | 서비스 사전 검사와 DB UNIQUE **이중 방어**의 DB 쪽 수렴 |
| D2-7 | 루트 이동 시 `parent_oid` 가 NULL 로 반영되어야 하므로, 어댑터의 부모 갱신 조건을 `parentOid != null || fullPath != null` 로 보완 | 경로가 명시된 갱신에서 null 부모가 무시되면 루트 이동이 반영되지 않음 |

## 5. 위험·미해결

1. **회사 기본 게시판 동시 지정(기존 기본 없음)**: 서로 다른 대상에 대한 동시 `setDefault` 는 공통 잠금 앵커가 없어 자기 조정의 가시성 한계로 **일시적으로 기본 2건이 관측될 수 있다**. 코드 javadoc·테스트 주석에 명시했고, "완전 직렬화"를 주장하지 않는다. → 잔여 위험으로 최종 보고에 기록.
2. H2 검증은 운영 DB 잠금 동일성·다중 스키마 동작을 보장하지 않는다(단일 스키마 기준, #108 운영 검증 대상).
3. `node_depth` DBML `BIGINT` ↔ 엔티티 `Integer` 불일치, `sort_order` null 허용은 `now-cm` 공통 갭으로 범위 밖.

## 6. 다음 단계

Stage 3 — 콘텐츠-게시판 매핑 계층(`connect`/`unlink`/`setPrimary`/`reorder`/`listByBoard`). 자동 승인 범위에 포함되어 **자동 진행**한다.
