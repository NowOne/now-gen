# #209 최종 결과보고서 v1 — MVC 쿠키 계약

- [GitHub #209](https://github.com/NowOne/now-msa/issues/209) · `m2`(V1.0.0) · `local/task209`. 착수 기준 `9df99704d`.
- [수행계획서 v1](../../plans/2026_12/task_m2_209.md)과 [구현계획서 v1](../../plans/2026_12/task_m2_209_impl.md)에 따라 Stage 1~3을 완료했다. 최종 결과는 승인 대기다.

## 적용 결과

- `CmCookieService.addCookies`의 편의 오버로드 네 곳에서 생략한 `HttpOnly` 또는 `Secure`만 설정값을 상속한다. 호출자가 지정한 값은 `false`를 포함해 유지한다. `SameSite`, 경로, 도메인, 만료 및 삭제 계약은 변경하지 않았다.
- #206에서 수정한 `CmWebMvcRequest` 및 기존 테스트는 변경하지 않았다. 조회는 이름이 일치하는 값만 원래 순서로 반환하고, 쿠키가 없거나 일치하지 않으면 빈 결과임을 모의 요청에서 다시 검증했다.
- 저장소의 `addCookies` 호출부 검색과 브라우저 스크립트 대조에서 영향받는 소비자를 찾지 못했다. 로그인 화면의 `remember.me.js`는 서버의 쿠키 서비스와 별도로 쿠키를 읽고 쓴다. 쓰기 테스트는 모의 Servlet 경계의 `Cookie`와 테스트 어댑터가 만든 `Set-Cookie`를 검증하며 실제 컨테이너·브라우저 동작을 대신하지 않는다. 배포 환경 및 라이브러리 외부 소비자는 미검증이다. 평문 HTTP에서 `Secure` 상속에 따른 동작 차이는 배포 설정 검토 사항이다.

## 검증 및 승인

| 단계 | 검증 근거 | 승인 |
|---|---|---|
| [Stage 1](../../working/2026_12/task_m2_209_stage1.md) · `253d36d14` | 무변경 기준선 18건 및 신규 조회 3건, Spotless·Graphify | 사전 일괄 승인 |
| [Stage 2](../../working/2026_12/task_m2_209_stage2.md) · `3fd0d7e38` | 집중 테스트 15건, Spotless·Graphify, 변경 Java 두 파일의 EOL 일관성 | 사전 일괄 승인 |
| [Stage 3](../../working/2026_12/task_m2_209_stage3.md) · `f29ed85cd` | 누적 대상 모듈 33건, 실패·오류·건너뜀 0, dry-run·빌드·Spotless 종료 0. 같은 소스의 Graphify 성공 로그 재사용, HTML 없음 | 사전 일괄 승인 |

Hyper-Waterfall·Skill Router로 승인과 범위를 관리하고, `verification-planning` 및 `java-coding-standards`를 적용했다. 모든 Stage의 결과는 계획서 v1 §4–5 사전 승인에 따라 자동 승인됐으며 개별 Stage의 직접 승인은 없었다. 최종 결과 승인, 통합·push·이슈 종료는 별도다. 원본 브랜치나 원격은 변경하지 않았다.
