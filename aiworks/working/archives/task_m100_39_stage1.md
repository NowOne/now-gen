# Stage 1 완료 보고서 - #39 now-hr 사용자 및 그룹 변경 이벤트 기록

## 1. 단계 정보

- **이슈**: #39
- **단계**: Stage 1
- **목표**: `HrGroupEventListener`에 이력 서비스 의존성 추가 및 `addEventHistory` 메서드 구현

## 2. 완료 내용

`HrGroupEventListener`에 사용자(`HrUser`) 변경 이벤트 기록과 동일한 패턴으로 그룹 이벤트 기록 기능의 기반을 구현하였습니다.

### 변경 사항

**파일**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`

1. **Import 추가**
   - `com.nowone.cm.context.CmRequestContext`
   - `com.nowone.cm.context.CmScopedHelper`
   - `com.nowone.cm.util.DateUtil`
   - `com.nowone.cm.util.json.JsonUtil`
   - `com.nowone.share.cmm.dto.ShareHistory`
   - `com.nowone.share.inter.ShareEventHistoryInterService`

2. **의존성(필드) 추가**
   - `protected final ShareEventHistoryInterService eventHistoryService;`

3. **생성자 수정**
   - `ShareEventHistoryInterService` 파라미터를 추가하여 생성자 주입이 가능하도록 수정.

4. **`addEventHistory` 메서드 구현**
   - `HrUserEventListener.addEventHistory`와 동일한 구조로 구현.
   - 이벤트의 `beforeDTO`와 `dto`를 JSON 직렬화하여 `ShareHistory.DTO`에 저장.
   - `targetVersion`은 `eventHistoryService.getNextTargetVersion()`을 통해 관리.
   - 이벤트 유형이 `ADD`인 경우 `before` 값은 `null`로 처리.

## 3. 참고

- 기존 `HrUserEventListener`의 이력 기록 로직을 그대로 참고하였습니다.
- LSP diagnostics 결과, `getEventType()`, `getDto()`, `builder()` 등에 대한 미인식 오류는 Lombok 설정 미지원으로 인한 가상 오류이며, 실제 컴파일 시에는 문제없는 것으로 확인됩니다.
