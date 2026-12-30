# #207 Stage 2 — REST 서버 암호 정책

- `m2` · `local/task207` · Batch. 승인 범위: 수행계획 v1 §4–5 및 v2 보완.
- 변경: `AbstractHttpDataCryptoService`와 동일 모듈의 계약 테스트. GraphQL 운영 코드·요청 필터·공용 암호 서비스·공개 API는 그대로다.

REST 복호화 경계에서 서버가 허용하는 ARIA-GCM과 AES-GCM만 사용한다. 선택값이 없거나 기존의 공백 판정에 해당하면 ARIA-GCM을 유지한다. 정책에 없는 값은 본문과 키 파라미터를 읽기 전에 입력값을 포함하지 않는 `CRYPTO_ERROR`로 종료한다. 기존 인증 태그 및 별도 MAC 검증은 유지한다.

| 실행 명령(`.\gradlew.bat` 기준) | 종료·근거 |
|---|---|
| `:now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoServiceTest' --offline --console=plain` | `0`, JUnit XML 테스트 7건, 실패/오류/건너뜀 각 0건. 기존 정상 계약 2건 유지, 기본값·허용 모드·정책 거부·GCM 인증·별도 MAC 계약 확인. |
| `:now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` | `0` |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | `0`, 그래프·보고서 갱신, HTML 없음. SQL·Groovy 추출 제한은 Stage 1과 동일. 로그: `task207-stage2-graphify.log`. |

운영 오류의 HTTP 상태나 실제 배포 소비자 동작은 검증하지 않았다. 정책 거부 검증은 가상의 미지원 이름만 사용했고 취약 동작 재현은 하지 않았다.
