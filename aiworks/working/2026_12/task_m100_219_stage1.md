# #219 Stage 1 결과 — JDK AES-GCM 매핑과 조기 지원 검사

- 마일스톤·브랜치: `m100`, `local/task219`, 기준 `3c66aa319556e65f7d74975ce93a1af0c6eba209`
- 근거: [수행계획서 v2](../../plans/2026_12/task_m100_219_v2.md) §3~6 및 [구현계획서 v2](../../plans/2026_12/task_m100_219_impl_v2.md) Stage 1. 승인된 Batch 범위 내 Stage 1만 수행했다. 현재 `STAGE_IMPLEMENTING`, Stage 1/4, 단계 승인 `PENDING`; 부모 검토와 로컬 커밋 전이므로 다음 단계는 진행하지 않았다.
- 적용 규칙: Hyper-Waterfall/WSM과 설치된 `java-coding-standards`. 아키텍처, 소스 생성 절차, 암호 런타임 가이드 및 도메인 지도를 확인했다. `now-cm/GLOSSARY.md`와 `now-inter/GLOSSARY.md`는 정규 위치에 없었다. 생성·DB 변경이 없는 기존 코어 기능이다.

## 변경

| 파일 | 내용 |
|---|---|
| `AbstractCryptoService.java` | `AES_GCM_NOPAD`를 JCA 표준 `AES/GCM/NoPadding`으로 매핑한다. 다른 매핑은 바꾸지 않았다. |
| `DefaultCryptoService.java` | 기본 JDK 암복호화 진입에서 AES-CBC 두 변형과 AES-GCM만 통과시킨다. 미지원 조합은 키·IV 초기화 및 JCA 공급자 선택 전에 오류로 반환한다. |
| `DefaultAesGcmContractTest.java` | 공개 AES-GCM 기지 벡터, 변조 태그 인증 실패 및 평문 미반환, 양방향 미지원 조합 조기 거부, AES-CBC 무패딩 기지값과 패딩 왕복을 검증한다. |

`AbstractBaseCryptoService`의 기존 12바이트 GCM IV 검사와 128비트 태그는 그대로다. BC·공급자 선택 방식·공개 시그니처·Stage 2의 공통 IV 정책은 수정하지 않았다. 이 중간 결과를 배포하거나 통합하지 않는다.

## 검증

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultAesGcmContractTest --dry-run
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.EnumTest --tests com.nowone.cm.crypto.PasswordHashTest --tests com.nowone.cm.crypto.DefaultAesGcmContractTest
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

| 확인 | 결과 |
|---|---|
| 코어 dry-run | 종료 0. 코어 `test`와 필수 컴파일·리소스·패키징만 포함했다. `GenTest`와 범위 밖 테스트는 없었다. |
| 코어 테스트 및 신규 XML 확인 | 각각 종료 0. `EnumTest` 1건, `PasswordHashTest` 3건, `DefaultAesGcmContractTest` 5건. 총 9건, 실패·오류·건너뜀 모두 0. |
| Palantir 2.100.0 `Main --palantir` | 변경된 Java 파일 3개 각각 종료 0, 포맷 출력과 작업 파일 일치. `spotlessApply` 미실행. |
| Graphify | 종료 0. `graph.json`·`GRAPH_REPORT.md` 갱신, `graph.html` 없음. 도구의 로컬 캐시·메타데이터도 `graphify-out/` 내부 Git 무시 경로에 남아 있다. SQL 파서 부재 및 일부 기존 파일 파싱 제한 경고가 있어 전체 저장소 의미 분석 결과로 해석하지 않는다. |
| `git diff --check`, HEAD·계획서 해시·변경 범위 확인 | 종료 0. 작업 전과 같은 HEAD 및 승인된 v2 계획 해시이며 Stage 1 범위 외 소스 변경은 없다. |

명령·로그·종료 코드·새 XML: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task219-stage1._oxf3tvz`.

미실행: BC/SDK Stage별 회귀, 전체 빌드, 생성 테스트, 커밋 및 원격 작업. 다음 항목은 부모의 Stage 1 범위·검증 증거 검토와 승인된 로컬 커밋이며, 이 보고서는 자동 전이나 Stage 2 착수를 승인하지 않는다.
