# 구현 계획서 — Task m100 / #69

| 항목 | 내용 |
|---|---|
| Task 번호 | #69 |
| 제목 | [SHARE] now-share 도메인 이벤트 리스너 완성 |
| 작성일 | 2026-10-21 |
| 작성자 | AI (작업지시자 승인 대기) |
| 수행 계획서 | `aiworks/plans/2026_10/task_m100_69.md` (승인 완료) |
| 작업 브랜치 | `local/task69` |
| 단계 수 | 6단계 (최소 3, 최대 6 범위 내) |

---

## 단계별 상세 계획

각 단계 완료 시:
1. 로컬에서 빌드/테스트로 자체 검증 (필요한 범위만)
2. 단계별 완료 보고서(`aiworks/working/2026_10/task_m100_69_stage{N}.md`) 작성
3. 작업지시자 승인 요청
4. 승인 후 해당 단계의 **소스 변경 + 단계 보고서**를 한 커밋으로 정리하여 `local/task69`에 커밋
5. 승인 후 다음 단계 진행

> ⚠️ AGENTS.md: "git commit은 반드시 승인 후에 수행한다." — 커밋 메시지/PR 본문은 각 단계 보고서 작성 후 작업지시자 승인 시 확정.

---

### Stage 1 — 사전 점검 및 영향 분석

| 항목 | 내용 |
|---|---|
| 산출물 | `aiworks/working/2026_10/task_m100_69_stage1.md` |
| 커밋 범위 | 보고서만 (소스 변경 없음) |
| 작업 내용 | 1. `shareGroupEventListener` 빈을 직접 참조하는 코드가 있는지 grep (영향 범위 확정)<br>2. `EventHistoryService` 타입의 빈이 실제로 자동주입 가능한지 확인 (`now-inter/common-impl`이 의존성 그래프에 있는지)<br>3. `stringSolidCache` 빈이 `CacheConfig`에 정의되어 있음을 재확인 (line 48–49, 이미 확인됨)<br>4. `ShareGroupService.updateChildrenPath()` 시그니처가 `CmTreeService.updateChildrenPath(ID, Integer)` 시그니처와 호환되는지 확인<br>5. 영향 파일 최종 목록 작성 |
| 완료 조건 | 영향 범위 / 의존성 / 빈 그래프 모두 점검 완료, 보고서 작성 |

### Stage 2 — `ShareConfigEventListener` `@Bean` 등록 (Issue 02)

| 항목 | 내용 |
|---|---|
| 산출물 | `aiworks/working/2026_10/task_m100_69_stage2.md` |
| 커밋 범위 | `ShareBeanConfig.java` (빈 추가) + 보고서 |
| 작업 내용 | 1. `now-admin-mvc-server/.../config/bean/ShareBeanConfig.java`에 `shareConfigEventListener(EventHistoryService eventHistoryService)` `@Bean` 메서드 추가<br>2. import 추가: `com.nowone.cm.event.EventHistoryService`, `com.nowone.share.service.event.ShareConfigEventListener`<br>3. (선택) 기존 javadoc이 이미 충분히 구체적인지 확인 (`"ShareConfig 입력/수정/삭제 이벤트를 수신하여 이력(EventHistory)을 기록한다."`)<br>4. 컴파일 검증: `./gradlew :now-mvc-server:now-admin-mvc-server:compileJava` |
| 완료 조건 | 빈이 Spring 컨텍스트에 등록되고, 컴파일 성공 |

### Stage 3 — `ShareGroupEventListener` `addEventHistory` 도입 (Issue 03)

| 항목 | 내용 |
|---|---|
| 산출물 | `aiworks/working/2026_10/task_m100_69_stage3.md` |
| 커밋 범위 | `ShareGroupEventListener.java` (5개 콜백 보강 + EventHistoryService 주입) + `ShareBeanConfig.java` (시그니처 확장) + 보고서 |
| 작업 내용 | 1. `ShareGroupEventListener` 생성자에 `EventHistoryService eventHistoryService` 두 번째 파라미터 추가<br>2. `protected void addEventHistory(ShareGroup.Event event)` 메서드 추가, 본문은 `eventHistoryService.add(event)` 위임<br>3. 5개 콜백(`onAdded`, `onEdited`, `onRemoved`, `onUseChanged`, `onPathChanged`) 모두에서 `addEventHistory(event)` 호출 추가<br>4. `ShareBeanConfig.shareGroupEventListener` 빈 시그니처를 `(ShareGroupService, EventHistoryService)`로 확장<br>5. 컴파일 검증 |
| 완료 조건 | 5개 콜백 모두 `addEventHistory(event)` 호출, 컴파일 성공 |

### Stage 4 — `removeCache` 재구현 및 `updateChildrenPath` 호출 (Issue 04)

| 항목 | 내용 |
|---|---|
| 산출물 | `aiworks/working/2026_10/task_m100_69_stage4.md` |
| 커밋 범위 | `ShareGroupEventListener.java` (removeCache 재구현 + updateChildrenPath 호출) + `ShareBeanConfig.java` (`@Qualifier("stringSolidCache")` 주입) + 보고서 |
| 작업 내용 | 1. `ShareGroupEventListener`에 `CmSolidCache<String> stringSolidCache` 필드/생성자 파라미터 추가<br>2. `removeCache(ShareGroup.DTO dto)` 재구현: 캐시 키 정책 결정 및 `stringSolidCache.remove(cacheKey)` 호출. `ShareModelCache` / `shareModelCacheService` 식별자 완전 제거<br>3. 캐시 키 정책 결정:<br>&nbsp;&nbsp;&nbsp;&nbsp;권장안: `ShareGroup:list:{compOid}` 형식 (HrGroupEventListener 패턴과 유사, `ShareGroupConst.CacheKey` 같은 상수 클래스에 키 prefix 정의)<br>&nbsp;&nbsp;&nbsp;&nbsp;대안: `groupType`별 분기 (HrGroupEventListener는 DEPT/VG 두 종류)<br>&nbsp;&nbsp;&nbsp;&nbsp;⇒ 작업지시자 결정 필요 시 Stage 4 시작 시점에 재확인<br>4. `onAdded`에서 `dto != null`일 때 `shareGroupService.updateChildrenPath(dto.getOid(), 0)` 호출 추가<br>5. `onPathChanged`에서 `dto != null`일 때 `shareGroupService.updateChildrenPath(dto.getOid(), 0)` 호출 추가<br>6. `ShareBeanConfig.shareGroupEventListener` 빈에 `@Qualifier("stringSolidCache") CmSolidCache<String>` 파라미터 추가<br>7. 클래스 javadoc에 캐시 키 정책 명시<br>8. 컴파일 검증 + `grep -r "ShareModelCache\|shareModelCacheService"` 0건 확인 |
| 완료 조건 | removeCache가 `CmSolidCache` 기반으로 동작, updateChildrenPath 호출, 레거시 식별자 완전 제거 |

### Stage 5 — 단위 테스트 작성

| 항목 | 내용 |
|---|---|
| 산출물 | `aiworks/working/2026_10/task_m100_69_stage5.md` |
| 커밋 범위 | `ShareGroupEventListenerTest.java` (신규) + 보고서 |
| 작업 내용 | 1. `now-share-service-default/src/test/java/com/nowone/share/service/event/ShareGroupEventListenerTest.java` 신규 작성<br>2. Mockito 기반, `HrGroupEventListenerTest` 패턴 참고<br>3. 테스트 케이스 (예시):<br>&nbsp;&nbsp;a. `onAdded` — `addEventHistory` + `updateChildrenPath` + `removeCache` 호출 검증<br>&nbsp;&nbsp;b. `onEdited` — `addEventHistory` + `removeCache` 호출 검증<br>&nbsp;&nbsp;c. `onRemoved` — `addEventHistory` + `removeCache` 호출 검증<br>&nbsp;&nbsp;d. `onUseChanged` — `addEventHistory` + `removeCache` 호출 검증<br>&nbsp;&nbsp;e. `onPathChanged` — `addEventHistory` + `removeCache` + `updateChildrenPath` 호출 검증<br>&nbsp;&nbsp;f. `removeCache` — dto == null이면 무시, 정상 케이스에서 캐시 키 검증<br>&nbsp;&nbsp;g. `removeCache` — 캐시 키 정책이 `ShareGroupConst.CacheKey.GROUP_LIST_PREFIX + compOid` 형식인지 검증<br>4. `./gradlew :now-share:now-share-service-default:test --tests ShareGroupEventListenerTest` 실행 |
| 완료 조건 | 모든 테스트 케이스 통과 |

### Stage 6 — 빌드/테스트 검증 및 최종 보고

| 항목 | 내용 |
|---|---|
| 산출물 | `aiworks/report/2026_10/task_m100_69_report.md` (최종 보고서) |
| 커밋 범위 | 최종 보고서 + todo 갱신 + 작업지시자가 지시한 squash 정리 |
| 작업 내용 | 1. `./gradlew :now-share:now-share-service-default:build` 전체 빌드/테스트<br>2. `./gradlew :now-mvc-server:now-admin-mvc-server:build` 전체 빌드<br>3. (필요 시) 영향 받는 다른 모듈 빌드<br>4. 최종 보고서 작성 (Issue 01~04 통합 결과 요약, 변경 파일 목록, 테스트 결과, Acceptance Criteria 충족 현황)<br>5. `aiworks/todos/2026_10/todo_20261021.md` 상태 갱신 (완료)<br>6. 작업지시자 승인 후, `local/devel` merge → `devel` push (릴리즈는 별도)<br>7. 작업지시자 요청 시 Squash 정리 |
| 완료 조건 | 빌드/테스트 모두 통과, 최종 보고서 승인, todo 갱신, merge/push 완료 |

---

## 단계 의존성

```
Stage 1 ─┬─▶ Stage 2 ─┐
         │              ├─▶ Stage 4 ─▶ Stage 5 ─▶ Stage 6
         └─▶ Stage 3 ──┘
```

- Stage 1: 사전 점검 (모든 단계의 기반)
- Stage 2: `ShareConfigEventListener` 빈 등록 (독립)
- Stage 3: `addEventHistory` 도입 (Stage 2와 독립 가능하나 같은 파일을 다루므로 순차 권장)
- Stage 4: `removeCache` + `updateChildrenPath` (Stage 3의 확장, 동일 파일의 `shareGroupEventListener` 빈 시그니처 변경)
- Stage 5: 테스트 (Stage 3~4에 의존)
- Stage 6: 최종 검증 및 merge

## 커밋 전략

각 Stage 커밋 메시지 컨벤션 (예시):
```
Stage 1: docs(share): #69 stage1 사전 점검 및 영향 분석 보고서
Stage 2: feat(share): #69 stage2 ShareConfigEventListener 빈 등록
Stage 3: feat(share): #69 stage3 ShareGroupEventListener addEventHistory 도입
Stage 4: feat(share): #69 stage4 ShareGroupEventListener removeCache 재구현 + updateChildrenPath
Stage 5: test(share): #69 stage5 ShareGroupEventListenerTest 신규 작성
Stage 6: docs(share): #69 stage6 최종 보고서 및 todo 갱신
```

> ⚠️ 작업지시자가 다른 메시지 컨벤션을 원할 경우 Stage별 승인 시점에 지정.

## 위험 요소 (구현 단계별)

| Stage | 위험 | 완화 |
|---|---|---|
| 2~4 | 빈 그래프 변경에 따른 다른 모듈 컴파일 실패 | 변경 후 영향 모듈(`now-admin-mvc-server`) 우선 빌드 검증 |
| 3 | `addEventHistory` 호출 누락 (5종 중 일부) | 작업 후 코드 재검토 + 테스트로 보강 |
| 4 | 캐시 키 정책 결정 | 작업지시자 결정 필요 시 Stage 4 시작 시점에 재확인 |
| 4 | `updateChildrenPath` 호출 시 dto가 null인 경우 NPE | `dto != null` 가드 명시적 추가 |
| 5 | Mockito strict mode에서 불필요 stubbing 에러 | `@MockitoExtension` + 필요한 stub만 작성 |

## 비고

- 작업 시간의 시작과 종료는 작업지시자가 결정한다.
- 피드백은 `aiworks/feedback/`에 기록.
- 작업지시자가 단계 건너뛰기 또는 통합을 지시할 경우 본 계획서를 갱신 후 진행한다.
