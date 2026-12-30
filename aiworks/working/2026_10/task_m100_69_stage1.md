# Stage 1 — 사전 점검 및 영향 분석 보고서

| 항목 | 내용 |
|---|---|
| Task 번호 | #69 |
| Stage | 1 / 6 |
| 제목 | 사전 점검 및 영향 분석 |
| 작성일 | 2026-10-21 |
| 작업 브랜치 | `local/task69` |
| 산출물 | 본 문서 (`aiworks/working/2026_10/task_m100_69_stage1.md`) |

---

## 1. 점검 결과 요약

| # | 점검 항목 | 결과 | 비고 |
|---|---|---|---|
| 1 | `shareGroupEventListener` 빈 직접 참조 여부 | ✅ 안전 | `ShareBeanConfig.java`의 빈 정의만 존재. 다른 빈/코드가 직접 주입하지 않음 |
| 2 | `EventHistoryService` 빈 자동 주입 가능성 | ✅ 가능 | `DefaultEventHistoryService` (`@Service("defaultEventHistoryService")`, `now-inter/common-impl`) 1개 존재. `AbstractEventHistoryService` → `EventHistoryService` 구현 |
| 3 | `stringSolidCache` 빈 존재 | ✅ 존재 | `CacheConfig.java` line 48–49 (`@Bean("stringSolidCache") CmSolidCache<String>`) |
| 4 | `ShareGroupService.updateChildrenPath()` 시그니처 | ✅ 사용 가능 | `ShareGroupService extends CmTreeService<ShareGroup.DTO, String>` → `AbstractTreeService.updateChildrenPath(String parentOid, Integer depthOffset)` 상속 |
| 5 | `ShareConfig.Event` 타입 | ADD/EDIT/REMOVE 3종 | PATH_CHANGE/USE_YN_CHANGE 없음 |
| 6 | `ShareGroup.Event` 타입 | ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE 5종 | `CmConst.Event.*` 상수 사용 |

## 2. 의존성 그래프 (요약)

```
@Bean shareConfigEventListener(EventHistoryService)
  └─ EventHistoryService
       └─ DefaultEventHistoryService
            └─ ShareEventHistoryInterService
                 └─ DefaultShareEventHistoryInterService (now-share-inter-default)
                      └─ ShareHistoryService (now-share-service)

@Bean shareGroupEventListener(ShareGroupService, CmSolidCache<String>, EventHistoryService)
  ├─ ShareGroupService
  │    └─ DefaultShareGroupService extends AbstractTreeService implements ShareGroupService
  ├─ CmSolidCache<String>  (@Qualifier("stringSolidCache"))
  │    └─ CacheConfig.stringSolidCache() — line 48-49
  └─ EventHistoryService (위와 동일)
```

## 3. 영향 파일 목록 (확정)

| # | 파일 | 변경 종류 | 적용 Stage |
|---|---|---|---|
| 1 | `now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareGroupEventListener.java` | 수정 | 3, 4 |
| 2 | `now-share/now-share-service-default/src/test/java/com/nowone/share/service/event/ShareGroupEventListenerTest.java` | **신규** | 5 |
| 3 | `now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/constant/ShareConst.java` | 수정 (캐시 키 상수 추가, `SHARE_CACHE_NAME` 처리 결정) | 4 |
| 4 | `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/ShareBeanConfig.java` | 수정 (빈 추가/확장) | 2, 3, 4 |

> ⚠️ `ShareConfigEventListener.java`의 javadoc은 이미 충분히 구체화됨 (`"ShareConfig 입력/수정/삭제 이벤트를 수신하여 이력(EventHistory)을 기록한다."`). Stage 2에서 재확인만 하고 변경 불필요 시 생략.

## 4. 결정/확인 필요 사항 (Stage 4 진입 시)

| # | 결정 사항 | 제안 |
|---|---|---|
| 1 | `removeCache()`의 캐시 키 정책 | 옵션 A: `ShareGroup:list:{compOid}` 단일 키 / 옵션 B: `groupType`별 분기 (DEPT/VG) — HrConst 패턴 차용 |
| 2 | `ShareConst.SHARE_CACHE_NAME = "ShareModelCache"` 처리 | (a) 완전 제거 (b) 다른 이름으로 변경 (c) 그대로 유지 — Stage 4 진입 시 grep 결과 기반 결정 |
| 3 | `onAdded`의 `updateChildrenPath` 호출 중복 가능성 | `DefaultShareGroupService.add()`는 ADD 시 별도 `updateChildrenPath` 호출 없음 (line 47–61). 따라서 `onAdded`에서의 호출은 신규 동작이며 안전 |

## 5. 검증 (Stage 1 자체)

- [x] `grep -r "shareGroupEventListener"` → 정의 1건만
- [x] `grep -r "DefaultEventHistoryService"` → 1건 (`now-inter/common-impl`)
- [x] `grep -r "stringSolidCache"` → `CacheConfig` 정의 1건 + `HrBeanConfig` 사용 2건
- [x] `grep -r "ShareModelCache\|shareModelCacheService"` → `ShareConst.SHARE_CACHE_NAME` 1건 + `ShareGroupEventListener` 주석 1건 (제거 대상)
- [x] `ShareGroupService` 인터페이스 위치 확인 (`now-share-service` 모듈)
- [x] `AbstractTreeService.updateChildrenPath` 시그니처 확인

## 6. 다음 단계

Stage 2: `ShareConfigEventListener` `@Bean` 등록 (Issue 02)

## 7. 커밋 (예정 메시지)

```
docs(share): #69 stage1 사전 점검 및 영향 분석 보고서
```

(작업지시자 승인 후 커밋)