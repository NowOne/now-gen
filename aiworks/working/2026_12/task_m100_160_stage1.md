# #160 Stage 1 — 기준선 및 페이지 분기

- `m100` · `local/task160` · 기준 `f451f0885`.
- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build :now-cm:now-cm-data-jpa:build --dry-run`: 종료 0, 생성·서버·외부 연동 태스크 없음.
- 같은 명령의 실제 빌드: 종료 0, 작업 18개 실행. XML 기준 `now-cm-data` 46건 및 `now-cm-data-jpa` 40건 통과, 양쪽 실패·오류·건너뜀 0. 로그 `%LOCALAPPDATA%/Temp/opencode/task160-stage1-{dry,build}.log`.

| 진입점 | 정적 분기 | 다음 검증 |
|---|---|---|
| 로컬 `list` / `listWithPage` | `AbstractLocalDataAdapter`의 로컬 슬라이스와 응답 페이지 번호 | 동일 ID 5개에서 행과 메타데이터 대조 |
| JPA `list` | `needPage` 및 `isAll`에 따라 `Pageable` 또는 `Sort` 호출 | 저장소 호출 형식과 offset/limit 캡처 |
| JPA `listWithPage` | `toPageable`은 계산/명시 offset·limit을 우선 사용하고, 그렇지 않으면 `page - 1` 분기 가능. 응답 변환은 Spring 페이지 번호에 1을 더함 | `SearchParam` 공개 입력별 도달 분기와 `PageResult` 번호 확인 |

위 분기는 정적 관찰이다. 실제 DB 쿼리나 반환 행의 차이를 주장하지 않는다. 테스트 소스는 변경하지 않았다.
