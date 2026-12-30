# Stage 2 완료보고서 — PersistCache 그룹 조회·키 계약 구현 (#174)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #174 (상위 #165 JPA-10 후속), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task174` / `0b5bc775f` (Stage 1 커밋 `cc10a9e34` 이후)
- **단계:** Stage 2 / 4 (계약 구현 + 계약 테스트 교체)
- **실행일:** 2026-12-04
- **상태:** 완료.

## 1. 구현 내용

`now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultSharePersistCacheInterService.java`만 수정했다. 공개 API 시그니처는 그대로다.

- **D1 — 조회 컬럼명을 실제 매핑 속성으로.** `SearchParam` 컬럼명을 `groupId` → **`cacheGroup`**(`CACHE_GROUP_COLUMN` 상수)으로 바꿨다. 엔티티 `ShareDbCacheEntity`의 그룹 속성과 일치하므로 조회가 성립한다. 값은 **원본 그룹 식별자** 그대로(D4).
- **D2 — 접두 검사에 구분자 포함.** 그룹 항목 판정 접두를 `encode(groupId) + ":"` 로 바꿨다. `"abc"` 조회에 `"abcd"` 그룹의 `"abcd:y"` 가 섞이지 않고, 섞일 때 이름이 깨지던 문제(`":y"`)도 사라진다. 이름 추출은 접두 길이 기준이다.
- **D3 — 키 생성 규칙.** `getKey(groupId, name)` = `encode(groupId) + ":" + name`. `encodeGroupId`는 **그룹 식별자에만** 적용해 `%` → `%25`, `:` → `%3A` 로 치환한다(퍼센트를 먼저 치환). `name`은 가공하지 않으며 이름 추출은 첫 번째 구분자 이후 전체다.
- **D4 — 그룹 태그는 원본 값.** `set`은 `saveValue(key, value, 0L, groupId)`로 **인코딩하지 않은 원본 `groupId`** 를 태그로 저장한다. 그룹 조회 필터와 `remove(groupId)` → `removeByGroup` 가 이 같은 태그 기준을 쓴다.
- 키 접두 규칙은 `getKey`·`encodeGroupId` 한 곳에 모았다. `get`·`set`·`remove(groupId, name)` 이 모두 `getKey` 를 사용하므로 세 경로가 동일 규칙을 쓴다.

### 충돌 방지 근거

| 그룹 | 이름 | 키 | 결과 |
| --- | --- | --- | --- |
| `a` | `b:c` | `a:b:c` | — |
| `a:b` | `c` | `a%3Ab:c` | **`a:b:c` 와 다름** |
| `a%3Ab` | `c` | `a%253Ab:c` | **`a%3Ab:c` 와 다름** |

퍼센트를 먼저 치환하므로 `%3A` 를 입력한 그룹이 `:` 를 포함한 그룹과도 겹치지 않는다.

## 2. 검증 명령과 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-share:now-share-inter-default:test` | 0 | **8건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-persistence-jpa:test` | 0 | **3건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-inter-default:spotlessJavaCheck` | 0 | 통과 |
| `:now-share:now-share-inter-default:compileJava` | 0 | 통과 |
| `:now-share:now-share-persistence-jpa:compileJava` | 0 | 통과 |
| `:now-share:now-share-persistence-jpa:spotlessJavaCheck` | 1 (기존 실패) | Stage 1과 동일한 **변경 전부터 있던 4개 파일**의 위반. 이번에 만든·수정한 파일은 위반 목록에 없다 |

## 3. 계약 테스트로 교체한 항목

| Stage 1 특성화(현재 동작) | Stage 2 계약(승인된 동작) |
| --- | --- |
| 조회 컬럼명이 `groupId` | **`cacheGroup`** (값은 원본 그룹 식별자) |
| 그룹 `abc` 조회에 `abcd` 항목이 섞이고 이름이 `:y` 로 깸 | **섞이지 않음**(결과 1건) |
| `getKey("a:b","c") == getKey("a","b:c")` | **다름**(`a%3Ab:c` vs `a:b:c`) |
| — (신규) | `%3A` 입력 그룹과 `:` 포함 그룹도 **다름**(`a%253Ab:c`) |
| — (신규) | 이름에 `:` 가 있어도 **이름 전체** 반환(`b:c`) |
| `remove(groupId)` → `removeByGroup` | 유지(회귀 계약) |
| `remove(groupId,name)` → `removeByKey(getKey(...))` | 유지(회귀 계약) |
| `set` → `saveValue("g1:n1","v1",0L,"g1")` | 유지(회귀 계약) |
| 격리 DB: 존재하지 않는 속성 `groupId`로 조회 시 예외 | 격리 DB: `cacheGroup` 조회로 **해당 그룹 행만**, 접두가 비슷한 그룹은 섞이지 않음, 그룹 기준 삭제는 해당 그룹만 삭제 |

## 4. 변경 파일

- `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultSharePersistCacheInterService.java`
- `now-share/now-share-inter-default/src/test/java/com/nowone/share/inter/impl/DefaultSharePersistCacheInterServiceTest.java`
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareDbCacheGroupQueryTest.java`

## 5. 위험·미해결 사항

- **기존 저장 키:** 그룹 식별자에 `%` 또는 `:` 가 들어간 **기존 저장 키**는 새 규칙(인코딩된 키)로는 조회되지 않는다. PersistCache 항목은 세션 단위 HTTP 파라미터 캐시이며 정리 배치가 있어 마이그레이션 대상이 아니다(수행계획서 D7).
- **접두사만 다른 그룹:** DB 태그 필터가 정확하므로 접두사 유사 그룹은 DB 단계에서 이미 분리된다. 접두 검사는 **이중 안전장치**이며 키 형식이 바뀌는 경우에도 항목이 섞이지 않게 한다.
- 격리 DB 검증은 H2 단일 스키마에 한정된다.

## 6. 다음 단계

**Stage 3 착수.** 매뉴얼 §24와 `docs/specs/now-share/GLOSSARY.md`에 PersistCache 그룹·키 계약을 기록하고, 회귀를 확인하고, Git 무시 로컬 Graphify 산출물만 갱신한다.
