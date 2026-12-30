# Stage 5 — 단위 테스트 작성 보고서

| 항목 | 내용 |
|---|---|
| Task 번호 | #69 |
| Stage | 5 / 6 |
| 제목 | 단위 테스트 작성 |
| 작성일 | 2026-10-21 |
| 작업 브랜치 | `local/task69` |
| 산출물 | 본 문서 + `ShareGroupEventListenerTest.java` |

---

## 1. 변경 내용

### 신규 파일

```
now-share/now-share-service-default/src/test/java/com/nowone/share/service/event/ShareGroupEventListenerTest.java
```

Mockito 기반 단위 테스트, 16 케이스.

### 테스트 설계 결정

- `addEventHistory`는 `CmScopedHelper.ctx()` 등 request-scoped 컨텍스트가 필요하므로 테스트 클래스 내부에 `TestShareGroupEventListener`를 정의하여 `addEventHistory`를 no-op으로 오버라이드. 이는 캐시/콜백 단위 검증에 집중하기 위한 의도적 분리.
- 패턴: `HrGroupEventListenerTest` (now-hr) 참조

## 2. 테스트 케이스 목록 (16건)

| # | 테스트 이름 | 검증 내용 |
|---|---|---|
| 1 | `removeCache_shouldRemoveCacheForValidGroupTypeAndCompOid` | 정상 케이스: `SHARE_GROUP_LIST:DEPT:comp-1` 키로 `remove()` 호출 |
| 2 | `removeCache_shouldIgnoreNullDto` | dto == null → `remove()` 미호출 |
| 3 | `removeCache_shouldIgnoreNullCompOid` | compOid == null → `remove()` 미호출 |
| 4 | `removeCache_shouldIgnoreNullGroupType` | groupType == null → `remove()` 미호출 |
| 5 | `removeCache_shouldIgnoreEmptyGroupType` | groupType == "" → `remove()` 미호출 |
| 6 | `toCacheId_shouldReturnNullWhenCompOidIsNull` | helper 단위 검증 |
| 7 | `toCacheId_shouldReturnNullWhenGroupTypeIsNull` | helper 단위 검증 |
| 8 | `toCacheId_shouldReturnCacheIdWithExpectedFormat` | helper 형식 검증 (상수 prefix 사용) |
| 9 | `onAdded_shouldRemoveCacheAndUpdateChildrenPath` | ADD 콜백 → `remove()` + `updateChildrenPath()` |
| 10 | `onAdded_shouldIgnoreUpdateChildrenPathWhenDtoIsNull` | ADD, dto null → 두 호출 모두 skip |
| 11 | `onEdited_shouldRemoveCacheWithoutUpdatingChildrenPath` | EDIT 콜백 → `remove()` 만 (path 갱신 없음) |
| 12 | `onRemoved_shouldRemoveCacheWithoutUpdatingChildrenPath` | REMOVE 콜백 → `remove()` 만 |
| 13 | `onUseChanged_shouldRemoveCacheWithoutUpdatingChildrenPath` | USE_YN_CHANGE 콜백 → `remove()` 만 |
| 14 | `onPathChanged_shouldRemoveCacheAndUpdateChildrenPath` | PATH_CHANGE 콜백 → `remove()` + `updateChildrenPath()` |
| 15 | `onPathChanged_shouldIgnoreUpdateChildrenPathWhenDtoIsNull` | PATH_CHANGE, dto null → 두 호출 모두 skip |
| 16 | `on_shouldRouteAllFiveEventTypesToCorrespondingCallbacks` | `on()` 디스패치 검증: 5종 이벤트 모두 라우팅 + ADD/PATH_CHANGE에서만 `updateChildrenPath()` (총 2회) |

## 3. 검증 결과

| # | 검증 항목 | 결과 |
|---|---|---|
| 1 | `./gradlew :now-share:now-share-service-default:test --tests ShareGroupEventListenerTest` | ✅ BUILD SUCCESSFUL |
| 2 | 테스트 통과 | ✅ 16/16 통과 (`failures="0" errors="0"`) |
| 3 | Mockito strict mode 위반 (`InvalidUseOfMatchersException`) | ✅ 해결: 모든 matcher 호출에 대해 모든 인자를 matcher로 제공 |

## 4. Acceptance Criteria (Stage 5 범위)

- [x] `ShareGroupEventListenerTest` 신규 작성
- [x] 5가지 이벤트 타입 (ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE) 각각에 대한 검증
- [x] `removeCache` null-safety (dto/groupType/compOid) 검증
- [x] `updateChildrenPath` 호출 여부 검증 (ADD/PATH_CHANGE에서만 호출)
- [x] `on()` 디스패치 검증 (이벤트 타입 → 콜백 라우팅)

## 5. 다음 단계

Stage 6: 빌드/테스트 검증 및 최종 보고서

## 6. 커밋 (예정 메시지)

```
test(share): #69 stage5 ShareGroupEventListenerTest 신규 작성
```

(작업지시자 승인 후 커밋)