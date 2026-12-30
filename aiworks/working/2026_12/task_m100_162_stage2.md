# #162 Stage 2 — EntityInfo 필드 스냅샷

- 비-null 입력 목록을 `List.copyOf`로 저장하고 같은 목록으로 필드명·컬럼명 인덱스와 복합키 여부를 계산한다. `getFieldList`의 읽기 전용 반환을 문서화했다. null 목록과 `FieldInfo` 객체 계약은 유지했다.
- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:test --tests com.nowone.cm.data.info.EntityInfoTest`: 수정 전 예상 단언 실패 1건(종료 1), 수정 후 종료 0 및 7건 통과, 실패·오류·건너뜀 0.
- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:spotlessCheck`와 `git diff --check`: 종료 0. 증거 `%LOCALAPPDATA%/Temp/opencode/task162-stage2-{red,green,spotless}.log` 및 대상 테스트 XML.
- 생성기는 실행하지 않았고 모듈 설정은 수정하지 않았다.
