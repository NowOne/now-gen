# #160 Stage 2 — 페이지 특성 테스트

- 로컬 `DefaultMapDataServiceTest`에 3개 테스트를 추가했다. 공개 `list`·`listWithPage`가 반환하는 실제 인메모리 행 및 메타데이터를 확인한다.
- JPA `JpaPageContractTest` 3개 테스트로 공개 진입점에서 전달한 `Sort`/`Pageable`, offset/size, 응답 페이지를 확인한다. 반환 행은 가짜 저장소 데이터다.
- 엔티티·ID 타입 충돌과 로컬 테스트 포맷 위반으로 각각 중단했고, 재승인 후 테스트 대역 타입과 한 파일의 포맷만 교정했다.
- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:test --rerun --tests com.nowone.cm.data.service.DefaultMapDataServiceTest :now-cm:now-cm-data-jpa:test --rerun --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageContractTest :now-cm:now-cm-data:spotlessCheck :now-cm:now-cm-data-jpa:spotlessCheck`: 종료 0. XML 로컬 31건·JPA 3건, 실패·오류·건너뜀 0. 로그 `%LOCALAPPDATA%/Temp/opencode/task160-stage2-local-{format,retry}.log`.
- 운영 소스·설정·공유 DB 변경 없음.
