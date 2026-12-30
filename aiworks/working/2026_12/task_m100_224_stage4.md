# #224 Stage 4 검증보고서 — 가이드·최종 계약 대조

- GitHub `NowOne/now-msa` #224 / `m100` / `local/task224`, Full / HIGH.
- Worktree `D:/now_works/wt/task224/now-msa`, 시작 HEAD `afc54dc82`.
- 승인: 수행계획 v2 §4 Stage1~4 사전 일괄 승인, 구현계획 v1 및 S2 재개 승인.
- 검증 결과: 가이드 예시 컴파일·정적 보안 검토·Graphify0·HTML 부재 확인. 실제 Stage 커밋·승인 전이는 WSM·Git 이력으로 확인한다.

## 1. 변경·영향

- `docs/manual/security/jasypt.md`: 외부 raw32 키 공급·사본 반환·키 수명·Bean 이름/close·ENC 조립·포맷/오류·소거/로그 한계·재암호화·배포/롤백·운영 점검을 설명한다.
- `now-cm/now-cm-crypto-jasypt/src/main/java/com/nowone/cm/crypto/jaspyt/impl/JaspytStringEncryptor.java`: 클래스 Javadoc만 추가했다. 기존 runtime·생성자·타입·필드·메서드 본문은 불변이다.
- 이 보고서를 포함해 Stage 커밋은 지정3파일로 한정한다.

가이드의 Bean 예시는 외부에서 안전하게 공급한 StaticKey가 이미 있다는 전제다. 키 공급 구현이나 운영 배포를 완료했다고 주장하지 않는다. 운영 키·기존 암호문·평문을 가져오거나 출력하지 않았다.

## 2. 직접 검증·증거 재사용

| 검증 | 결과 | 증거 |
|---|---|---|
| Javadoc 대상 Java 한정 Palantir dry-run/적용 | exit0/0 | build/task224/evidence/stage4-format-dryrun.log, stage4-format-apply.log |
| 가이드 Java block2개 그대로 추출·컴파일 dry-run/실행 | exit0/0 | stage4-guide-dryrun.log, stage4-guide-run.log 및 guide-examples/ |
| 기존 클래스 runtime 불변 | 정적 비교 | HEAD 대비 Javadoc 제거 후 소스 본문 동일, diff가 클래스 설명 추가만 포함 |
| 신규 안전 계약·기존 테스트 | 유효 증거 재사용 | Stage3 모듈27/0/0/0, stage3-unit-xml/ |
| 공개 소비·실제 Boot | 유효 증거 재사용 | Stage3 독립 소비0·메타데이터·runtime4.0.0/5.0.0·Boot9/0/0/0·9시나리오 비노출 판정 |

가이드 예시는 문서 block 그대로 별도 JavaCompile에 전달했다. 태스크는 `--offline --console=plain -p build/task224/fixture -I <Worktree>/build/task224/guide-verify.init.gradle :boot:compileGuideExamples`이며 dry-run에서 이 단일 태스크만 확인했다. 외부 키 공급이 완성된 애플리케이션 실행이나 운영 재암호화 검증은 아니다.

Stage4는 문서/Javadoc뿐이므로 승인 구현계획 §5.4에 따라 관련 코드·입력·환경이 불변인 Stage2/3 테스트를 다시 실행하지 않았다. 새 가이드 Java 예시의 컴파일은 별도로 수행했다.

## 3. 독립 검토·한계

- oracle이 가이드·기존 Javadoc·새 어댑터·Boot 테스트를 승인 구현계획에 읽기 대조했다. 중·고위험 계약 위반·과장이 발견되지 않았다.
- Orchestrator가 파일 diff·예시 추출/컴파일·누적 XML·발행 메타데이터·버전·고정 진단 판정과 보고서를 대조했다. 리뷰 의견은 실행 성공을 대신하지 않는다.
- 선택 Skill: Hyper-Waterfall/Skill Router의 완료·승인 게이트, Java 규칙·검증계획의 증거 재사용 원칙을 적용했다.
- 새 경로는 AES/ARIA-GCM raw32·IV12·tag16만 지원한다. 키 공급·회전·버전 탐지·운영 전체 로그·String/제공자 전체 메모리 소거는 보장하지 않는다.

## 4. Graphify·완료 조건

- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` exit0, 00:28:10~00:31:15 KST。stage4-graphify.log 및 graph.json/GRAPH_REPORT.md·HTML 부재 확인. 노드44,211·엣지106,201. 기존 SQL17개 parser 부재·180개 syntax·236개 무심볼 경고는 유지된다. 코드 그래프 갱신이며 가이드 의미 전체 추출은 보장하지 않는다.
- 미실행: 전체 suite·DB/운영 키/외부 소비자 설정 변경·운영 재암호화·원격 발행·push/merge·Issue 종료.
- 다음 조건: Graphify0·HTML부재·지정3파일·정상 Stage4 커밋 확인 후 최종 보고/승인 대기로 이동한다. 최종 문서 커밋·통합은 선행하지 않는다.
