# 단계 2 완료 보고서: 정밀 무효화 헬퍼 서비스 구현

| 항목 | 내용 |
|---|---|
| 이슈 | #49 |
| 단계 | 2 |
| 완료일 | 2026-06-24 |

## 작업 내용

### 2.1 AmCacheInvalidationService 인터페이스 확장
- `invalidateMenuListCacheByPermOids(List<String> permOids)` 메서드 추가

### 2.2 DefaultAmCacheInvalidationService 구현
- `AmPermService` 의존성 주입 추가
- `invalidateMenuListCacheByPermOids` 구현:
  - `amPermService.listPermAll()`로 전체 사용자-퍼미션 맵 조회
  - 메모리에서 영향 사용자 역산 (O(n*m) 퍼미션 목록 스캔)
  - 영향 사용자가 전체의 50% 이상이면 전체 삭제로 fallback (성능 최적화)
  - 예외 발생 시 `invalidateMenuListCache()`로 fallback

## 검증 결과
- `./gradlew :now-am:now-am-service-default:compileJava` BUILD SUCCESSFUL

## 변경 파일
- `now-am/now-am-service/src/main/java/com/nowone/am/service/AmCacheInvalidationService.java`
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationService.java`
