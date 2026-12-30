# #206 Stage 4 — 공개 계약 설명 및 최종 범위 검증

- `m2` · `local/task206` · 수행·구현계획서 v3에 따른 Stage 4. `WebScriptCrypto` 및 공통 HTTP 계약의 주석과 `docs/manual/architecture.md`만 수정했다. 필드 암호화 선택 정책과 시간 검사의 한계, 버퍼 소유권, 요청·응답 정리 범위를 설명한다. 런타임 동작은 바꾸지 않았다.

## 검증

```powershell
./gradlew.bat --offline --console=plain :now-cm:now-cm-web:build :now-cm:now-cm-webmvc:build :now-cm:now-cm-webmvc-boot:build
```

- 종료 0 (`BUILD SUCCESSFUL in 26s`, `task206-stage4-final-build.log`). 세 모듈 모두 테스트 재실행: `now-cm-web` 7건, `now-cm-webmvc` 3건, `now-cm-webmvc-boot` 4건. 합계 14건, 실패·오류·건너뜀 0. XML은 각 모듈의 `build/test-results/test`에 있다. Spotless 검사 성공(변경되지 않은 두 모듈 검사는 `UP-TO-DATE`).
- `jar tf` 종료 0: `now-cm-web`, `now-cm-webmvc-boot` 바이너리 JAR 각각에서 두 종류의 한·영 메시지 파일 4개 확인. `git diff --check` 종료 0.
- `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` 종료 0(`task206-stage4-graphify.log`), HTML 미생성. 일부 SQL/Gradle 파일 추출 경고는 있었으나 코드 그래프 업데이트는 완료했다. 출력은 Git 무시 경로에만 있다.
- 운영 키, 사용자 데이터, 외부 서비스나 공유 DB를 사용하지 않았다. 실제 브라우저·통합 관리자 서버·배포 정책은 미검증이다.

## 승인 게이트

누적 작업 파일 32개로 당시 상한 30개를 넘어 중단했고, 이후 사용자가 파일 상한 35개와 재개를 승인했다. Stage 4 재개 시 검증 대상 소스·설정이 바뀌지 않았음을 확인했다. 표준 검토에서 신규 차단 항목은 없었다. 명세 검토가 지적한 공용 PKI 메서드의 하위 공급자 예외 처리와 잘못된 형식의 과거 관용 처리 차이는 외부 소비자 호환성 참고사항으로 추적한다. 저장소에서 공용 `decryptPKI` 직접 호출은 찾지 못했으며, 이전 코드도 Base64 변환을 예외 래퍼 밖에서 수행했다.
