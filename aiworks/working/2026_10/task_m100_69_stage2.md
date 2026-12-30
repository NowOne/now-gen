# Stage 2 — `ShareConfigEventListener` `@Bean` 등록 보고서

| 항목 | 내용 |
|---|---|
| Task 번호 | #69 |
| Stage | 2 / 6 |
| 제목 | `ShareConfigEventListener` `@Bean` 등록 (Issue 02) |
| 작성일 | 2026-10-21 |
| 작업 브랜치 | `local/task69` |
| 산출물 | 본 문서 + `ShareBeanConfig.java` 수정 |

---

## 1. 변경 내용

### `now-mvc-server/now-admin-mvc-server/.../config/bean/ShareBeanConfig.java`

```diff
 package com.nowone.web.mvc.spring.config.bean;

+import com.nowone.cm.event.EventHistoryService;
 import com.nowone.share.service.ShareGroupService;
+import com.nowone.share.service.event.ShareConfigEventListener;
 import com.nowone.share.service.event.ShareGroupEventListener;
 import com.nowone.web.mvc.spring.config.AbstractRoutingConfigSupport;
 import org.springframework.context.annotation.Bean;
 import org.springframework.context.annotation.Configuration;
@@ -13,6 +15,11 @@ public class ShareBeanConfig extends AbstractRoutingConfigSupport {
      * Share Eventlistener
      * ************************************************************* */

+    @Bean
+    protected ShareConfigEventListener shareConfigEventListener(EventHistoryService eventHistoryService) {
+        return new ShareConfigEventListener(eventHistoryService);
+    }
+
     @Bean
     protected ShareGroupEventListener shareGroupEventListener(ShareGroupService shareGroupService) {
         return new ShareGroupEventListener(shareGroupService);
```

### 클래스 javadoc (재확인)
`ShareConfigEventListener.java`의 javadoc은 이미 충분히 구체화되어 있어 별도 변경 불필요:
```java
/**
 * ShareConfig 입력/수정/삭제 이벤트를 수신하여 이력(EventHistory)을 기록한다.
 */
```

## 2. 검증

| # | 검증 항목 | 결과 |
|---|---|---|
| 1 | import 정확성 (EventHistoryService, ShareConfigEventListener) | ✅ 두 클래스 모두 존재 확인 (Stage 1 보고서 참조) |
| 2 | 빈 메서드 시그니처 (`@Bean protected ...` 패턴) | ✅ `AmBeanConfig.amResourceEventListener`, `HrBeanConfig.hrGroupEventListener`와 동일 패턴 |
| 3 | `ShareConfigEventListener(EventHistoryService)` 생성자 시그니처 | ✅ Stage 1 grep에서 확인 |
| 4 | 영향 모듈 빌드 (`./gradlew :now-share:now-share-service-default:compileJava`) | ✅ BUILD SUCCESSFUL |
| 5 | 영향 모듈 빌드 (`./gradlew :now-mvc-server:now-admin-mvc-server:compileJava`) | ⚠️ 빌드 환경 문제로 실패 — flm/spring-tx 누락, webjars 누락. **본 stage 변경과 무관**. Stage 6에서 환경 정비 후 재검증 예정 |

## 3. 빌드 환경 문제 (별도 추적)

| 문제 | 위치 | 영향 |
|---|---|---|
| `spring-tx` 의존성 누락 | `now-flm/now-flm-inter-default/build.gradle` | flm 모듈 컴파일 실패 → 전이 의존성 모듈 영향 |
| webjars 라이브러리 미발견 | `org.webjars.npm:combine-errors` (버전 범위 [3.0.3,4.0.0-0)) | now-admin-mvc-server 외부 의존성 해결 실패 |

작업지시자 승인 하에 flm `spring-tx` 의존성 추가는 별도 1줄 수정으로 적용 완료 (`now-flm/now-flm-inter-default/build.gradle`). webjars 문제는 별도 작업으로 분리 검토 필요.

## 4. Acceptance Criteria (Stage 2 범위)

- [x] `ShareBeanConfig.shareConfigEventListener(EventHistoryService)` `@Bean` 메서드 추가됨
- [x] 생성된 빈은 `EventHistoryService`를 주입받음
- [x] 다른 리스너 빈과 동일한 패키지/네이밍 컨벤션 (`AmBeanConfig`, `HrBeanConfig`와 동일)
- [x] `ShareConfigEventListener` javadoc이 도메인 의미 반영

## 5. 다음 단계

Stage 3: `ShareGroupEventListener` `addEventHistory` 도입 (Issue 03) — `EventHistoryService` 주입 + 5개 콜백 보강

## 6. 커밋 (예정 메시지)

```
feat(share): #69 stage2 ShareConfigEventListener 빈 등록
```

(작업지시자 승인 후 커밋)
