# #207 Stage 3 — GraphQL 회귀 및 모듈 최종 검증

- `m2` · `local/task207` · Batch. Stage 변경 범위: `AbstractHttpDataCryptoServiceTest` 및 결과 문서.
- 임시 키와 모의 Servlet 요청을 사용해 기존 GraphQL AES-GCM 요청 본문을 복원하고, 암호화된 응답을 클라이언트의 원래 대칭키로 복호화하는 것을 확인했다. GraphQL 운영 코드는 변경하지 않았다. 앞 단계의 REST 계약 7건을 유지했다.

| 검증 | 종료·근거 |
|---|---|
| `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoServiceTest' --offline --console=plain` | `0`, 8건, 실패/오류/건너뜀 0건 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` | `0` |
| `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain` | `0`, `BUILD SUCCESSFUL in 12s`, 28개 태스크 중 3개 실행. 대상 모듈 전체 테스트가 실행됐고 JUnit XML에서 8건, 실패/오류/건너뜀 각 0건 확인. 로그 `task207-stage3-build.log`. |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | `0`, 그래프·보고서 갱신, HTML 없음. 기존 SQL·Groovy 추출 제한은 유지. 로그 `task207-stage3-graphify.log`. |

누적 diff는 고정 승인 기준 `71f46f1a`에서 확인했다. `local/devel`에는 다른 작업 변경이 생겼으므로 통합은 별도 승인 및 통합 상태 재검증이 필요하다.
