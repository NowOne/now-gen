# 구현계획서 v3 — #206 Stage 1 공급자 교체 검증

[v1](task_m2_206_impl.md), [v2](task_m2_206_impl_v2.md), [수행계획서 v3](task_m2_206_v3.md)의 좁은 변경분이다. `DefaultCryptoService`의 테스트 복호화 경로는 AES-GCM 알고리즘을 지원하지 않고, 관리자 서버가 주입하는 `BouncyCastleCryptoService`는 직접 처리한다. 실제 테스트 통과 여부는 재검증 전까지 미확인이다.

1. `now-cm-web/build.gradle`에 기존 `:now-cm:now-cm-crypto-bc`의 테스트 전용 의존을 추가하고 `WebScriptCryptoContractTest`의 실제 공급자 픽스처만 교체한다. 정상과 만료의 기대 결과·입력 규약은 바꾸지 않는다.
2. v2와 동일한 집중 테스트·포맷 명령의 `--dry-run`으로 의존 작업에 생성·서버·게시가 없음을 확인하고, 안전한 경우 본 명령을 실행한다. 테스트 7건·실패/오류/건너뜀 0건과 Spotless 통과가 합격 조건이다.
3. 검증 실패 시 추가 수정·재실행·커밋 없이 `BLOCKED`로 기록한다. 성공하면 Stage 1 보고와 로컬 커밋 후 Stage 2~4는 기존 계획대로 진행한다. 최종 보고서는 기존 중단 보고서와 구분하여 `_report_v3.md`에 작성한다.
