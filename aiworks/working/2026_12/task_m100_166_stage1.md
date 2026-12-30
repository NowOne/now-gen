# #166 Stage 1 — 공통 SQL 등록 및 XML 계약 검증

- **Issue / 마일스톤 / 브랜치:** NowOne/now-msa #166 / V1.0.0 (`m100`) / `local/task166`
- **범위:** 수행계획서·구현계획서 v2, Batch Stage 1. 작업지시자 `승인`으로 관리자 모듈의 Gradle Spotless 결과를 포맷 증거로 수용하고 중단을 해제했다.

## 변경

- 관리자 서버 `db.query.common.xml`에 `query.cmm.tree.self.children.useyn.count`를 추가했다. 시작 OID부터 `parent_oid`로 순회하고 최종 행 집계에만 `item_status`를 적용한다. 기존 자식 전용 키는 그대로 유지했다.
- `TreeSelfChildrenCountQueryTest.java`에 실제 관리자 리소스를 `Properties`로 로딩해 키·비공백 값·테이블 토큰·바인딩 자리표시자를 확인하는 계약 테스트를 추가했다. Spring 전체 기동, 정적 자산, 외부 DB에 의존하지 않는다.

## 검증

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.TreeSelfChildrenCountQueryTest -x :now-cm:now-cm-webui:minifyJS --dry-run` | 0 | 439개 작업, 자산 재생성·GenTest 없음 |
| `./gradlew :now-cm:now-cm-data-jpa:test --dry-run` | 0 | 19개 작업, 자산 재생성·GenTest 없음 |
| `./gradlew :now-cm:now-cm-data-jpa:test` | 0 | Stage 0 기준선 JUnit 40건, 실패·오류·건너뜀 0 |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.TreeSelfChildrenCountQueryTest -x :now-cm:now-cm-webui:minifyJS` | 0 | JUnit 계약 테스트 1건, 실패·오류·건너뜀 0 |
| `./gradlew :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck --dry-run` | 0 | `spotlessJava`, `spotlessJavaCheck`만 포함 |
| `./gradlew :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck` | 0 | Palantir 2.100.0 포맷 위반 없음 |
| `git diff --check`, `shasum -a 256 -c <기록된 소스 해시 목록>` | 0 | 공백 오류 없음, 검증된 XML과 테스트 내용 일치 |

별도 Palantir CLI는 Jackson 클래스 누락으로 종료 1이었으며, 승인받은 저장소 내 Gradle Spotless가 이를 대체했다. Graphify는 갱신 대상 산출물이 승인 범위에 없고 계약 검증에 필요하지 않아 미실행했다. 실제 어댑터 SQL 실행은 Stage 2 범위다.

- 테스트 증거: `now-cm/now-cm-data-jpa/build/test-results/test/TEST-*.xml`, `now-mvc-server/now-admin-mvc-server/build/test-results/test/TEST-com.nowone.web.mvc.spring.config.TreeSelfChildrenCountQueryTest.xml`.
- 로그: 세션 임시 디렉터리 `task166-resume.69gXZ2/` 및 `task166-spotless.h5sM7n/`. 절대 경로 및 승인 증거는 로컬 WSM 참조.
