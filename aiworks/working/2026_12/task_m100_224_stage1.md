# #224 Stage 1 검증보고서 v1 — 테스트 복구

- Issue: [GitHub NowOne/now-msa #224](https://github.com/NowOne/now-msa/issues/224), `V1.0.0 (m100)`, Full / HIGH.
- 브랜치/Worktree: `local/task224`, `D:/now_works/wt/task224/now-msa`.
- 기준 HEAD: `02610cd14a31403d9f2b553656447df205721707`.
- 승인 근거: 수행계획 v2의 Batch Stage1~4, 구현계획 v1·실행·Stage 커밋4건, 추가 S1의 테스트 의존성1줄·offline 재검증·재개 승인.
- 검증 결과: 타깃 테스트8건 성공, Graphify exit0 및 HTML 부재 확인. Stage1의 소스3개와 이 보고서를 같은 단계 커밋으로 보존한다. 실제 커밋/자동 승인 전이는 WSM과 Git 이력으로 확인한다.

## 1. 변경과 영향

| 파일 | 내용 |
|---|---|
| `now-cm/now-cm-crypto-jasypt/src/test/java/com/nowone/cm/crypto/jaspyt/JaspytStringEncryptorTest.java` | 출처 미입증 원본 자료·println 제거. 합성 Unicode/빈 값 왕복·불법 HEX·성공/예외 정리·assertion 대조군6건 |
| `now-cm/now-cm-crypto-jasypt/src/test/java/com/nowone/cm/crypto/jaspyt/JaspytLegacyCompatibilityTest.java` | 합성32바이트 키/16바이트 IV, 독립 JDK AES-CBC와 명시적 BC JCA ARIA-CBC 대조2건 |
| `now-cm/now-cm-crypto-jasypt/build.gradle` | S1에 따라 기존 버전 변수의 bcprov testImplementation1줄 추가 |

기존 JaspytStringEncryptor 런타임·생산 의존성·공개 interface·루트 버전·코어는 변경하지 않았다. Java var·원문 출력·reflection·전역 provider 등록이 없음을 직접 파일 읽기로 대조했다. 테스트 helper와 그 getter 사본은 테스트 종료 시 정리한다.

## 2. 기존 fixture 조사와 처리 근거

- fixture 값은 최초 `11344d836` 이후 이름 변경 `3f58ca4c4` 및 포맷 `c92ddf66f`를 거치며 유지됐다. `PKIC5→PKCS5`는 기존 CBC 패딩 매핑을 바꾼 근거가 아니다.
- 별도 변경 `685cf3eeb`(2026-10-12)은 SecretInitKeyService의 hashType 기본값을 SHA512에서 SHA256으로 바꿨다. `getDdd:99–111`은 이 해시로 CBC IV를 파생하며, 원본 테스트의 3인자 생성자는 기본 해시를 따른다.
- 따라서 원본 벡터의 **키 복원 IV 파생 전제가 현재 기본값과 달라졌음**을 정적 이력에서 확인했다. 원본 타깃의 현재 Windows 재실행도 decryptString의 pad block corrupted를 재현했다.
- 다만 과거 벡터 생성 절차·키 출처·정확한 생성 구성을 입증하는 자료는 없다. 변경 전 해시를 강제로 적용한 원본 자료의 복구 실험을 수행한 것은 아니므로 역사적 원인을 완전히 재현했다고 주장하지 않는다. 운영 암호문 전체의 장애로 일반화하지 않는다.
- 사용자에게 기존 개발·테스트 암호문 유지 요구가 없음을 확인했다. 승인된 구현계획 §2.1의 조건에 따라 출처 미입증 벡터를 제거하고 독립 합성 검증으로 대체했다. 실패를 숨기기 위해 기대 암호문만 새 출력으로 덮어쓰지 않았다.
- 유지하는 레거시 검증은 raw HEX ciphertext와 out-of-band CBC IV 계약이다. AES는 JDK JCA의 독립 기대값이며, ARIA는 BC JCA/lightweight API 경로 대조이지 서로 다른 암호 엔진의 검증이 아니다. CBC에 인증이 생겼다는 뜻도 아니다.

## 3. 실행 명령과 직접 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| 원본 타깃 baseline dry-run | exit0 | `build/task224/evidence/baseline-dryrun.log`, 생성 테스트 없음 |
| 원본 JaspytStringEncryptorTest --rerun-tasks | 알려진 기준선 exit1 | tests2/failure1/error0/skip0, 기존 decryptString만 실패. `baseline-test.log`, `baseline-test.xml` |
| Stage1 파일 한정 Palantir dry-run/적용 | exit0/0 | `stage1-format-dryrun.log`, `stage1-format.log`, Java2개로 한정 |
| S1 전 두 FQCN 타깃 dry-run/실행 | exit0/1 | `stage1-test-dryrun.log`, `stage1-test.log`. BC provider 테스트 컴파일 의존성 누락으로 즉시 중단, 테스트 본체 미실행 |
| S1 보완 후 같은 타깃 dry-run/실행 | exit0/0 | `stage1-s1-test-dryrun.log`, `stage1-s1-test.log`, 23:18:17~23:18:46 KST |

정상 검증 명령:

```powershell
./gradlew.bat --offline --console=plain -I build/task224/verify.init.gradle :now-cm:now-cm-crypto-jasypt:test --tests "com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest" --tests "com.nowone.cm.crypto.jaspyt.JaspytLegacyCompatibilityTest" --rerun-tasks
```

새 XML은 실행 시작 이후 mtime·클래스 집합·건수·실패/오류/건너뜀·출력 비노출을 대조해 `build/task224/evidence/stage1-s1-xml/`에 보존했다.

| 클래스 | tests/failures/errors/skipped | SHA-256 |
|---|---|---|
| JaspytStringEncryptorTest | 6/0/0/0 | `6477fdfc770b4c8d4a826f590cf4d87b306792c391a9ea51aee263b9f98a3bcd` |
| JaspytLegacyCompatibilityTest | 2/0/0/0 | `2ae619136cb15472b943cba3eb14b25eee3332177268264e8ee82aae7e20c7b9` |

잘못된 기대 원문에 대한 assertion 실패를 assertThrows 안에서 확인한 대조군이 포함된다. 전체 suite의 고의 실패를 성공으로 바꾸거나 원본 baseline XML을 새 결과로 쓰지 않았다.

## 4. 검토·미실행·다음 조건

- Skill: Hyper-Waterfall·Skill Router·java-coding-standards·TDD의 승인 seam/독립 기대값 설계 원칙, graphify 갱신 절차를 적용한다.
- 코드 검토: 작성 담당과 Orchestrator가 새 파일과 S1의 정확한1줄을 대조했다. 실패 뒤 임의 재시도하지 않고 S1 사용자 승인 후에만 보완했다.
- Graphify: 승인 명령 `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` exit0, 23:19:24~23:22:23 KST. `stage1-graphify.log` 및 Worktree의 graph.json/GRAPH_REPORT.md를 확인했고 graph.html은 없다. 다른 Worktree에서 반입하지 않았다.
- 그래프 한계: SQL parser 부재로 SQL17개가 제외됐고, 기존 Groovy 등180개 구문 오류·236개 무심볼 경고가 있었다. 코드 그래프44,071노드/106,200엣지를 생성했으나 이를 전체 코드/문서 의미의 완전 추출이라고 주장하지 않는다. 경고를 해결하려고 추가 패키지를 설치하지 않았다.
- 미실행: Stage2 신규 안전 어댑터·Stage3 소비/Boot 검증·운영 설정/키/DB 접근·전체 suite·외부 발행·push/merge·Issue 조작.
- 다음 조건: Graphify 성공·HTML 부재·허용 파일·diff/문서 검증과 Stage1의 지정4파일 커밋이 모두 확인된 뒤 사전 일괄 승인(수행계획 v2 §4 및 S1 추가 승인)을 근거로 Stage2에 진입한다. 최종 결과·통합·Issue 종료는 별도 승인 대상이다.
