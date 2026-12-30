# Stage 2 완료보고서 — 페이징 목록의 불필요한 COUNT 제거

- **GitHub Issue / 마일스톤:** NowOne/now-msa #168 (상위 #165, JPA-03·JPA-06), V1.0.0 (`m100`)
- **브랜치 / Stage 2 기준 커밋 / 일자:** `local/task168` / `dd71664fc` / 2026-12-04
- **승인:** [수행계획서 v1](../../plans/2026_12/task_m100_168.md)의 Batch Stage 1~3 승인 및 [구현계획서 v2 보완](../../plans/2026_12/task_m100_168_impl.md#6-v2-보완--stage-2-최대-페이지-크기-호환성)에 기록한 최대 크기 경계 결정(`승인`, 2026-12-04).
- **Skill:** `java-coding-standards`에 따라 타입을 명시하고 회귀 테스트를 독립된 픽스처로 구성했다. Palantir 포맷은 Gradle Spotless로 검증했다.

## 변경

- `AbstractJPAAdapter.java`: `listEntityBySearchParam`의 페이징 분기만 변경했다. 실제 페이지 크기가 `Integer.MAX_VALUE` 미만이면 `findBy`와 `slice`를 사용하고, 최대값이면 기존 `findAll`을 사용한다. Spring Data JPA 4.1.2는 `slice`에 `size + 1`을 설정하며, 계측 테스트 런타임 Hibernate 7.4.13.Final은 오버플로한 음수 크기를 거부한다. 최대값 분기는 기존 공개 입력과 반환값을 보존한다. `listWithPage`는 변경하지 않았다.
- `JpaPageOffsetContractTest.java`: 기존 단위 회귀 대역에 슬라이스 창 검증을 추가하고, 같은 파일의 중첩 H2 테스트에서 실제 SQL을 확인했다. 빌드 설정·의존성, 매뉴얼·UI·로컬 어댑터, #160 테스트는 변경하지 않았다.

## H2 계측

단일 인메모리 스키마에서 `StatementInspector`를 사용했다. 각 조회 직전에 수집 내용을 초기화해 DDL·픽스처 INSERT 및 직전 조회를 제외했다. 일치 행 5개와 제외 행 1개를 넣고 내림차순 정렬, 오프셋 1을 사용했다. 크기 2의 창은 `[4, 3]`으로 꽉 차고 뒤에 일치 행 `[2, 1]`이 남는다.

| 조회 경로 | 크기 | 반환 ID(순서) | SQL 총계 / COUNT | 전체 건수 |
| --- | ---: | --- | --- | --- |
| 변경 전과 같은 `findAll` 호출 | 2 | `[4, 3]` | 2 / 1 | 5 |
| 변경 후 콘텐츠 전용 `list` | 2 | `[4, 3]` | 1 / 0 | 해당 없음 |
| 변경하지 않은 `listWithPage` | 2 | `[4, 3]` | 2 / 1 | 5 |
| 기존 호출 및 변경 후 `list` 각각 | `Integer.MAX_VALUE` | `[4, 3, 2, 1]` | 각각 1 / 0 | 해당 없음 |

일반·최대 크기 모두 같은 데이터, 조건, 정렬, 오프셋을 사용한 이전 경로와 콘텐츠가 일치했다. 운영 DB 방언은 이 H2 검증의 범위가 아니다.

## 명령 및 결과

| 순서 | 명령 | 종료 코드 / 결과 |
| --- | --- | --- |
| 1 | `./gradlew :now-cm:now-cm-data-jpa:test --dry-run` | 0 |
| 2 | `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest --dry-run` | 0 |
| 3 | `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run` | 0 |
| 4 | `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 |
| 5 | `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest` | 0 / 7건 통과 |
| 6 | `./gradlew :now-cm:now-cm-data-jpa:test` | 0 / 57건 통과 |

대상·모듈 검증은 Spotless 이후 실행했으며 실패·오류·건너뜀은 모두 0건이다. 최종 모듈 JUnit ID는 Stage 1의 55개와 신규 2개의 합집합과 정확히 일치한다. 추가 ID는 다음 두 개다.

- `com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest$SqlTests#keepsLegacyContentAtMaximumPageSize()`
- `com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest$SqlTests#skipsCountOnlyForContentQueryOnFullWindow()`

세션 임시 경로 `task168-stage2.9Q8bG4/`에 명령·종료 코드·로그·JUnit XML·ID 목록을 보존했다. dry-run에서 관리자 서버, `GenTest`, 자산 재생성 작업은 없었다. 전체 저장소 테스트, 포매터 CLI·`spotlessApply`, Graphify는 실행하지 않았다. 상위 세션 대조 전 Stage 3에는 진입하지 않는다.
