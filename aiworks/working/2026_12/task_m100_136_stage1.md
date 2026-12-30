# #136 Stage 1 — 서버 상태와 접근 정책

`m100` · `local/task136` · 구현계획서 v1 §1 · Stage 1~4 사전 일괄 승인.

관리자 MVC 아래 단일 허용 방의 참가·스냅샷·유지 신호·이탈 계약을 추가했다. 신뢰된 요청 컨텍스트의 기본 스키마를 정규화하고 다른 범위를 거부한다. 스냅샷 읽기는 상태를 변경하지 않으며, 만료 참가자 제거가 보이는 시점에 리비전이 전진하고 후속 물리 정리는 중복 증가시키지 않는다.

검증 명령: JDK 25 환경에서 `.\gradlew.bat '-Dorg.gradle.jvmargs=-Dfile.encoding=MS949 -Xmx2g' :now-mvc-server:now-admin-mvc-server:test --tests '*Ui25dMultiplayer*' -x :now-cm:now-cm-webui:minifyJS --offline`. 종료 0, `BUILD SUCCESSFUL`; XML 서비스 7건·MVC 3건, 실패·오류·스킵 0. 로그 `.scratch/ui25d/136/stage1-redirect-targeted-ms949.log`.

최초 JDK 미발견 및 접근 거부 단언 불일치에서 각각 중단하고 재개 승인을 받았다. 제품 보안 설정을 변경하지 않고, 비인증 `/mng/login`, 권한·CSRF `/error/denied`, 상태 미노출 및 거부된 변경 후 상태 불변을 실제 필터 경로로 검증했다. 전체 회귀·두 클라이언트 실측·Graphify는 Stage 4에서 수행한다.
