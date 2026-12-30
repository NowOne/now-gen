# Stage 3 완료보고서 — 문서 정합화, 회귀, Graphify 갱신 (#174)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #174 (상위 #165 JPA-10 후속), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task174` / `0b5bc775f` (Stage 2 커밋 `33d0c7296` 이후)
- **단계:** Stage 3 / 4 (문서 정합화 + 회귀 + Graphify)
- **실행일:** 2026-12-04
- **상태:** 완료.

## 1. 문서 변경

### 1.1 `docs/manual/persistence-jpa-guide.md`

`## 24. PersistCache 그룹·키 계약` 절을 추가하고 `## 문서 이력`에 1.11 행을 기재했다.

추가한 계약 항목:

1. 키 형식 `encode(groupId) + ":" + name`, 인코딩은 그룹 식별자에만(`%` → `%25`, `:` → `%3A`), 이름은 첫 구분자 이후 전체.
2. 그룹 식별자가 요청 파라미터에서 오므로 구분자를 포함할 수 있고, 인코딩으로 그룹 간 키 충돌이 없다.
3. 그룹 태그에는 **원본 그룹 식별자**를 저장하고, 그룹 조회 필터와 `removeByGroup` 이 같은 태그 기준을 쓴다.
4. 그룹 조회 검색 컬럼명은 엔티티 속성명 `cacheGroup` 이며, 다르면 조회가 성립하지 않는다.
5. 그룹 항목 판정 접두사는 구분자를 포함한다(없으면 `"abc"` 조회에 `"abcd"` 항목이 섞이고 이름이 깨진다).
6. `set`·`get`·`remove(groupId,name)` 이 같은 키 규칙을 사용한다.
7. 한계 — `%`·`:` 가 든 기존 저장 키는 새 규칙으로 조회되지 않으며, 세션 단위 임시 데이터이므로 마이그레이션 대상이 아니다.
8. 검증 — 서비스 단위 테스트와 격리 H2 통합 테스트로 고정한다.

### 1.2 `docs/specs/now-share/GLOSSARY.md`

2.7 ShareDbCache 절에 **PersistCache 키 계약** 항목(키 형식·인코딩·그룹 태그 기준·조회 컬럼명)을 추가했다.

## 2. 회귀 검증

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-share:now-share-inter-default:test` | 0 | **8건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-persistence-jpa:test` | 0 | **3건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-inter-default:spotlessJavaCheck` | 0 | 통과 |
| `:now-share:now-share-inter-default:compileJava` | 0 | 통과 |
| `:now-share:now-share-persistence-jpa:compileJava` | 0 | 통과 |

- Stage 2와 동일하게 **신규 실패 0**. `:now-share:now-share-persistence-jpa:spotlessJavaCheck` 의 실패는 Stage 1에서 기록한 **변경 전부터 있던 4개 파일**의 위반이며 이번 변경과 무관하다(이번에 만든·수정한 파일은 위반 목록에 없다).

## 3. Graphify 갱신

- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` → 종료 0, `graph.json`·`GRAPH_REPORT.md` 갱신(**40,560 nodes / 96,151 edges / 2,169 communities**).
- 재실행 시 "No code-graph topology changes detected"로 확인되어 변경이 안정적이다.
- 산출물은 Git 무시 로컬 `graphify-out/` 안에 있고, `git status`의 추적 변경은 문서 2건뿐이다.
- **HTML 산출물 0건.** Graphify 산출물은 커밋하지 않았다.
- 경고(기존 상태): `tree_sitter_sql` 미설치로 SQL 17개 파일 미반영, `build.gradle` 등 180개 파일 구문 경고, 236개 파일 무심볼.
- **파일 예산:** 이 작업의 추적·커밋 대상 파일은 12개로 상한 25 이내다.

## 4. 변경 파일

- `docs/manual/persistence-jpa-guide.md` (§24 절 + 이력 1.11 행)
- `docs/specs/now-share/GLOSSARY.md` (2.7 PersistCache 키 계약)

## 5. 위험·미해결 사항

- 문서 계약은 Hibernate/Spring Data 4.1.2 기준이며 다른 버전 소비자에 대한 검증은 포함하지 않는다.
- `now-share-persistence-jpa`의 기존 Spotless 위반 4건은 이번 범위 밖(별도 후속).

## 6. 다음 단계

**Stage 4 착수.** 최종 결과보고서를 작성하고 `aiworks/todos`를 갱신한 뒤 최종 승인을 요청한다.
