# Stage 1 완료보고서 — JPA 0 기반 페이지 계약

- **GitHub Issue / 마일스톤:** NowOne/now-msa #168 (상위 #165, JPA-03·JPA-06), V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋 / 일자:** `local/task168` / `8c5d34251` / 2026-12-04
- **승인 근거:** [수행계획서 v1](../../plans/2026_12/task_m100_168.md)의 공개 계약 변경 및 Batch Stage 1~3 사전 일괄 승인, [구현계획서 v1](../../plans/2026_12/task_m100_168_impl.md) 및 소스 수정 승인. Spotless가 지적한 두 곳의 포맷 수정과 Stage 1 재개는 작업지시자 메시지 `승인`으로 별도 승인받았다.
- **Skill:** `java-coding-standards`의 명시적 타입, 명명 및 테스트 기준을 적용했다. Palantir 포맷은 Gradle Spotless 검증으로 확인했다.

## 변경 및 영향

- `AbstractJPAAdapter.java`: 유효한 `offset/limit`을 우선하고, 그 외에는 `page * size`로 0 기반 시작점을 구한다. `toPageResult`에서 `+1`을 제거했다. 공개 시그니처와 DTO 구조, `needPage=false` 및 `isAll`의 분기 동작은 유지했다.
- `JpaPageOffsetContractTest.java`: JPA 저장소 대역과 실제 로컬 어댑터로 공통 창의 시작 행과 응답 번호를 대조했다. 기존 로컬 어댑터 및 테스트 기대값을 확인한 뒤 `needPage=false`·`isAll`은 각 어댑터의 기존 분기 기대값을 검증했다. 이 단계의 대역은 SQL이나 COUNT를 검증하지 않는다.
- `docs/manual/persistence-jpa-guide.md`: 지정된 페이지 문구를 0 기반으로 정정하고 JPA REST/GraphQL 페이징 응답의 번호 변경을 명시했다.
- 로컬 어댑터, #160 테스트, 빌드 설정 및 의존성은 수정하지 않았다. 공통 용어집(`now-cm/GLOSSARY.md`)은 작업 트리에 없고 스키마 변경은 없다.

## 검증 결과

| 순서 | 검증 명령 | 종료 코드 / 결과 |
| --- | --- | --- |
| 편집 전 | 아래 승인 명령 3개의 `--dry-run` | 모두 0. 관리자 서버·자산 재생성·`GenTest` 없음 |
| 편집 전 | `./gradlew :now-cm:now-cm-data-jpa:test` | 0 / 기준선 50건 통과 |
| 최초 편집 후 | `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck` | 1 / 신규 테스트의 변수 할당과 Mockito `thenAnswer` 포맷 두 곳. 즉시 중단 |
| 재개 후 | 아래 승인 명령 3개의 `--dry-run` | 모두 0. 관리자 서버·자산 재생성·`GenTest` 없음 |
| 재개 후 1 | `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 / 포매터 CLI 및 `spotlessApply` 미사용 |
| 재개 후 2 | `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest` | 0 / 5건 통과 |
| 재개 후 3 | `./gradlew :now-cm:now-cm-data-jpa:test` | 0 / 55건 통과 |

기준선 50건과 재개 후 대상 5건·모듈 55건 모두 실패·오류·건너뜀 0건이다. 최종 모듈 XML의 ID 집합은 현재 기준선 50개와 대상 5개의 합집합과 정확히 일치한다. 누락 및 신규 실패는 없다. 대상 클래스 `com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest`의 ID는 다음과 같다.

- `calculatesStartFromPageWhenExplicitPairIsIncomplete()`
- `preservesAllFlagWhileNumberingPagedJpaResponseFromZero()`
- `preservesEachAdaptersBehaviorWhenPageFlagIsOff()`
- `returnsZeroBasedFirstAndLastPages()`
- `usesExplicitOffsetAndLimitBeforePageAndSize()`

세션 임시 경로 `task168-stage1.xSvtkj/`에 기준선과 최초 실패, `task168-stage1-resume.tgz2sS/`에 재개 결과의 명령·종료 코드·로그·JUnit XML·ID 목록을 보존했다. `git diff --check`를 통과했고 변경 경로를 수행계획서 §5와 대조했다.

## 다음 단계

본 단계의 소스·테스트·매뉴얼 및 이 보고서만 Stage 1 커밋에 포함한다. 상위 세션 대조 전 Stage 2에는 진입하지 않는다. SQL COUNT 계측과 제거, Graphify, #160 통합 후속 조치는 수행하지 않았다.
