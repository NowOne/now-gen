# #237 Stage 3 — 전송·키 캐시·불변 결과·민감 로그

- Issue #237 / V1.0.0(m2) / `local/task237` / BATCH 사전 승인 Stage 1~5.
- 이전 커밋: `16f50c57d1cd92f31c711408a4e5dbe2b1f6451c`.
- Java 17파일을 세 독립 lane으로 작성했고 모두 정착한 후 통합 검증했다.

## 변경·리뷰

- OIDC: 값 기반 issuer/client/알고리즘/JWKS/endpoint/callback/scope fingerprint로 키 캐시를 재사용·교체한다. 요청별 snapshot은 ThreadLocal에서 legacy/추가 검증 동안만 고정하고 finally에서 복원·제거한다.
- discovery·토큰·프로필·JWKS 제한 시간과 OAuth 공급자 options 오버로드, 콜백 슬래시 규칙, 코드 교환 재시도 부재.
- SnsUserInfo는 기존 4생성자/getter를 유지하며 JSON Map/List 깊은 불변 복사, null·DAG 허용, 순환·미지원 가변 객체·비문자열 키 거부.
- 전체 인증 URL·과거 응답 샘플·공급자 오류 원문 노출 제거.
- 원인 보존 세부 계약: sanitized cause에는 고정 단계·원래 예외 타입·stack만 자동 출력한다. 원본 Throwable은 private transient 필드로만 보존하며 일반 cause/suppressed 체인에 연결하지 않는다. 원문 예외 타입을 직접 getCause로 얻는 계약은 제공하지 않는다.
- Oracle이 위 snapshot·캐시·원인 출력·불변성·테스트를 읽기 검토해 차단급 문제 없음을 보고했다. 부모도 snapshot 호출/정리와 helper·Map 구현을 직접 확인했다.

## 실제 검증

로그 루트: `C:\Users\nowone\AppData\Local\Temp\opencode\sns-task237\stage3\`.

```powershell
.\gradlew.bat :now-cm:now-cm-sns:compileTestJava --offline --console=plain
.\gradlew.bat :now-cm:now-cm-sns:spotlessJavaApply --init-script 'C:\Users\nowone\AppData\Local\Temp\opencode\sns-task237\stage3\format-stage3.gradle' --offline --console=plain
.\gradlew.bat :now-cm:now-cm-sns:test :now-cm:now-cm-sns:spotlessCheck --offline --console=plain --rerun-tasks
```

모두 종료 코드 **0**. 포맷은 수정 17 Java 파일에만 한정했다. `combined-compile.log`, `combined-format.log`, `combined-final-gate.log`와 XML 7개를 보존했다.

| 테스트 | 건수 |
|---|---:|
| OidcTokenValidationTest | 22 |
| MicrosoftOidcInitializationTest | 25 |
| OauthProviderProfileTest | 45 |
| JwkCacheRotationTest | 17 |
| HttpTransportContractTest | 11 |
| SnsServiceFactoryAndCallbackTest | 8 |
| SnsUserInfoImmutabilityTest | 10 |
| **합계** | **138** |

failures/errors/skipped 모두 **0**. 부모가 XML 7개 합계와 최종 로그의 실제 test/spotless 성공을 확인했다. `git diff --check` 종료 코드 0. 기존 native-access/deprecation 경고는 남아 있다.

## Graphify·범위·다음 단계

- Stage 2 update는 종료 코드 0, 44,965노드/108,071간선. HTML 미생성, SQL parser/부분 파싱/문서 의미 미갱신 경고를 보존한다. Stage 3 source 작성과 시간상 겹쳐 최신 정착 코드 증거로 간주하지 않고 최종 정착 후 재갱신한다.
- Stage 4 사전 포맷 baseline에서는 admin의 범위 밖 CryptoConfig.java만 기존 위반이었다. 로그 `...\stage4\baseline-spotless.log` 종료 코드 1을 기준선으로 기록하고 해당 파일은 수정하지 않는다. 나머지 대상 8개 모듈은 통과했다.
- 실제 공급자 로그인·원격 저장소·운영 DB·브라우저 검증은 미실행이다.
- 단계 검증·리뷰 완료. 로컬 단계 커밋 성공 후 사전 승인으로 Stage 4 진행한다. 소스 생성 테스트·push·merge·Issue 조작은 하지 않았다.
