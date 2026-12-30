# Stage 3 검증 완료보고서 — #223 GCM 실패 버퍼·최종 검증

- github:NowOne/now-msa#223 · `m100` · `local/task223`.
- 수행·구현계획 v4 Stage 1~3 사전 일괄 승인에 따라 Stage 2 커밋 `ede0349f2cefcc74cad5a87e4bb9fe0ca1f9237e`와 지정71/71·종료0·범위를 확인한 뒤 진입했다.
- 현재 Stage 3 구현·검증·독립 리뷰 완료, Stage 커밋 준비다. 최종 결과 승인 상태는 아니다.

## 1. 범위·소유권

`now-cm/now-cm-crypto-bc` 기준 제품 `BouncyCastleCryptoService.doGCMBlockCipher`와 신규 `BouncyCastleGcmBufferCleanupTest`만 수정한다.

성공 반환이 성립하기 전의 출력은 메서드 소유로 보고 인증 실패·처리 실패·정리 실패에서 소거한다. 기존 키·IV 정리와 예외 경계를 유지하며 내부 finally까지 정상 완료한 뒤에만 반환 소유권을 이전한다. 성공 반환 배열은 소거하지 않는다.

테스트는 기존 protected 메서드를 테스트 하위 클래스에서 호출하고 스레드 한정 static mock으로 출력 참조를 관측한다. 실제 AES/ARIA 정상·태그 거부는 기존 GCM 계약도 함께 실행한다. 제품 API·암호 포맷·제공자 전역 등록·현재 기본값 변경은 없다.

## 2. 검증 계획·책임

작성자는 두 Java 파일만 담당하고 부모가 전체 diff·소유권·예외 경계를 대조한다. 모든 작성자가 대기 상태인 정착된 코드에서 두 파일 한정 Palantir 포맷 후 모듈 일반 테스트 전체와 컴파일·Spotless·JAR를 실행한다. 실제 XML에서 Stage 1/2 사례와 신규 회귀 포함 여부·수동 HTTP3건 제외를 확인한다.

대상 모듈에는 `*GenTest*` 파일이 없음을 확인했다. 정확한 작업 그래프를 dry-run으로 점검하며 루트 test/build·생성 테스트·실제 HTTP는 실행하지 않는다. Graphify는 HTML 없이 승인된 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행하고 결과를 따로 기록한다.

실행 증거는 `.scratch/verification/223/stage3/`에 분리 보존한다. 신규 실패·범위 밖 변경·미결 결정이 발생하면 Batch를 중단한다.

### 실행 결과

- 정착된 Java 코드에서 일반 테스트 **100/100 통과**, 실패·errors·skips 0, 결합 명령 종료0.
- `compileJava`, `compileTestJava`, `spotlessCheck`, `jar`, `test --rerun`을 같은 대상 모듈로 실행했다. 변경된 main/test 컴파일·Spotless·JAR·테스트가 실제 실행됐다. 사전 동일 작업 그래프 dry-run도 종료0이며 대상 외 테스트·생성·게시 태스크는 없었다.
- XML19개에서 앞선 Stage 1/2 사례 ID가 모두 포함되고 신규 소유권 회귀10개가 실행됐음을 확인했다. 검사 소스20클래스 중 수동 SSO 클래스1개(HTTP3메서드)만 제외됐고 다른 누락은 없다.
- 출력은 JVM instrumentation 경고와 기존 서명 계약의 공개 JDK/제공자/알고리즘 정보뿐이었다. 키·IV·원문·토큰 출력은 관측하지 않았다.
- `check-execution.txt`에 정확한 명령·시각·종료코드·HEAD를 남겼다. `xml/`, `xml-summary.txt`, `xml-sha256.txt`, `case-ids.txt`, `coverage-and-output.txt`, `jar-sha256.txt`로 사례·범위·산출물을 확인할 수 있다.
- Graphify는 초기 그래프가 없는 상태에서 승인된 갱신 명령을 실행해 **종료0**, graph.json·GRAPH_REPORT.md를 생성했다. HTML은 생성하지 않았다. 23:14:43~23:18:45 KST, 44,150노드·106,466간선·2,259커뮤니티이며 실행기록·로그·산출물 해시를 보존했다.
- Graphify 한계: SQL 파서 의존성 부재17파일, 구문 오류/부분 추출 가능180파일, 심벌 미추출236파일 경고가 있었다. 코드 그래프만 갱신됐으며 문서 의미 추출의 완료는 주장하지 않는다. 의존성 설치·전역 설정 변경은 하지 않았다. 이 경고는 Java 컴파일/테스트 실패가 아니지만 그래프 탐색의 완전성을 보장하지 않는다.
- 독립 읽기 전용 보안 리뷰에서 차단 이슈가 없었다. 부모가 실제 diff·테스트·증거를 대조해 기존 예외/reset 경계, null-safe 출력 정리, 성공 소유권 이전 및 mock의 직접 관측을 확인했다.
- XML의 파라미터 표시명은 메서드별로 중복되므로 같은 최종 실행의 Gradle 테스트 HTML도 보존했다. `cleanup-method-report.html`과 해시·`cleanup-method-ids.txt`의 고유10개 메서드+파라미터 ID로 실행 추적성을 보완했다. 테스트/제품 추가 변경 또는 불필요한 재실행은 없다.
- 누적 변경은 승인된26경로, 현재 로컬 Stage 커밋2개이며 재개90분·30파일·6커밋 예산 이내다. 이 보고서·두 Java 소스·TODO만 세 번째 로컬 Stage 커밋으로 묶는다. 최종 보고서는 별도 문서 커밋 승인 전까지 미커밋으로 유지한다.

## 3. Skill·승인

기존 Hyper-Waterfall·Skill Router(상태·HIGH 위험·승인), java-coding-standards(명시 타입·설명·제한 포맷), verification-planning(실제 관측 증거), Graphify(소스 변경 후 갱신)를 사용한다. Stage 3 검증·보고·커밋 후에도 최종 결과·최종 문서 커밋·merge/push·Issue 종료는 별도 명시적 승인 대상이다.
