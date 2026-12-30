# Stage 2 완료보고서 — 서버 레이어 rename (DTO · Entity · Adapter · GraphQL)

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#123](https://github.com/NowOne/now-msa/issues/123) (재개 OPEN) / m100 (V1.0.0) |
| 브랜치 | `local/task123` |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_123_impl_v2.md` v1 §1 Stage 2 |
| Stage | 2 / 6 (rename 작업) |
| 작성일 | 2026-11-26 |

## 1. Stage 2 목표

`ShareConfig` 의 서버 측 계약(DTO · JPA Entity · Adapter · GraphQL 스키마)에서 `configGroup` → **`groupOid`** 로 통일한다.
DBML(Stage 1)과 코드 명칭을 일치시키고, 공개 GraphQL API 필드명을 `groupOid` 로 변경한다.

## 2. 변경 파일 (허용 목록 #3~#7)

| # | 파일 | 변경 내용 |
|---|---|---|
| 3 | `now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareConfig.java` | `DTO`·`Input` 의 필드 `configGroup` → `groupOid`, `Input.toDTO()` 의 `.configGroup(configGroup)` → `.groupOid(groupOid)` |
| 4 | `now-share/now-share-persistence-jpa/.../entity/ShareConfigEntity.java` | `@Column(name = "group_oid", length = 50, nullable = false)` + 필드 `groupOid` |
| 5 | `now-share/now-share-persistence-jpa/.../ShareConfigJPAdapterRepository.java` | `convertToEntity`(`entity.setGroupOid(dto.getGroupOid())`) · `convertToDTO`(`entity.getGroupOid()`) · `updateToEntity`(`if (dto.getGroupOid() != null)`) |
| 6 | `now-share/now-share-graphql-service/src/main/resources/graphql/mvc.ShareConfig.graphqls` | `type ShareConfig` · `input ShareConfigInput` 의 `configGroup: String` → `groupOid: String` (각 1곳) |
| 7 | `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/share/share.config.graphqls` | 동일 2곳 (관리자 서버 스키마) |

## 3. 검증 결과

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `./gradlew :now-share:now-share-cmm:compileJava :now-share:now-share-persistence-jpa:compileJava :now-share:now-share-graphql-service:compileJava :now-share:now-share-service-default:compileJava :now-share:now-share-inter-default:compileJava :now-share:now-share-graphql-service-default:compileJava` | **PASS** | BUILD SUCCESSFUL in 2s (6개 모듈 컴파일) |
| V2 | `./gradlew :now-mvc-server:now-admin-mvc-server:compileJava` | **PASS** | BUILD SUCCESSFUL in 8s — 관리자 서버 모듈(관리자 서버가 share 모듈을 직접 참조) 컴파일 통과 |
| V3 | `grep -rn "configGroup\|config_group" now-share/now-share-cmm now-share/now-share-persistence-jpa now-share/now-share-graphql-service now-mvc-server/.../graphqlall/share` | **PASS** | **잔존 0건** (생성 템플릿 2종은 Stage 3 대상) |
| V4 | GraphQL 스키마 2종 대조 | **PASS** | 두 파일 모두 `groupOid: String` 2곳(각), `configGroup` 0건 |
| V5 | 저장소 전수 참조 확인 | **PASS** | `ShareConfig` 를 참조하는 다른 Java 코드는 `ShareBeanConfig` 의 이벤트 리스너 등록뿐(필드 접근 없음) → 영향 없음 |
| V6 | `git status` 범위 확인 | **PASS** | 본 Stage 소스 5종 + 보고서. 개발자 미커밋 4종 미포함 |
| V7 | E2E | **NOT_RUN** | Stage 5 예정 |

> **검증 중 발견·수정**: `ShareConfigJPAdapterRepository.updateToEntity()` 의 부분 갱신 블록(`dto.getConfigGroup()`)이 1차 일괄 치환에서 누락되어 컴파일 오류 2건으로 검출 → 해당 블록을 `getGroupOid/setGroupOid` 로 정정 후 재컴파일 통과.

## 4. 수락 조건 대비

| 수락 조건 | 상태 | 근거 |
|---|---|---|
| AC1 이름 일관(DBML·코드·스키마·시드·JS) | **부분 충족** | DBML(Stage 1) + 서버 레이어(Stage 2) 반영. JS·시드 SQL 은 Stage 3~4 |
| AC3 GraphQL `groupOid` 동작 / `configGroup` 요청 시 오류 | **구현 완료, 동작 확인은 Stage 5** | 스키마 2종 갱신 |

## 5. 위험 · 남은 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| 공개 GraphQL API 필드명 변경 | **하위 호환성 영향** | `shareConfig` 를 직접 호출하는 외부 클라이언트가 `configGroup` 을 쓰면 스키마 오류 발생. 저장소 내 직접 호출자는 UI JS(Stage 3) 뿐이며 **inter service 는 `configId`·`configValue` 만 사용** → 영향 없음 |
| 운영 DB 컬럼명 | 미적용(Stage 4 문서만) | 코드 동시 배포 후 DDL 적용 필요 |
| 생성 템플릿 2종 미반영 | Stage 3 | `now-share-webmvc-server/.../template/grid/ShareConfig.gql.query.js` · `ShareConfig.ui.info.js` |

## 6. 작업지시자 승인 요청

- Stage 2(5개 파일 변경 + 컴파일 검증 PASS) 승인 → Stage 3(WebUI·생성 템플릿 + 번들 재생성) 착수
