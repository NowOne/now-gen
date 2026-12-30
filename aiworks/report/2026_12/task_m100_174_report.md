# 최종 결과보고서 — PersistCache 그룹 조회의 컬럼명·접두사 불일치 정합화 (#174)

- **GitHub Issue:** NowOne/now-msa #174 (상위 #165 JPA-10 후속, #171 반영 시 발견) — https://github.com/NowOne/now-msa/issues/174
- **마일스톤:** V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task174` / `0b5bc775f` (`devel`, #173 통합 후)
- **모드:** Batch (`/todaytodo #174 batch`) — Stage 1~4 사전 일괄 승인, 통합·push·Issue 종료는 별도 승인 대상
- **작성일:** 2026-12-04
- **상태:** **최종 승인 대기.** 통합(merge)·push·Issue 종료는 수행하지 않았다.

## 1. 결함과 해결

| # | 결함 (실측) | 해결 |
| --- | --- | --- |
| 1 | 그룹 조회가 검색 컬럼명 `groupId`로 조회하지만 엔티티 그룹 속성은 `cacheGroup` → `root.get("groupId")`가 **속성 없음 예외**로 조회 실패 | 검색 컬럼명을 **엔티티 속성명 `cacheGroup`** 으로 변경 |
| 2 | 키 형식은 `groupId + ":" + name`인데 필터가 `startsWith(groupId)` → 그룹 `abc` 조회에 `abcd` 항목이 섞이고 이름이 `:y` 로 깨짐 | 접두 판정을 **구분자를 포함**하도록 변경(`encode(groupId) + ":"`) |
| 3 | 구분자 규칙이 없어 `getKey("a:b","c") == getKey("a","b:c")` → 그룹 간 **키 충돌** | 키 규칙을 `encode(groupId) + ":" + name`으로 정의하고, **그룹 식별자에만** `%`→`%25`, `:`→`%3A` 인코딩 적용 |

## 2. 확정된 계약

1. **키 형식** — `encode(groupId) + ":" + name`. 인코딩은 그룹 식별자에만 적용하며 퍼센트를 먼저 치환한다. 이름은 첫 구분자 이후 전체다.
2. **충돌 없음** — 서로 다른 그룹·이름 조합이 같은 키를 만들 수 없다(`a:b`/`c` → `a%3Ab:c`, `a`/`b:c` → `a:b:c`, `a%3Ab`/`c` → `a%253Ab:c`).
3. **그룹 태그** — DB `cache_group`에는 **원본 그룹 식별자**를 저장한다. 그룹 조회 필터와 `remove(groupId)` → `removeByGroup` 가 같은 태그 기준을 쓴다.
4. **그룹 조회 컬럼명** — 엔티티 속성명 `cacheGroup` 과 일치해야 한다.
5. **그룹 항목 판정** — 키 접두사는 구분자를 포함한다.
6. **경로 일관성** — `get`·`set`·`remove(groupId,name)` 이 같은 키 규칙을 쓴다.
7. **불변** — 공개 API 시그니처, 엔티티 매핑·컬럼명, DBML, 스키마, 운영 DDL, `now-cm-data-jpa` 공통 모듈, 호출자 모듈(`now-inter`)을 변경하지 않았다.

## 3. 단계별 커밋

| Stage | 커밋 | 내용 |
| --- | --- | --- |
| Stage 1 | `cc10a9e34` | 최소 테스트 인프라 구성, 특성화 테스트 9건으로 세 결함 재현 |
| Stage 2 | `33d0c7296` | D1~D4 계약 구현, 계약 테스트 11건으로 교체 |
| Stage 3 | `71c07a7b8` | 매뉴얼 §24·GLOSSARY 정합화, 회귀, Graphify 갱신 |
| Stage 4 | (이 커밋) | 최종 결과보고서, `aiworks/todos` 갱신 |

## 4. 검증 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-share:now-share-inter-default:test` | 0 | **8건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-persistence-jpa:test` | 0 | **3건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-inter-default:spotlessJavaCheck` | 0 | 통과 |
| `:now-share:now-share-inter-default:compileJava` | 0 | 통과 |
| `:now-share:now-share-persistence-jpa:compileJava` | 0 | 통과 |
| `:now-share:now-share-persistence-jpa:spotlessJavaCheck` | 1 (기존 실패) | **변경 전부터 있던** 4개 파일의 Palantir 포맷 위반(#171 유래). 이번 파일은 위반 목록에 없음 |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 0 | 40,560 nodes / 96,151 edges / 2,169 communities, HTML 0건 |

- **신규 실패 0.** 격리 인메모리 H2 단일 스키마로 검증했다.
- 운영 DDL, GenTest, 관리자 서버 테스트, 전체 스위트, `build` 작업, 원격 조작은 수행하지 않았다.

## 5. 변경 파일 (추적 15개)

프로덕션 소스 1개, 빌드 스크립트 2개, 테스트 2개(신규), 문서 10개.

- `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultSharePersistCacheInterService.java`
- `now-share/now-share-inter-default/build.gradle` (테스트 의존성)
- `now-share/now-share-inter-default/src/test/java/com/nowone/share/inter/impl/DefaultSharePersistCacheInterServiceTest.java` (신규)
- `now-share/now-share-persistence-jpa/build.gradle` (H2 테스트 의존성)
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareDbCacheGroupQueryTest.java` (신규)
- `docs/manual/persistence-jpa-guide.md` (§24 + 이력 1.11)
- `docs/specs/now-share/GLOSSARY.md` (2.7 PersistCache 키 계약)
- `aiworks/plans/2026_12/task_m100_174.md`, `aiworks/plans/2026_12/task_m100_174_impl.md`
- `aiworks/working/2026_12/task_m100_174_stage1.md` ~ `task_m100_174_stage4.md`
- `aiworks/report/2026_12/task_m100_174_report.md`, `aiworks/todos/2026_12/todo_20261204.md`

`.scratch/workflow/state/task_github_174.md`는 Git 무시 로컬 상태 파일이고, `graphify-out/` 산출물도 Git 무시이며 커밋하지 않았다.

## 6. 한계와 위험

1. **기존 저장 키** — 그룹 식별자에 `%` 또는 `:` 가 든 기존 키는 새 규칙으로 조회되지 않는다. PersistCache 항목은 세션 단위 HTTP 파라미터 캐시이며 정리 배치가 있어 마이그레이션 대상이 아니다.
2. **격리 DB 검증** — H2 단일 스키마에 한정된다. 운영 DB 방언·동시성·기존 데이터 상태는 보증하지 않는다.
3. **테스트 인프라 범위** — 수락 조건 5가 명시한 #175 선행 조건의 **최소분**만 구성했다. #175의 남은 항목(만료 TTL 회귀 테스트, 키 계약 테스트)은 #175에 그대로 남아 있다.
4. **기존 Spotless 위반** — `now-share-persistence-jpa`의 4개 파일(#171 유래)은 이번 범위 밖이라 손대지 않았다.
5. **호출 범위** — `getByGroup`의 저장소 내부 호출자는 현재 없다(실제 사용 경로는 `get`·`set`·`remove`). 공개 인터페이스 메서드이므로 계약은 고정했으나 실제 호출 경로에 대한 종단 간 검증은 없다.

## 7. 후속 항목(별도 승인 필요)

1. **#175** — `now-share-persistence-jpa`의 만료 TTL 회귀 테스트와 키 계약 테스트를 구성한다(테스트 타깃은 이번 작업에서 구성 완료).
2. `now-share-persistence-jpa`의 기존 Spotless 위반 4건을 포맷 정리한다.
3. `getByGroup`의 실제 호출 경로(예: 관리자 화면의 그룹 파라미터 일괄 조회)가 생기면 종단 간 시나리오 테스트를 추가한다.

## 8. 승인 요청

- **최종 결과 승인**을 요청한다.
- **통합(merge) → `local/devel`**, **`git push`**, **GitHub Issue #174 종료**는 각각 **별도 승인 대상**이며 현재 미수행 상태다.
