# Stage 3 — `ShareGroupEventListener` `addEventHistory` 도입 보고서

| 항목 | 내용 |
|---|---|
| Task 번호 | #69 |
| Stage | 3 / 6 |
| 제목 | `ShareGroupEventListener` `addEventHistory` 도입 (Issue 03) |
| 작성일 | 2026-10-21 |
| 작업 브랜치 | `local/task69` |
| 산출물 | 본 문서 + `ShareGroupEventListener.java` + `ShareBeanConfig.java` |

---

## 1. 변경 내용

### `now-share/now-share-service-default/.../event/ShareGroupEventListener.java`

```diff
+import com.nowone.cm.event.EventHistoryService;
 import com.nowone.cm.event.abst.AbstractEventListener;
 import com.nowone.share.cmm.dto.ShareGroup;
 import com.nowone.share.service.ShareGroupService;
 import org.springframework.scheduling.annotation.Async;
 ...

 public class ShareGroupEventListener extends AbstractEventListener<ShareGroup.Event> {

     protected final ShareGroupService shareGroupService;

-    public ShareGroupEventListener(ShareGroupService shareGroupService) {
+    protected final EventHistoryService eventHistoryService;
+
+    public ShareGroupEventListener(
+            ShareGroupService shareGroupService, EventHistoryService eventHistoryService) {
         this.shareGroupService = shareGroupService;
+        this.eventHistoryService = eventHistoryService;
     }
     ...
+
+    /**
+     * event 기록
+     * @param event
+     */
+    protected void addEventHistory(ShareGroup.Event event) {
+        eventHistoryService.add(event);
+    }
```

### 5개 콜백 보강 (각 콜백에 `addEventHistory(event)` 호출 추가)

| 콜백 | 변경 |
|---|---|
| `onAdded` | `addEventHistory(event);` 추가 |
| `onEdited` | `addEventHistory(event);` 추가 |
| `onRemoved` | `addEventHistory(event);` 추가 |
| `onUseChanged` | `addEventHistory(event);` 추가 |
| `onPathChanged` | `addEventHistory(event);` 추가 |

### `now-mvc-server/now-admin-mvc-server/.../config/bean/ShareBeanConfig.java`

```diff
 @Bean
-protected ShareGroupEventListener shareGroupEventListener(ShareGroupService shareGroupService) {
-    return new ShareGroupEventListener(shareGroupService);
+protected ShareGroupEventListener shareGroupEventListener(
+        ShareGroupService shareGroupService, EventHistoryService eventHistoryService) {
+    return new ShareGroupEventListener(shareGroupService, eventHistoryService);
 }
```

## 2. 검증

| # | 검증 항목 | 결과 |
|---|---|---|
| 1 | import 정확성 (`EventHistoryService`) | ✅ |
| 2 | `addEventHistory(ShareGroup.Event event)` 메서드 추가 | ✅ (line 56–58) |
| 3 | `eventHistoryService.add(event)` 위임 | ✅ |
| 4 | 5개 콜백 모두 `addEventHistory(event)` 호출 | ✅ |
| 5 | 컴파일 검증 (`:now-share:now-share-service-default:compileJava`) | ✅ BUILD SUCCESSFUL |

## 3. Acceptance Criteria (Stage 3 범위)

- [x] `ShareGroupEventListener` 생성자가 `ShareGroupService`, `EventHistoryService` 두 의존성을 받음
- [x] `protected void addEventHistory(ShareGroup.Event event)` 추가됨, 본문은 `eventHistoryService.add(event)` 위임
- [x] `onAdded/onEdited/onRemoved/onUseChanged/onPathChanged` 5개 콜백 모두에서 `addEventHistory(event)` 호출
- [x] `ShareBeanConfig.shareGroupEventListener` 빈이 새 생성자 시그니처와 일치

## 4. Out of Scope (Stage 4에서 처리)

- `removeCache()` 내부의 `ShareModelCache` / `shareModelCacheService` 식별자 제거
- `removeCache()`를 `CmSolidCache<String>` 기반으로 재구현
- `onAdded`, `onPathChanged`의 `updateChildrenPath()` 호출 추가
- `ShareBeanConfig.shareGroupEventListener`의 `@Qualifier("stringSolidCache")` 추가

## 5. 다음 단계

Stage 4: `removeCache()` 재구현 + `updateChildrenPath()` 호출 (Issue 04) — 캐시 키 정책 결정 필요

## 6. 커밋 (예정 메시지)

```
feat(share): #69 stage3 ShareGroupEventListener addEventHistory 도입
```

(작업지시자 승인 후 커밋)