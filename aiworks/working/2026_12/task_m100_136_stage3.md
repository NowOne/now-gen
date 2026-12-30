# #136 Stage 3 — 편집 충돌과 Quest 중복 방지

`m100` · `local/task136` · 작업지시자가 승인한 구현계획서 §3 상세 계약 적용. 허용 파일 및 예산 변경 없음.

편집은 같은 리비전의 두 요청 중 하나만 반영한다. 충돌 응답은 HTTP 409와 당시 최신 스냅샷을 반환하며 동일 재요청에는 그 결과를 재생한다. Quest의 진행·완료 전이와 명령 결과 기록을 원자적으로 처리한다. 접근 권한과 현재 참가를 재확인한 뒤에만 기록을 조회하고, 같은 ID에 다른 본문은 거부한다. 유지 신호는 업무 기록 한도를 소비하지 않는다.

JDK 25에서 `.\gradlew.bat '-Dorg.gradle.jvmargs=-Dfile.encoding=MS949 -Xmx2g' :now-mvc-server:now-admin-mvc-server:test --tests '*Ui25dMultiplayer*' -x :now-cm:now-cm-webui:minifyJS --offline` 종료 0. XML 21건(명령 10, MVC 4, 서비스 7), 실패·오류·스킵 0. 로그 `.scratch/ui25d/136/stage3-targeted-ms949.log`.

클라이언트 변경이 없어 이번 단계 Node 검증은 미실행. 실제 두 세션·전체 회귀·Graphify는 Stage 4에서 수행한다.
