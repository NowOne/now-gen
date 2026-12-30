# #224 Stage 3 검증보고서 — 공개 소비·Boot 설정 로딩

- GitHub `NowOne/now-msa` #224 / `m100` / `local/task224`, Full / HIGH.
- Worktree `D:/now_works/wt/task224/now-msa`, 시작 HEAD `74c2572e31c43b8d6189d4d4e6d20d0fe206c88a`.
- 승인: 수행계획 v2 §4 Batch Stage1~4, 구현계획 v1 및 추가 S2.
- 검증 결과: 누적 모듈27건·Boot9건 성공, Graphify0·HTML 부재 확인. 실제 단계 커밋·자동 승인 전이는 WSM·Git 이력으로 확인한다.

## 1. 변경·검토 범위

- `now-cm/now-cm-crypto-jasypt/build.gradle`: Jasypt `implementation`을 `api`로 변경. 아래 Boot 파일 하나만 일반 test sourceSet에서 제외해 격리 fixture로 실행한다. 테스트를 생략해 성공으로 판단한 것이 아니다.
- `now-cm/now-cm-crypto-jasypt/src/test/java/com/nowone/cm/crypto/jaspyt/JaspytBootPropertyLoadingTest.java`: 실제 Starter 자동 발견·ENC 설정·Environment/ConfigurationProperties·명명 Bean·실패·로그 비노출9건.
- 격리 `build/task224/fixture/`에는 라이브러리만 의존하는 TypeConsumer와 Boot 테스트 구성을 작성했다. Git 무시 보조 산출물이며 Stage 커밋 대상이 아니다.
- 생산 BOM/버전·기존 어댑터 런타임·코어/BC 소스는 변경하지 않았다. Boot 구성 직접 import·자체 ENC 파서·외부 설정/운영 키·DB·서버는 사용하지 않았다.
- 작성 담당과 Orchestrator가 전체 소스·fixture·Gradle diff를 대조했다. 새 컨텍스트·키/서비스, 외부 설정 차단, lazy 설정 실제 조회, destroyMethod close, 고정 boolean 진단·출력 보호를 확인했다.

## 2. S2 중단·추가 승인·재개

최초 Boot 실행은 `compileTestJava`의 외부 의존성 캐시 부재로 exit1이었다. 테스트 본체는 실행되지 않았다. 기존 preflight가 runtime 구성만 해석해 compile 전이 의존성을 빠뜨린 검증 설계 누락이다.

- 미캐시: apiguardian-api1.1.2, spotbugs-annotations4.8.6, org.osgi.resource1.0.0.
- 즉시 중단 후 사용자에게 지정 캐시 준비1회·offline 재검증·기존 Batch 재개를 요청했고 “승인”을 받았다(2026-12-09 00:15:29 KST 확인).
- 같은 외부 검증 좌표의 JAVA_API 구성을 추가해 runtime과 함께 해석했다. 전용 resolve 태스크만 Maven Central에 온라인1회 접근했으며 compile/test/publish를 연결하지 않았다.
- 온라인 예외를 제거해 hard-offline guard 복원 후 두 구성의 offline 해석·Boot 검증이 성공했다. 생산 버전·Nexus·원격 발행·추가 예산은 변경하지 않았다.

## 3. 명령·직접 종료 코드·증거

모든 로그는 `build/task224/evidence/`에 정확 명령·시작/종료·직접 EXIT를 포함한다.

| 검증 | 종료 코드 | 로그 |
|---|---|---|
| Boot Java 파일 한정 Palantir dry-run/적용 | 0/0 | stage3-format-dryrun.log, stage3-format-apply.log |
| 기존/신규 모듈3클래스 누적27건 dry-run/실행 | 0/0 | stage3-unit-dryrun.log, stage3-unit-run.log |
| 지정3모듈 Task224 file 저장소 발행 dry-run/실행 | 0/0 | stage3-publish-dryrun.log, stage3-publish.log |
| 독립 compile:compileJava dry-run/실행 | 0/0 | stage3-consumer-dryrun.log, stage3-consumer-run.log |
| 최초 Boot dry-run/실행 | 0/1 | stage3-boot-dryrun.log, stage3-boot.log, 컴파일 의존성 부재 |
| S2 외부 compile/runtime 캐시 준비 dry-run/온라인1회 | 0/0 | s2-cache-dryrun.log, s2-cache-run.log |
| guard 복원 후 offline preflight dry-run/실행 | 0/0 | s2-offline-dryrun.log, s2-offline-run.log |
| S2 후 Boot dry-run/실행 | 0/0 | stage3-s2-boot-dryrun.log, stage3-s2-boot-run.log |
| 실제 runtime 좌표 조회 dry-run/실행 | 0/0 | stage3-runtime-dryrun.log, stage3-runtime-run.log |
| 고정 진단 판정 보존 보완 후 파일 한정 포맷/Boot 재실행 | 0/0 | stage3-final-format.log, stage3-final-boot.log |

정확 실행 범위는 승인된 구현계획 §5.2~5.3과 같다. 생성 테스트·전체 suite·Nexus 태스크가 없음을 dry-run으로 확인했다. 최종 포맷/Boot는 동일 태스크 그래프를 재사용했다.

### 독립 소비 및 메타데이터

- Starter/Jasypt 직접 의존성 없는 compile 프로젝트의 TypeConsumer.class 생성 확인.
- `stage3-jasypt-pom-default.xml`: Jasypt compile scope, SHA-256 `d25777107053c10dcd3bff20568c9bf4fcdd78caeacebae077f1a6c77ec89d55`.
- `stage3-jasypt-module.json`: apiElements/runtimeElements 양쪽 Jasypt 존재, SHA-256 `18e462857e54f08b887006940754af67013b21efbe2fdaa24d6f7183c5a7850c`.
- 실제 runtime은 Boot4.0.0(7개 아티팩트)·Spring7.0.1(6개)·Starter/핵심5.0.0(2개)다. 루트 BOM4.1 계열 결과로 대체하지 않았다. 소비자 실제 패치 버전까지 같다는 뜻은 아니다.

### 새 XML

- 모듈 XML3개는 `stage3-unit-xml/`, 총27/0/0/0.
- 최종 Boot XML은 `stage3-boot-xml/`, 9/0/0/0, SHA-256 `9c935867ef2e07b261d29fc2462f4789430730a572678f8880f2db9439d429a2`.
- 실제 Boot9건: Unicode/빈 평문 로딩, 누락 Bean, 잘못된 키, ciphertext/IV/tag 변조, raw HEX, 16바이트 IV 거부.
- 정상은 실제 평문·바인딩·Bean을 비교한다. 실패는 기본값이나 암호문으로 성공하지 않으며 누락 Bean 외에는 실제 CmException 경로임을 확인한다.

## 4. 비노출 검증·한계

각 테스트에서 메모리 출력과 cause/suppressed 그래프의 합성 키 원문/HEX/Base64·평문 표식 비노출을 assertion으로 검사했다. 로그 캡처가 비어 있지 않음도 확인했다. 출력 보고서를 껐다는 사실만으로 비노출을 주장하지 않는다.

TestReporter 판정은 Gradle XML이 보존하지 않아 고정 ASCII 시나리오/boolean만 별도 출력했다. XML/콘솔 스트림은 계속 비활성화했고 binary output에서 정규식에 맞는9행만 추출해 `stage3-ciphertext-findings.txt`에 보존했다. 캡처 원문·키·암호문·예외 원문은 추출하지 않았다.

모든9건에서 ciphertextInCapturedLogs=false, ciphertextInExceptionGraph=false였다. 이는 이 최소 컨텍스트·명시적 lookup·버전 조합의 관측이며 실제 운영 소비자의 Binder 실패 진단·Actuator·다른 로그 구성 전체를 보장하지 않는다.

## 5. Graphify·다음 단계

- Graphify: `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` exit0, 00:20:27~00:23:42 KST. stage3-graphify.log 및 graph.json/GRAPH_REPORT.md·HTML 부재를 직접 확인했다. 노드44,192·엣지106,175. 기존 SQL17개 parser 부재·180개 syntax·236개 무심볼 경고가 유지돼 완전 추출을 주장하지 않는다.
- Skill: Hyper-Waterfall/Skill Router의 승인·중단 처리, Java 규칙 및 검증계획의 독립 소비/실제 Starter seam을 적용했다.
- 미실행: 운영 키 공급·운영 재암호화·전체 suite·외부 발행·push/merge·Issue 변경.
- 다음 조건: Graphify0·HTML 부재·지정3파일(Gradle/Boot 테스트/이 보고서)·정상 Stage 커밋을 확인한 뒤 사전 일괄 승인으로 Stage4 가이드/Javadoc에 진입한다. 최종 보고·통합은 별도 승인 대상이다.
