# #224 Stage 2 검증보고서 v1 — GCM 안전 어댑터

- Issue: [GitHub NowOne/now-msa #224](https://github.com/NowOne/now-msa/issues/224), `V1.0.0 (m100)`, `local/task224`, Full / HIGH.
- Worktree: `D:/now_works/wt/task224/now-msa`, 시작 HEAD `9a7f2d9c5de5d1f092625b71f8850acb78ff1196`.
- 승인: 수행계획 v2 §4 Batch Stage1~4, 구현계획 v1의 interface·소스·검증·Stage 커밋 승인.
- 검증 결과: 신규19건 및 기존8건, 총27건 정상 통과. Graphify exit0·HTML 부재를 확인했다. 실제 커밋과 자동 승인 전이는 WSM·Git 이력으로 확인한다.

## 1. 변경 및 보안 계약

신규 파일은 다음2개뿐이다.

- `now-cm/now-cm-crypto-jasypt/src/main/java/com/nowone/cm/crypto/jaspyt/impl/AuthenticatedJaspytStringEncryptor.java`
- `now-cm/now-cm-crypto-jasypt/src/test/java/com/nowone/cm/crypto/jaspyt/AuthenticatedJaspytStringEncryptorTest.java`

기존 JaspytStringEncryptor 런타임·모듈/루트 빌드·코어/BC는 변경하지 않았다.

| 항목 | 구현 계약 |
|---|---|
| 소규모 interface | StringEncryptor, AutoCloseable. 생성자 CryptoService/StaticKey 하나, 모드·레거시 옵션 없음 |
| 키 | raw32바이트, AES-256-GCM/지원 서비스의 ARIA-256-GCM. 생성 시 알고리즘·키를 각각1회 읽어 private 스냅샷, 소유 사본 정리 |
| 암호 경로 | 기존 DefaultStaticKeyCryptor/HEX/기본 콜론 재사용. 코어가 쓰기마다 새12바이트 IV 생성, 태그16바이트 |
| 입력 검사 | ASCII HEX 정확두필드, ciphertext 최소태그길이·짝수, IV12바이트. 누락·raw HEX·16바이트 IV·공백·미지원 접두사/추가필드 거부 |
| 실패 | 코어 호출 전 형식 검사, 인증 실패 뒤 등록IV/다른키/CBC 재시도 없음. RuntimeException은 새 고정·무원인 CmException으로 정규화 |
| 수명 | synchronized encrypt/decrypt/close. 열린null은null, 닫힌null은거부, 빈 평문허용, 반복 close는 private 키만 소거 |
| 보장 한계 | 원본 키·공유 서비스 비소거. String·Starter 캐시·제공자 내부 모든 배열의 완전 소거는 보장하지 않음 |

Jasypt EncryptionOperationNotPossibleException은 Starter5.0의 암호문 포함 재포장 경로를 유발하므로 사용하지 않았다. Boot 상위 진단 전체의 암호문 비노출까지 보장한 것은 아니며 Stage3에서 실제 연결·오류 로그를 확인한다.

## 2. 정적 검토와 반영

- 작성 담당과 Orchestrator가 전체2파일을 읽고 검토했다. 명시 타입·한국어 설명·주입 이름·private 스냅샷·소거 경계·무폴백을 대조했다.
- oracle의 정적 보안 검토에서는 생산 클래스의 중/고위험 계약 불일치가 발견되지 않았다.
- 실행 전 테스트 mock의 예외 stub 재설정 오류를 별도 mock3개로 수정했다. 암호화 결과 소거 대조군의 초기값도 비제로로 바꿔 자명한 검증을 피했다. 정상 검증 실패 뒤 임의 수정을 한 것이 아니다.
- private 키는 reflection 없이 clear 코드 경로와 공개 close 동작으로 확인한다. 공개 파라미터/결과 및 반환 사본의 소거는 서비스 seam에서 런타임 검증했다.

## 3. 실행 검증

| 명령/범위 | 직접 결과 | 증거 |
|---|---|---|
| Java2개 절대경로 IDE hook의 Palantir dry-run/적용 | exit0/0 | `build/task224/evidence/stage2-format-dryrun.log`, `stage2-format.log` |
| 아래 누적3클래스 test dry-run/--rerun-tasks | exit0/0 | `stage2-test-dryrun.log`, `stage2-test.log`, 실제 실행23:39:55~23:40:21 KST |

```powershell
./gradlew.bat --offline --console=plain -I build/task224/verify.init.gradle :now-cm:now-cm-crypto-jasypt:test --tests "com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest" --tests "com.nowone.cm.crypto.jaspyt.JaspytLegacyCompatibilityTest" --tests "com.nowone.cm.crypto.jaspyt.AuthenticatedJaspytStringEncryptorTest" --rerun-tasks
```

실행 시작 이후의 새 XML3개를 클래스·mtime·건수·실패/오류/건너뜀으로 확인해 `build/task224/evidence/stage2-xml/`에 보존했다.

| 클래스 | tests/failures/errors/skipped | SHA-256 |
|---|---|---|
| JaspytStringEncryptorTest | 6/0/0/0 | `cd968557a5e9e5d5da0354b4d478de324ed419402ebd6c91c95b527583498b5f` |
| JaspytLegacyCompatibilityTest | 2/0/0/0 | `8124d29e7e4a7e3cc768b888b0827417468a2c75a6c56aec221be24427e40362` |
| AuthenticatedJaspytStringEncryptorTest | 19/0/0/0 | `7cd59a7117c979a37f1fc1529a487160a966d6f4520d6975bc52fa1b47304c46` |

신규19건에는 JDK AES/명시 BC ARIA JCA 양방향 대조, 새IV·새리더, Unicode/빈값/null, malformed 행렬·변조/잘못된키, 단일시도, 스냅샷/수명, 민감 예외자료 제거, Error 전파, 비정상null결과거부·소거가 포함된다. ARIA는 API 교차검증이며 서로 다른 암호 엔진이라고 주장하지 않는다.

## 4. Graphify·미실행·다음 조건

- Graphify: 승인된 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` exit0, 23:40:52~23:45:44 KST. `stage2-graphify.log` 및 graph.json/GRAPH_REPORT.md를 확인했다. 노드44,134·엣지106,460이며 HTML은 없다. SQL17개 의존성 부재·기존180개 syntax 오류·236개 무심볼 경고는 유지돼 완전 추출을 주장하지 않는다. 다른 Worktree 반입·추가 설치는 하지 않았다.
- 선택 Skill: Hyper-Waterfall·Skill Router·java-coding-standards·TDD의 public seam/독립 기대값 원칙·graphify. oracle은 실행 없는 보안 설계 대조를 담당했다.
- 미실행: 공개 소비 컴파일·발행 메타데이터·Boot4.0/Starter5.0 설정 로딩·운영 설정/키/DB·외부 발행·전체 suite·원격 작업.
- 다음 조건: Graphify 성공·HTML 부재·허용3파일(새Java2개+이보고서)·diff/문서·정상커밋을 확인한 뒤 기존 사전 일괄 승인으로 Stage3에 진입한다.
