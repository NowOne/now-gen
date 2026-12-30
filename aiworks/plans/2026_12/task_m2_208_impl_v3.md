# #208 구현계획 v3 — 요청 래퍼 변경 제거

[변경계획 v3](task_m2_208_v3.md)의 대상 및 허용 범위만 적용한다. 현재 `local/devel`의 병합 후보를 커밋하지 않는다. #208 브랜치에서 기준 필터의 선언 길이 비교를 복원하고, 주석은 실제 동작만 설명하도록 수정한다.

모의 Servlet 경계 테스트는 원본 전달 여부를 객체 동일성으로 확인하며, 길이가 제한값과 같거나 미지정이면 `getInputStream()`이나 `getReader()`를 필터가 호출하지 않는지 검증한다. 선언 길이 초과일 때 기존 `400`과 응답 본문을 확인한다. `.gitattributes`·사용자 Git 설정은 변경하지 않고 작업된 두 Java 파일만 먼저 포맷한다.

`.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain`과 `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .`의 종료 코드 및 XML을 확인한다. 명시한 수락 조건·경로 밖 변경이 필요하거나 검증이 실패하면 변경을 커밋하지 않는다.
