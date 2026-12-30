# #216 Stage 3 — 최종 지정 회귀와 비밀 취급 안내

| 항목 | 내용 |
|---|---|
| Issue | [GitHub #216](https://github.com/NowOne/now-msa/issues/216) · V1.0.0 (`m100`) |
| 작업 위치 | `local/task216` · Stage 2 기준 `9f52f571d4ac82f219db0df0dfc10e20d07c4f15` |
| 절차 | Full / Interactive · HIGH · Stage 3/3 |
| 승인 근거 | 직전 Stage 3 착수 승인 요청에 작업지시자 “승인” 회신 |
| 근거 문서 | [구현계획 v1](../../plans/2026_12/task_m100_216_impl.md), [Stage 1 보고](task_m100_216_stage1.md), [Stage 2 보고](task_m100_216_stage2.md) |
| 상태 | **최종 지정 회귀 통과 · Stage 3 결과 및 문서의 로컬 커밋 승인 확인** |

## 1. 변경 범위

[비밀 전달 및 가져오기 가이드](../../../docs/manual/security/client-secret.md)에 기존 전달 묶음의 민감도, SDK의 입력 우선순위와 실패 처리, 지원 범위, 오프라인 검증 명령을 기록했다. Stage 3은 문서와 지정 최종 검증만 대상으로 하며 Java·빌드 설정·운영 설정은 변경하지 않는다.

누적 소스 차이는 승인된 Stage 1·2 Java 네 경로에 한정된다. 통합 기준 `43cc863c3` 대비 `DefaultPortableKeyCryptor.encode` 메서드 본문, `SecretInitKeyService`, CT 발급·저장 조합 및 관리 서버 `CryptoConfig`에 변경이 없음을 정적으로 확인했다. 서버나 외부 수신자를 실행한 호환 검증은 아니다.

## 2. 최종 지정 검증

아래 명령은 각각 종료 `0`이다. 먼저 dry-run으로 GenTest·게시·대상 외 테스트 태스크가 없음을 확인했다. 두 실실행의 `test`는 `UP-TO-DATE` 또는 `FROM-CACHE`가 아니며 최신 XML을 확인했다.

```bash
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests 'com.nowone.cm.crypto.LegacyClientSecretInputTest' --dry-run
./gradlew --offline --console=plain :now-cm:now-cm-client:test --rerun --tests 'com.nowone.cm.client.ClientSecretImportTest' --dry-run
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests 'com.nowone.cm.crypto.LegacyClientSecretInputTest'
./gradlew --offline --console=plain :now-cm:now-cm-client:test --rerun --tests 'com.nowone.cm.client.ClientSecretImportTest'
```

| 대상 | 실행 결과 | JUnit XML |
|---|---|---|
| 휴대용 입력 경계 | 5개 통과 | `now-cm/now-cm-crypto-bc/build/test-results/test/TEST-com.nowone.cm.crypto.LegacyClientSecretInputTest.xml` |
| SDK 가져오기 | 7개 통과 | `now-cm/now-cm-client/build/test-results/test/TEST-com.nowone.cm.client.ClientSecretImportTest.xml` |
| 합계 | **12개 새로 실행·통과, 실패·오류·스킵 0개** | 두 XML의 표준 출력 없음. 표준 오류는 SLF4J NOP 안내뿐. |

승인 임시 디렉터리 `task216-stage3.1XZZi2z6/`에 dry-run·실행 로그를 보존했다. Hyper-Waterfall·Skill Router로 단계 범위를 유지하고 Verification Planning으로 실제 재실행과 정적 근거를 구분했다.

- 전체 테스트, 서버 빌드·기동, 외부 서비스·DB, 운영 로깅 백엔드 및 GCM–CBC 교차 연동은 검증하지 않았다. 모든 잘림 검출을 보장하지 않는다.
- 이번 단계에서 Java를 변경하지 않았으므로 Graphify 재갱신은 수행하지 않았다. Stage 2에서 생성한 그래프·보고서가 남아 있으며 HTML은 없다.

## 3. 다음 승인

2026-12-07 작업지시자가 Stage 3 결과와 안내 문서·단계 보고서의 로컬 커밋을 승인했다. 이 승인으로 최종 결과보고서 초안을 작성하되, 최종 승인·통합·원격 푸시·이슈 종료는 별도다.
