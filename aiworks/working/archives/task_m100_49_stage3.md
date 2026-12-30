# 단계 3 완료 보고서: AmResourceEventListener 정밀 무효화 구현

| 항목 | 내용 |
|---|---|
| 이슈 | #49 |
| 단계 | 3 |
| 완료일 | 2026-06-24 |

## 작업 내용

### 3.1 AmResourceEventListener 수정
- 생성자에 `AmPermHashService` 주입 추가
- `invalidateMenuCacheByResource(AmResource.DTO dto)` 메서드 추가:
  - `permHashOid`가 비어있으면 공개 메뉴로 간주 → 전체 삭제 fallback
  - `amPermHashService.listPerms(permHashOid)`로 퍼미션 목록 조회
  - `invalidateMenuListCacheByPermOids`로 정밀 무효화
  - 예외 발생 시 `invalidateMenuListCache()`로 fallback

### 3.2 이벤트 핸들러 변경
- `onAdded`, `onEdited`, `onRemoved`: 정밀 무효화 호출
- `onPathChanged`, `onUseChanged`: 정밀 무효화 시도 후 fallback (구조 변경은 영향 범위가 넓음)

## 검증 결과
- `./gradlew :now-am:now-am-service-default:compileJava` BUILD SUCCESSFUL

## 변경 파일
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmResourceEventListener.java`
