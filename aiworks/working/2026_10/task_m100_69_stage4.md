# Stage 4 — `removeCache()` 재구현 + `updateChildrenPath()` 호출 보고서

| 항목 | 내용 |
|---|---|
| Task 번호 | #69 |
| Stage | 4 / 6 |
| 제목 | `removeCache()` 재구현 및 `updateChildrenPath()` 호출 (Issue 04) |
| 작성일 | 2026-10-21 |
| 작업 브랜치 | `local/task69` |
| 산출물 | 본 문서 + `ShareGroupEventListener.java` + `ShareBeanConfig.java` + `ShareConst.java` |

---

## 1. 결정 사항 (작업지시자 승인)

| 결정 | 선택 |
|---|---|
| 캐시 키 정책 | **옵션 B (groupType별 분기)** |
| `ShareConst.SHARE_CACHE_NAME` 처리 | **상수 완전 제거** |

## 2. 변경 내용

### `now-share/now-share-cmm/.../constant/ShareConst.java`

```diff
 public class ShareConst {

-    public static final String SHARE_CACHE_NAME = "ShareModelCache";
-
     /**
      * Cache Key
      */
     public static class CacheKey {

     	public static final String COMMON_IP_PREFIX = "COMMON_IP:";
     	public static final String CONFIG_MAP_PREFIX = "SHARE_CONFIG_MAP:";
         public static final String SHARE_CODE_PREFIX = "SHARE_CODE:";
+
+        /**
+         * ShareGroup 목록 캐시 키 prefix. 캐시 키 형식:
+         * {@code SHARE_GROUP_LIST_PREFIX + groupType + ":" + compOid}
+         * groupType 또는 compOid 가 null 이면 캐시 무효화를 생략한다.
+         */
+        public static final String SHARE_GROUP_LIST_PREFIX = "SHARE_GROUP_LIST:";
     }
 }
```

### `now-share/now-share-service-default/.../event/ShareGroupEventListener.java`

```diff
+import com.nowone.cm.cache.CmSolidCache;
 import com.nowone.cm.event.EventHistoryService;
 import com.nowone.cm.event.abst.AbstractEventListener;
+import com.nowone.share.cmm.constant.ShareConst;
 import com.nowone.share.cmm.dto.ShareGroup;
 import com.nowone.share.service.ShareGroupService;
 ...

+/**
+ * ... (자세한 javadoc: 콜백별 후처리, 캐시 키 정책 명시)
+ */
 public class ShareGroupEventListener extends AbstractEventListener<ShareGroup.Event> {

     protected final ShareGroupService shareGroupService;
     protected final EventHistoryService eventHistoryService;
+    protected final CmSolidCache<String> stringSolidCache;

     public ShareGroupEventListener(
-            ShareGroupService shareGroupService, EventHistoryService eventHistoryService) {
+            ShareGroupService shareGroupService,
+            EventHistoryService eventHistoryService,
+            CmSolidCache<String> stringSolidCache) {
         this.shareGroupService = shareGroupService;
         this.eventHistoryService = eventHistoryService;
+        this.stringSolidCache = stringSolidCache;
     }
     ...
 }

 /**
- * dto를 이용해서 cache 삭제
+ * dto 를 이용하여 ShareGroup 목록 캐시를 무효화한다.
+ *
+ * <p>캐시 키 형식:
+ * {@link ShareConst.CacheKey#SHARE_GROUP_LIST_PREFIX} + {@code groupType} + {@code :} + {@code compOid}.
+ * {@code dto} 가 null 이거나 {@code groupType}/{@code compOid} 가 null 이면 안전하게 건너뛴다.
+ * </p>
+ *
+ * @param dto 변경된 ShareGroup DTO. null 가능.
  */
 protected void removeCache(ShareGroup.DTO dto) {

     if (dto == null) {
         return;
     }

-    String cacheOid = dto.getOid();
-    String cacheType = dto.getGroupType();
+    String cacheId = toCacheId(dto.getGroupType(), dto.getCompOid());
+    if (cacheId == null) {
+        return;
+    }
+
+    stringSolidCache.remove(cacheId);
+}

-    /*
-    ShareModelCache.DTO cacheDTO = shareModelCacheService.get(cacheOid, cacheType);
-    if(cacheDTO == null) { return; }
-    shareModelCacheService.remove(cacheDTO.getOid());
-    */
+/**
+ * groupType / compOid 로부터 캐시 키를 생성한다.
+ * groupType 또는 compOid 가 null 이면 null 을 반환하여 무효화를 생략한다.
+ */
+protected String toCacheId(String groupType, String compOid) {
+    if (compOid == null) {
+        return null;
+    }
+    if (groupType == null || groupType.isEmpty()) {
+        return null;
+    }
+    return ShareConst.CacheKey.SHARE_GROUP_LIST_PREFIX + groupType + ":" + compOid;
 }

 /**
  * path가 변경 되었을 경우
  */
 protected void onPathChanged(ShareGroup.Event event) {
-    // ShareGroup.DTO dto = event.getDto();
-    // changeChildrenPath(event);
+    ShareGroup.DTO dto = event.getDto();
+
+    removeCache(dto);
+
+    if (dto != null) {
+        shareGroupService.updateChildrenPath(dto.getOid(), 0);
+    }

     addEventHistory(event);
 }

 /**
  * 입력 후 처리
  */
 protected void onAdded(ShareGroup.Event event) {
-    // ShareGroup.DTO dto = event.getDto();
-    // removeCache(dto);
-    // changeChildrenPath(dto);
+    ShareGroup.DTO dto = event.getDto();
+
+    removeCache(dto);
+
+    if (dto != null) {
+        shareGroupService.updateChildrenPath(dto.getOid(), 0);
+    }

     addEventHistory(event);
 }
```

### `now-mvc-server/now-admin-mvc-server/.../config/bean/ShareBeanConfig.java`

```diff
+import com.nowone.cm.cache.CmSolidCache;
 import com.nowone.cm.event.EventHistoryService;
 import com.nowone.share.service.ShareGroupService;
 import com.nowone.share.service.event.ShareConfigEventListener;
 import com.nowone.share.service.event.ShareGroupEventListener;
 import com.nowone.web.mvc.spring.config.AbstractRoutingConfigSupport;
+import org.springframework.beans.factory.annotation.Qualifier;
 import org.springframework.context.annotation.Bean;
 ...

 @Bean
 protected ShareGroupEventListener shareGroupEventListener(
-        ShareGroupService shareGroupService, EventHistoryService eventHistoryService) {
-    return new ShareGroupEventListener(shareGroupService, eventHistoryService);
+        ShareGroupService shareGroupService,
+        EventHistoryService eventHistoryService,
+        @Qualifier("stringSolidCache") CmSolidCache<String> stringSolidCache) {
+    return new ShareGroupEventListener(shareGroupService, eventHistoryService, stringSolidCache);
 }
```

## 3. 검증

| # | 검증 항목 | 결과 |
|---|---|---|
| 1 | `ShareGroupEventListener`에 `CmSolidCache<String>` 주입 | ✅ |
| 2 | `removeCache()`에서 `ShareModelCache` / `shareModelCacheService` 식별자 완전 제거 | ✅ (grep main 코드 0건) |
| 3 | 캐시 키 정책 `SHARE_GROUP_LIST_PREFIX + groupType + ":" + compOid` 구현 | ✅ |
| 4 | `dto == null` 또는 `groupType/compOid == null`인 경우 안전하게 건너뜀 | ✅ |
| 5 | `onAdded`에서 `shareGroupService.updateChildrenPath(dto.getOid(), 0)` 호출 | ✅ |
| 6 | `onPathChanged`에서 `shareGroupService.updateChildrenPath(dto.getOid(), 0)` 호출 | ✅ |
| 7 | `ShareBeanConfig.shareGroupEventListener`가 `@Qualifier("stringSolidCache")`로 캐시 주입 | ✅ |
| 8 | 클래스 javadoc에 캐시 키 정책 명시 | ✅ |
| 9 | 컴파일 검증 (`:now-share:now-share-service-default:compileJava`) | ✅ BUILD SUCCESSFUL |
| 10 | 컴파일 검증 (`:now-share:now-share-cmm:compileJava`) | ✅ BUILD SUCCESSFUL |
| 11 | `grep -rn "ShareModelCache\|shareModelCacheService\|SHARE_CACHE_NAME" --include="*.java" --exclude-dir=build` | ✅ 1건 (`now-cm-gen/.../ShareModelCacheGenTest.java`, 코드 생성 테스트 - 별도 범위) |

## 4. Out of Scope (별도 추적)

- `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/share/mvc/ShareModelCacheGenTest.java`
  - 코드 생성 시스템(`now-cm-gen`)의 테스트. ShareModelCache 엔티티 코드를 생성하는 테스트.
  - `now-cm-gen/AGENTS.md`: "Never edit generated code manually: Re-run generator instead" — 별도 코드 생성기 갱신 필요.
  - 별도 이슈로 분리하여 추적 권장.

## 5. Acceptance Criteria (Stage 4 범위)

- [x] `removeCache()` 내부의 `ShareModelCache` / `shareModelCacheService` 식별자 코드에서 완전 제거 (main 코드)
- [x] `removeCache()`가 `CmSolidCache<String>.remove(cacheKey)` 호출
- [x] `cacheKey` 정책이 클래스 javadoc에 명시됨
- [x] `dto == null`인 경우 `updateChildrenPath` / `removeCache` 호출을 안전하게 건너뜀
- [x] `onAdded`에서 `dto != null`일 때 `shareGroupService.updateChildrenPath(dto.getOid(), 0)` 호출
- [x] `onPathChanged`에서 `dto != null`일 때 `shareGroupService.updateChildrenPath(dto.getOid(), 0)` 호출
- [x] `ShareBeanConfig.shareGroupEventListener` 시그니처가 `(ShareGroupService, EventHistoryService, CmSolidCache<String>)`로 확장
- [x] `@Qualifier("stringSolidCache")` 사용 (`CacheConfig` line 48–49와 일치)

## 6. 다음 단계

Stage 5: 단위 테스트 작성 (`ShareGroupEventListenerTest`)

## 7. 커밋 (예정 메시지)

```
feat(share): #69 stage4 ShareGroupEventListener removeCache 재구현 + updateChildrenPath
```

(작업지시자 승인 후 커밋)