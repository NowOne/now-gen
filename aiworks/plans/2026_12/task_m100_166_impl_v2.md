# 구현계획서 v2 — 트리 본인·하위 노드 상태별 집계 쿼리 누락 수정

- **GitHub Issue / 마일스톤:** NowOne/now-msa #166 (상위 #165), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task166` / `4802381fb`
- **상위 계획:** [수행계획서 v2 초안](task_m100_166_v2.md)
- **상태:** 승인 대기 초안. [구현계획서 v1](task_m100_166_impl.md)의 소스·테스트 범위와 구현 순서는 그대로 두고 관리자 대상 테스트 명령만 변경한다. v1 승인은 v2 실행 승인이 아니다. `BLOCKED` 상태를 유지한다.

## Stage 0 — 착수 전 검증

v2의 명시적 승인 후, 소스를 수정하기 전에 두 명령을 실행하고 그래프와 빌드 설정에서 생성 작업 및 소스 트리 자산 재생성이 없음을 확인한다.

```bash
./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.TreeSelfChildrenCountQueryTest -x :now-cm:now-cm-webui:minifyJS --dry-run
./gradlew :now-cm:now-cm-data-jpa:test --dry-run
```

둘 다 안전한 경우에만 기존 JPA 모듈 기준선을 실행한다. 종료 코드와 JUnit 결과, 작업 트리 상태를 기록한다. 어느 명령이든 실패하거나 재생성 경로가 다시 나타나거나 안전 여부를 확인할 수 없으면 중단한다. 추가 제외 옵션, 빌드 설정 변경 또는 범위 확대는 하지 않는다.

## Stage 1~3 — 변경된 명령과 기존 구현 범위

- **Stage 1:** [구현계획서 v1 Stage 1](task_m100_166_impl.md#stage-1--공통-sql-등록-및-설정-계약-검증)의 SQL 등록과 XML 계약 테스트를 그대로 수행하고 아래 관리자 대상 명령을 사용한다.
- **Stage 2:** [구현계획서 v1 Stage 2](task_m100_166_impl.md#stage-2--실제-어댑터-집계-검증)의 실제 어댑터·Hibernate·H2 검증을 그대로 수행하고 같은 관리자 대상 명령을 사용한다.
- **Stage 3:** 두 명령으로 회귀를 확인하고 v1처럼 단계별 증거와 최종 보고를 남긴다. H2 검증은 운영 SQL 방언이나 전체 관리자 앱의 검증이 아니다.

```bash
./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.TreeSelfChildrenCountQueryTest -x :now-cm:now-cm-webui:minifyJS
./gradlew :now-cm:now-cm-data-jpa:test
```

각 단계에서 수행계획서 v2 §5의 범위와 diff를 확인한다. Graphify 조건, 단계 보고·커밋, 강제 중단, 별도 승인 후 롤백 규칙은 구현계획서 v1과 동일하다.

## 대체 dry-run 증거 및 적용 한계

- 2026-12-04 대체 관리자 dry-run은 종료 코드 0이었다. 439개 작업 중 `minifyJS` 및 `minifyJsBase`, `minifyJsInfos`, `minifyJsLocales`, `minifyJsUI`는 없었고 `GenTest`, `now-cm-gen` 및 별도 생성 작업도 관찰되지 않았다. JPA dry-run은 v1에서 종료 코드 0이었으며 이번 검토에서는 재실행하지 않았다.
- 관리자 서버 및 WebUI `processResources`와 WebUI `jar`가 그래프에 남는다(`admin-alternative-dry-run.log:149,151,406`). WebUI의 `processResources.dependsOn minifyJS`(`now-cm/now-cm-webui/build.gradle:255,262`)에서 압축 작업만 제외한다. 따라서 XML 리소스 처리는 유지하지만 관리자 템플릿이 참조하는 `dist/js` 번들을 새로 만들지 않는다.
- 테스트 파일은 아직 없다. 계획한 테스트는 `Properties`로 실제 XML을 읽고 독립 Hibernate·인메모리 H2를 사용하며, Spring 전체 기동이나 템플릿·정적 자산 로딩에 의존하지 않는다. 실제 구현이 이 전제를 만족하는지 실행 전에 확인한다. 정적 자산 생성·제공·패키징 검증 또는 다른 관리자 테스트에 이 제외 옵션을 일반화하지 않는다.
- 실제 테스트, JPA 기준선, JUnit 집계는 이번 검토에서 수행하지 않았다. 로그: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task166-stage0-v2.q9nN4s/` (`admin-alternative-dry-run.log`, `config-review.log`, `resource-review.log`).
