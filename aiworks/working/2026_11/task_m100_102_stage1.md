# #102 Stage 1 완료 보고서 — 게시판 트리 규칙 계층 + 영속 조회·제약

> Issue: [#102](https://github.com/NowOne/now-msa/issues/102) `[CMS] 게시판 트리·콘텐츠 매핑 구현`
> 마일스톤: `m100` / 브랜치: `local/task102` / 커밋: `5d4f78754`
> 승인: **사전 일괄 승인(수행계획서 v1 §4 · front matter `approved_stages: 1-5`)**

## 1. 단계 목표와 결과

| 목표 | 결과 |
|---|---|
| `CmsBoardGuard`(순수 검증 유틸) 신규 | **완료** — 회사 소유권·경로 형식/깊이(≤8)·자기참조·자손 순환·필수값·길이·`default_yn`/`primary_yn` 값 검증 |
| 게시판 조회 SPI 5종 추가 | **완료** — `findByCompOidAndParentOid` · `findDescendantsByCompOidAndFullPathStartingWith` · `findDefaultByCompOid` · `findByCompOidAndBoardTypeAndBoardSlug` · `findByCompOidAndOid` |
| JPA 구현(파생 쿼리·어댑터) | **완료** — 경로 **경계 안전** prefix(구분자 `/` 부착) 조회, 결정적 정렬(`node_depth` → `sort_order` → `oid`) |
| 엔티티 UNIQUE/index 반영 | **완료** — `uq_now_cms_board_comp_type_slug` UNIQUE 1건 + index 4건 |
| 신규 테스트 3종 | **완료** — `CmsBoardPathTest`(3) · `CmsBoardGuardTest`(5) · `CmsBoardConstraintTest`(2) |

## 2. 변경 파일 (허용 목록 이내)

| 파일 | 구분 |
|---|---|
| `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/util/CmsBoardGuard.java` | 신규 |
| `now-cms/now-cms-persistence/src/main/java/com/nowone/cms/persistence/CmsBoardRepository.java` | SPI 확장 |
| `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/repository/CmsBoardJPARepository.java` | 파생 쿼리 추가 |
| `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsBoardJPAdapterRepository.java` | 어댑터 구현 추가 |
| `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsBoardEntity.java` | `@Table` 제약 반영 |
| `now-cms/now-cms-cmm/src/test/java/com/nowone/cms/cmm/util/CmsBoardPathTest.java` | 신규 테스트 |
| `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/util/CmsBoardGuardTest.java` | 신규 테스트 |
| `now-cms/now-cms-persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsBoardConstraintTest.java` | 신규 테스트 |

- `CmsBoardPath` · `CmsConst` 의 기존 값과 엔티티 필드 매핑은 **변경하지 않았다**(D1·D15 준수).
- 커밋 1개, 변경 8개 파일(386 insertions).

## 3. 실행한 검증

| 명령 | 종료 코드 | 결과 |
|---|---|---|
| `:now-cms:now-cms-cmm:test --tests CmsBoardPathTest` | 0 | 3건 통과 |
| `:now-cms:now-cms-service-default:test --tests CmsBoardGuardTest` | 0 | 5건 통과 |
| `:now-cms:now-cms-persistence-jpa:test --tests CmsBoardConstraintTest` | 0 | 2건 통과 |
| 회귀 5모듈(`cmm`·`persistence-jpa`·`service-default`·`graphql-service-default-controller`·`inter-default`) | 0 | **215건 통과 / 실패 0 / 오류 0 / 스킵 0** |
| `spotlessCheck` 3모듈(cmm·service-default·persistence-jpa) | 0 | 통과 (`spotlessApply` 미실행) |

- **회귀 기준선**: 착수 시점 205건 → Stage 1 종료 시점 **215건**(신규 10건). **초과 실패 0건**(AC20 충족).
- 오케스트레이터가 Stage 1 커밋을 **독립 재실행**으로 회귀를 확인함.

## 4. 설계 판단 (기본안 근거)

| 판단 | 근거 |
|---|---|
| `default_yn`·`primary_yn` 의 `null` 은 **허용**(기본값 `N` 정규화 대상) | DBML 기본값 `N` + 수행계획서 §3.4-(마) connect 기본안. `CmsBoardGuard` javadoc 에 명시 |
| 자손 조회는 어댑터가 prefix 에 구분자 `/` 를 **직접 부착** | `/b-root` 와 `/b-root2` 혼합 조회 방지(GLOSSARY §5.7.7) |
| `board_slug` 가 `null` 이면 slug 중복 사전 검사에서 제외 | DBML UNIQUE 의 NULL 관행 |
| 경로 깊이 8 초과·경로 형식 위반은 `DATA_VALIDATE_ERROR`, 순환은 `INVALID_STATUS`, 회사 불일치는 `ACCESS_DENIED` | GLOSSARY §5.7.1~§5.7.3 |

## 5. 위험·미해결

- 검증은 **단일 스키마 H2 기준**이다. 운영 DB·다중 스키마 잠금 동작은 보장하지 않는다(수행계획서 §3.4-(아)·§9 R2·R3, #108 운영 검증 대상).
- `node_depth` 의 DBML `BIGINT` ↔ `AbstractTreeEntity.nodeDepth` `Integer` 불일치는 `now-cm` 공통 모듈 갭으로 **이번 범위 밖**이다.
- `now_cms_board` 의 `sort_order` null 허용도 공통 `AbstractTreeEntity` 갭으로 범위 밖이다.

## 6. 다음 단계

Stage 2 — 게시판 서비스 구현(`CmsBoardService` SPI 확장 · `DefaultCmsBoardService` 규칙 구현 · 테스트 2종). 자동 승인 범위에 포함되어 있으므로 **자동 진행**한다.
