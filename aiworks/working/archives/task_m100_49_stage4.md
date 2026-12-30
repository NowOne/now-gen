# 단계 4 완료 보고서: AmPermHashEventListener 정밀 무효화 구현

| 항목 | 내용 |
|---|---|
| 이슈 | #49 |
| 단계 | 4 |
| 완료일 | 2026-06-24 |

## 작업 내용

### 4.1 AmPermHashEventListener 수정
- 생성자에 `AmPermHashService` 주입 추가
- `invalidateCacheByPermHash(AmPermHash.DTO dto)` 메서드 추가:
  - `amPermHashService.listPerms(hashOid)`로 퍼미션 목록 조회
  - `invalidateMenuListCacheByPermOids`로 정밀 무효화
  - 예외 발생 시 `invalidateMenuListCache()`로 fallback

### 4.2 이벤트 핸들러 변경
- `onAdded`: 퍼미션 해시 추가는 기존 리소스와 미연결 상태이므로 캐시 삭제 생략
- `onEdited`: 정밀 무효화 호출
- `onRemoved`: 정밀 무효화 호출

## 검증 결과
- `./gradlew :now-am:now-am-service-default:compileJava` BUILD SUCCESSFUL

## 변경 파일
- `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmPermHashEventListener.java`
