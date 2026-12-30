# #207 구현계획서 v2 — Stage 1 정상 REST 테스트 제공 모듈

[구현계획서 v1](task_m2_207_impl.md)의 Stage·검증 기준을 그대로 유지한다. [수행계획서 v2](task_m2_207_v2.md)의 사용자 승인에 따라 Stage 1에서 `now-cm-webmvc`의 테스트 전용 클래스패스에 기존 `now-cm-crypto-bc`를 추가하고, 기존 ARIA-GCM과 AES-GCM 정상 왕복에는 저장소의 `BouncyCastleCryptoService`를 사용한다. 런타임 및 운영 빌드 의존성은 변경하지 않는다.

의존 변경 뒤 대상 테스트의 오프라인 dry-run에서 생성·서버 기동·게시 작업이 없는지 먼저 확인한다. 기존 테스트 및 Spotless 검증 명령은 동일하다. 해결하지 못한 실패나 승인 범위 이탈 시 커밋하지 않고 중단한다.
