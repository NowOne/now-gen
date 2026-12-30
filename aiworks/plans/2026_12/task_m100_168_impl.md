# 구현계획서 v1 — JPA 페이지 번호 일관화 및 목록 COUNT 제거

- **GitHub Issue / 마일스톤:** NowOne/now-msa #168 (상위 #165, JPA-03·JPA-06), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task168` / `8c5d34251`
- **작성일 / 분류:** 2026-12-04, HIGH / Full, `BUG_FIX`, `TEST`
- **승인 근거:** 작업지시자 메시지 `Batch 모드로 승인`(2026-12-04). [수행계획서 v1](task_m100_168.md), 그 §2의 0 기반 공개 페이지 번호 전환, Batch Stage 1~3 사전 일괄 승인에 한정한다.
- **상태:** 구현계획서 v1 초안. 별도 구현계획 및 소스 수정 승인 대기. Stage 미착수.

## 1. Stage 1 — 기준선 및 페이지 계약

1. 소스 편집 전 §4의 JPA 명령 3개를 각각 `--dry-run`으로 실행해 작업 그래프를 확인한다. 금지 작업이 없으면 JPA 모듈 테스트를 실제 실행해 현재 기준선의 종료 코드, JUnit 테스트 ID 및 건수를 기록한다. 과거 50건은 참고치이며 현재 기준선이 아니다. 신규 대상 클래스의 실제 실행은 테스트를 작성한 뒤에만 한다.
2. `AbstractJPAAdapter.toPageable`의 시작점 계산을 0 기반 경로 하나로 통일한다. 유효한 명시적 `offset/limit`을 우선 사용하고, 그 외에는 `size`를 사용한 `page * size`로 시작점을 구한다. 기존 `page - 1` 보정은 제거하며 명시적 오프셋을 페이지 경계로 반올림하지 않는다. `toPageResult`의 무조건적인 `+1`을 제거해 페이징 응답의 번호를 0부터 반환한다. 공개 시그니처·DTO 구조, `needPage=false` 분기 및 `isAll` 동작은 바꾸지 않는다.
3. `docs/manual/persistence-jpa-guide.md:77–78,676–677`의 예시와 페이지 번호 문구만 0 기반으로 수정한다. 페이징된 JPA REST/GraphQL 응답의 `page`가 1 기반에서 0 기반으로 바뀐다는 승인된 계약을 적용한다.
4. `JpaPageOffsetContractTest` 한 파일에 JPA·로컬 어댑터 계약 회귀를 추가한다. 단언을 작성하기 전에 로컬 어댑터 `normalizePage`, `list`, `listWithPage`와 기존 로컬 테스트의 기대값을 대조한다. 공통 페이징 계약에서 두 어댑터의 시작 위치(첫 행)와 응답 번호가 일치하는지 확인한다. 플래그 켜짐·꺼짐, `page/size`보다 우선하는 명시적 `offset/limit`, 첫·마지막 페이지, 명시적 정렬을 포함한다. `needPage=false`와 `isAll`은 각 어댑터의 기존 기대값을 검증하며 두 구현의 분기 동작을 새로 맞추지 않는다.
5. §4의 통과 조건을 충족하면 기준선과 대상 결과를 Stage 1 보고서에 기록하고 해당 단계 변경과 함께 커밋한다.

## 2. Stage 2 — H2 쿼리 계측 및 COUNT 제거

1. 같은 테스트 파일에 중첩 픽스처를 두고 JPA 모듈에 이미 설정된 H2 테스트 의존성을 사용한다. 외부 DB나 서버를 띄우지 않는다. 동일한 데이터와 검색 조건으로 변경 전후의 콘텐츠, 정렬 순서, 시작 오프셋을 비교한다. Hibernate 통계 또는 `StatementInspector`로 두 호출 경로를 각각 계측하고, 픽스처 준비 SQL이 측정에 섞이지 않도록 한다.
2. `listEntityBySearchParam`의 페이징 분기만 `findBy(spec, query -> query.slice(pr).getContent())`로 전환한다. 최대 `size+1`행을 읽더라도 반환 콘텐츠·정렬·오프셋은 유지한다. `listWithPage`의 `findAll`/`Page` 경로는 전체 건수 계산을 위해 그대로 둔다.
3. 페이지가 꽉 차고 뒤에도 일치 행이 있는 데이터로, 콘텐츠 전용 경로에는 COUNT가 없고 `listWithPage` 경로에는 COUNT가 있으며 `totalCount`가 정확한지 확인한다. 이 사례는 Spring Data가 COUNT를 생략할 수 있는 마지막 부분 페이지와 구분한다. 기대 결과를 깨는 의도적 실패 명령은 단계 통과 조건으로 쓰지 않는다.
4. §4의 통과 조건을 충족하면 콘텐츠 비교와 COUNT 계측 결과를 Stage 2 보고서에 기록하고 해당 단계 변경과 함께 커밋한다.

## 3. Stage 3 — 최종 회귀, Graphify 및 보고

1. §4의 대상·모듈 회귀와 Spotless 검증을 마무리하고 검증 결과와 기준선을 대조한다. 허용 경로와 파일 예산을 확인한 뒤 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행한다. Git이 무시하는 로컬 `graphify-out/`의 산출물(캐시·매니페스트 포함)만 허용한다. HTML 생성과 Graphify 산출물 커밋은 금지하며 별도 승인 없는 파일 예산 예외는 적용하지 않는다.
2. 단계 검증을 통과하면 Stage 3 보고서와 해당 단계 변경을 커밋한다. 수행계획서와 저장소 규칙에 따라 최종 결과보고서와 오늘 할 일 갱신을 커밋하고 최종 승인을 요청한다. 통합·push·Issue 종료는 별도 승인 전 수행하지 않는다.

## 4. 검증 명령 및 통과 조건

```bash
./gradlew :now-cm:now-cm-data-jpa:test
./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest
./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck
```

- 각 실제 실행 전 동일 명령에 `--dry-run`을 붙여 작업 그래프를 확인한다. 로컬 어댑터 변경이 별도로 승인되어 실제로 발생할 때만 `./gradlew :now-cm:now-cm-data:test`를 같은 방식으로 검증한다. 현 허용 범위에 로컬 어댑터 수정은 포함되지 않는다.
- 실행 명령과 종료 코드, JUnit 실행·성공·실패·오류·건너뜀 건수를 단계별로 기록한다. 대상 클래스가 실제 실행됐는지 JUnit 결과로 확인하고 dry-run 결과는 별도로 기록한다. 승인된 검증 명령 종료 코드 0, 신규 실패 및 기준선 초과 실패 0을 단계 통과 조건으로 삼는다.
- 자산 재생성, 관리자 서버 테스트, `GenTest`, 포매터 CLI 직접 실행을 금지한다. Java 구현에는 `java-coding-standards`와 명시적 타입을 적용하고, Palantir 포맷 검증은 Gradle Spotless 작업만 사용한다.

## 5. 허용 범위 및 승인 게이트

- 변경은 [수행계획서 v1 §5 허용 파일 목록](task_m100_168.md#5-허용-파일-목록)으로 제한한다. 운영 소스는 `AbstractJPAAdapter.java`, 테스트는 `JpaPageOffsetContractTest.java` 한 파일, 매뉴얼은 지정된 페이지 문구만 수정한다. 빌드 설정·의존성, 로컬 어댑터와 UI, JPA-04·JPA-05·JPA-09는 변경하지 않는다.
- `devel`에만 있는 #160의 `JpaPageContractTest`(`4aeabb91d`)는 1 기반 응답을 기대한다. 해당 테스트의 기대값 수정과 같은 경로에서 발생하는 경우의 add/add 충돌 처리는 `devel` 통합 시 별도 승인을 받아 진행한다. 이 작업 브랜치에서 해당 테스트를 추가하거나 편집하지 않는다.
- 구현계획 및 소스 수정 승인 전에는 Stage 1에 착수하지 않는다. 승인 후에도 현재 Stage 검증 통과, 허용 범위 준수, 단계 보고서 및 커밋, 강제 중단 조건 없음이 모두 충족돼야 다음 Stage에 들어간다. 범위 위반·검증 실패·예산 초과 등 수행계획서 §6의 중단 조건이 발견되면 즉시 중단하고 사유와 재개 조건을 기록한다. 미완료 Stage는 커밋하지 않으며 롤백은 별도 승인 후 Stage 커밋 단위로 수행한다.

## 6. v2 보완 — Stage 2 최대 페이지 크기 호환성

- **승인 근거:** 작업지시자 메시지 `승인`(2026-12-04). 최대 크기의 기존 동작을 보존하는 Stage 2 분기 및 경계 회귀 검증만 추가 승인했다. 수행계획서 v1, §5 파일 범위와 다른 Stage의 계약은 유지한다.
- **확인 근거:** 로컬 Spring Data JPA 4.1.2 소스의 `FetchableFluentQueryBySpecification.readSlice`는 `setMaxResults(pageable.getPageSize() + 1)`을 호출한다. 기존 `SimpleJpaRepository.readPage`는 크기를 그대로 전달한다. `SearchParam`과 `OffsetLimitPageable`이 허용하는 `Integer.MAX_VALUE`에 1을 더하면 음수로 넘치며, Stage 1 실행 로그에서 확인한 Hibernate ORM 7.4.13.Final의 `AbstractSelectionQuery.setMaxResults`는 음수를 거부한다.
- **결정:** 공개 페이지 크기를 제한하지 않는다. 콘텐츠 전용 페이징 분기에서 실제 `Pageable` 크기가 `Integer.MAX_VALUE` 미만일 때만 `findBy(... slice ...)`를 사용한다. 그 경계에 도달하면 기존 `findAll(spec, pr).getContent()`를 그대로 사용한다. `Pageable.getPageSize()`는 `int`이므로 더 큰 값은 없다. `listWithPage`의 `Page` 경로는 변경하지 않는다.
- **검증:** H2에서 기존 `findAll` 경로와 일반 slice의 데이터·순서·시작 위치가 같고 일반 경로에서 COUNT가 사라지는지 확인한다. 별도로 최대 크기 입력에서 예외 없이 기존 콘텐츠를 반환하는지 확인한다. 꽉 찬 페이지 뒤에 추가 일치 행이 있는 경우 `listWithPage`의 COUNT 및 `totalCount`를 확인한다. 픽스처 준비 SQL은 계측에서 제외한다.
- **Stage 3 파일 예산 승인:** 작업지시자 메시지 `승인`(2026-12-04). #168 `max_files: 30` 산정에서 Git이 무시하는 로컬 `graphify-out/` 산출물만 제외한다. HTML 생성과 Graphify 산출물 커밋 금지, 나머지 허용 경로 및 상한은 유지한다. 이 예외는 #168에만 적용한다.
