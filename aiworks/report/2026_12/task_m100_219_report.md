# #219 최종 결과보고서 v1 — AES-GCM 기본 구현과 IV 계약 정비

- Issue: [GitHub #219](https://github.com/NowOne/now-msa/issues/219) · 마일스톤 `V1.0.0` (`m100`) · 브랜치 `local/task219`
- 상태: Batch Stage 1~4 검증·승인·로컬 커밋 완료. `FINAL_APPROVED`, 최종 결과와 아래 문서 6개의 로컬 커밋 승인 완료. 문서 커밋 실행 및 확인은 아직 남아 있다.
- 기준 커밋: `3c66aa319556e65f7d74975ce93a1af0c6eba209`. 마지막 Stage 커밋: `6fc2af97dae6fe6417f131ed3f93198b23b9da99`.

## 1. 결과

- 기본 JDK는 `AES/GCM/NoPadding`으로 AES-GCM을 처리하고, 지원되지 않는 블록 조합은 키·IV 초기화 및 제공자 선택 전에 거부한다. 기존 JDK AES-CBC와 12바이트 GCM IV·128비트 태그 경로를 검증했다.
- 신규 AES/ARIA GCM 쓰기는 명시적 12바이트 IV를 요구한다. 정적 키 문자열 쓰기만 작업별 새 12바이트 IV를 생성하여 사용하고, 정리 전 인코딩한 같은 값을 기존 `ciphertext:IV`로 저장한다. 정적 키 바이트 쓰기는 호출자가 제공하지 않은 IV를 등록 값으로 대체하지 않는다.
- 일반 GCM 읽기는 실제 IV를 요구하고 암묵적 키 유래 IV를 만들지 않는다. BC는 인증에 성공한 과거 16바이트 IV도 읽을 수 있다. 정적 키는 과거 문자열에 IV 필드가 생략되거나 바이트 읽기의 IV가 `null`인 경우에만 등록 IV를 사용한다. 빈 필드 및 인증 실패는 재시도하지 않는다. CBC와 기존 형식을 유지했다.
- [암호 런타임 검증 가이드](../../../docs/manual/security/crypto-verification.md)에 지원 범위, 레거시 예외 및 외부 호출자 전환 확인 전 배포 보류 조건을 기록했다. #216 관리자 BC ARIA-GCM과 SDK ARIA-CBC는 별도 계약이며, 이식용 16바이트 직렬화 재료는 실제 12바이트 GCM IV가 아니다.

## 2. Stage별 커밋 및 검증

| Stage | 커밋 | 증거 및 결과 |
|---|---|---|
| 1 | `a7df5fd2beb59709f59968f069c3f8d075199099` | [JDK 매핑·조기 거부](../../working/2026_12/task_m100_219_stage1.md) · 코어 9건 통과 |
| 2 | `9144e0497b115f87b0e6b0c305d391496d7a1fa9` | [공통 GCM 및 IV 출처](../../working/2026_12/task_m100_219_stage2.md) · 33건 통과 |
| 3 | `b8433847c8af67b4cc3627f9852091ce2c329e1f` | [정적 키 및 레거시 읽기](../../working/2026_12/task_m100_219_stage3.md) · 42건 통과 |
| 4 | `6fc2af97dae6fe6417f131ed3f93198b23b9da99` | [가이드와 최종 지정 회귀](../../working/2026_12/task_m100_219_stage4.md) · 최종 재실행 42건 통과 |

- 착수 전 기준선: 캐시된 Gradle 9.1.0 및 JDK 25.0.2, 지정 테스트 18건 통과. 증거: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task219-baseline.iEbuxB`.
- [Stage 4 보고서의 정확한 Gradle 명령](../../working/2026_12/task_m100_219_stage4.md#검증): 코어·BC·SDK의 동일 인수 dry-run 3회와 지정 테스트 본 실행 3회 모두 종료 코드 `0`. 최종 신규 XML 8개에서 코어 13건, BC 22건, SDK 7건, 합계 42건 통과, 실패·오류·건너뜀 각 0건. 이전 단계의 중복 실행 건수를 합산하지 않았다.
- Stage 4 명령·로그·종료 코드·XML: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task219-stage4.o1gwjkbf`.
- CBC 검증 범위: `StaticKey`를 사용한 직접 CBC 검증은 JDK `AES_CBC_NOPAD`였다. JDK `AES_CBC_PKCS5`, BC `AES_CBC_NOPAD`, SDK `ARIA_CBC_PKCS5`는 별도로 검증했다. **BC `ARIA_CBC_PKCS5`와 `StaticKey`의 조합은 별도로 실행하지 않았다.** 이 범위 확인을 위해 추가 테스트를 승인받거나 실행하지 않았다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`는 소스 변경이 있었던 Stage 1~3에서 각각 종료 코드 `0`이었다. 출력은 Git 무시 경로에만 남겼고 HTML은 생성하지 않았다. 문서만 바꾼 Stage 4에서는 재실행하지 않았다.
- 공개 벡터와 독립 합성 자료로 검증했다. 실제 자산·운영 배포·운영 환경의 상호 운용성, 전체 테스트 스위트, 데이터 마이그레이션은 검증하거나 실행하지 않았다.

## 3. Stage 3 중단 및 재개 이력

정적 검토에서 CBC 문자열 쓰기의 `DefaultStaticKeyCryptor#getWriteIvLength`가 `StaticKey#getIValue()`로 받은 배열을 길이 확인 후 지운다는 점을 확인했다. 기존 경로는 길이만 읽었으므로 외부 구현이 저장 IV를 직접 반환한다면 저장 버퍼가 지워질 수 있다는 반례로 [수행계획서 v2 §6](../../plans/2026_12/task_m100_219_v2.md#6-검증과-중단복구)에 따라 보류했다. 당시 정적 검토 `FAIL`과 지정 테스트 42건 `PASS`는 서로 다른 결과다.

`2026-12-07T18:59:19+09:00`의 명시적 재개 승인 `승인`으로 키와 IV **사본을 반환하는 구현**을 지원 계약으로 확정했다. `DefaultStaticKey.java` 60~66행, `InputStaticKey.java` 51~57행, `PropertyStaticKey.java` 68~74행은 모두 사본을 반환하며 관리자 구성은 `PropertyStaticKey`를 사용한다. 공개 인터페이스 Javadoc에 반환 배열 소유권이 명시되어 있지 않다는 주의는 남는다. 외부 구현이나 운영 상태를 단정하지 않는다. 재개 시 Java 3개를 저장된 Palantir 출력과 바이트 단위로 대조하고 이전 XML 8개 42건을 확인했다. 소스를 고치거나 Stage 3을 재실행하지 않고 같은 증거로 승인 범위의 커밋을 진행했다.

## 4. 예산 및 최종 승인 범위

Batch 예산 120분·30파일·6커밋 이내다. Stage 1~4의 고유 변경 경로는 15개이며, 아래 문서 6개를 포함해도 21개다. Stage 로컬 커밋은 4건 완료했으며 승인된 문서 커밋을 포함해도 6건 한도 이내다. 로컬 무시 경로인 WSM과 Graphify 출력은 커밋하지 않는다.

작업지시자의 `2026-12-07T19:12:15+09:00` 메시지 `현재 최종 결과와 문서 6개의 로컬 커밋 승인`으로 최종 결과 및 아래 정확히 6개 문서의 로컬 커밋만 승인됐다. 계획서 네 파일의 승인 해시는 그대로 유지했다.

1. [수행계획서 v1](../../plans/2026_12/task_m100_219.md)
2. [구현계획서 v1](../../plans/2026_12/task_m100_219_impl.md)
3. [수행계획서 v2](../../plans/2026_12/task_m100_219_v2.md)
4. [구현계획서 v2](../../plans/2026_12/task_m100_219_impl_v2.md)
5. `aiworks/report/2026_12/task_m100_219_report.md` (이 결과보고서 v1)
6. [2026-12-07 오늘 할 일](../../todos/2026_12/todo_20261207.md)

추가 테스트·소스 수정·통합·merge·push·Issue 종료는 이 승인에 포함하지 않는다. 통합은 문서 커밋 실행과 확인 후 별도로 승인받는다.
