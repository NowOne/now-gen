# #206 Stage 2 완료 — 한국어·영어 메시지 번들 정합성

- `m2` · `local/task206` · 수행·구현계획서 v3에 따른 Stage 2. `now-cm-webmvc-boot`를 기준 소유자로 주석에 명시했다. 동명 번들은 삭제하지 않고 로케일별 키 합집합을 일치시켰다.
- 등록 제목과 오류 인자 계약을 정렬하고 #205의 반복 문자 비노출 형식을 유지했다. 기존 basename·로더 배선, 기본 로케일 및 NCF 번들은 변경하지 않았다.

## 검증

```powershell
./gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc-boot:test --tests com.nowone.web.mvc.spring.config.WebMessageBundleContractTest :now-cm:now-cm-webmvc-boot:spotlessJavaCheck
```

- 종료 0. OpenCode 임시 디렉터리의 `task206-stage2-test-spotless.log`, XML `now-cm/now-cm-webmvc-boot/build/test-results/test/TEST-com.nowone.web.mvc.spring.config.WebMessageBundleContractTest.xml`: 4건, 실패·오류·건너뜀 0. 실제 빌드 클래스패스의 두 리소스 루트에서 언어별 키와 값이 일치하고, 순서를 뒤집어도 `MessageSource` 조회와 자리표시자 계약이 동일함을 확인했다.
- 별도 기존 키 비교에서 PowerShell의 Git 한글 출력 디코딩 때문에 비교가 종료 1이었다. 파일 변경 없이 UTF-8 바이트를 명시해 다시 비교해 종료 0과 양쪽 키 합집합 보존을 확인했다. 집중 Gradle 검증은 첫 실행에서 통과했다.
- 변경 Java Spotless 통과, 변경 경로 7개가 허용 범위 내이며 `git diff --check` 종료 0. 관리자 서버 기동·운영 로케일 배선은 검증하지 않았다.
