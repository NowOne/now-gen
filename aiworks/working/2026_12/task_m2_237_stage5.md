# #237 Stage 5 — 일반회원 분류·실제 JPA 통합 및 최종 검증

## 1. 식별·승인

- GitHub NowOne/now-msa #237 / V1.0.0(m2) / `local/task237`.
- HIGH / Full / BATCH, 남은 Stage 5 사전 승인: 사용자 `일반` 정책 확인 후 수행계획 v3·구현계획 v2 질문에 `승인`.
- 기존 STAFF가 실제 HR 검증기와 불일치해 중단했으며, 승인 후 EXTERNAL로 최소 수리했다. 기존 Stage 1~4 커밋·승인은 보존했다.
- 구현 담당 Fixer, 설계 읽기 리뷰 Oracle, 최종 집중 실행 담당 Fixer, 문서·범위·증거 확인 및 커밋 책임 부모.
- Skill: 기존 Java·검증 계획 규칙과 domain-modeling. 일반 외부회원(EXTERNAL)을 계약직(CONTRACTOR)과 구분해 용어집·ADR에 기록했다.

## 2. 수정 범위

- UserDivisionType 끝에 EXTERNAL 추가, 기존 3개 값·순서·변환 API 유지.
- HrUserValidator에서 EXTERNAL/INIT 거부, 기존 SYSTEM 오류 키 유지. 일반회원 승인 대기·입사 정책을 새로 만들지 않았다.
- DefaultSnsInterService는 일반 신규 회원을 EXTERNAL/ACTIVE로 생성한다. 기존 로그인·식별키·명시 연결·create-only·트랜잭션 계약은 유지한다.
- 실제 HR 검증기 회귀 6건, 기존 SNS 도메인 13건 보완, 격리 JPA 통합 5건 추가.
- 운영 가이드·계획·용어집·ADR·TODO·보고를 갱신한다. HR build.gradle 변경은 불필요했다.
- DBML/DDL·데이터 변환·UI/번들·의존성 버전·CryptoConfig 변경 없음. 기존 HR 관리자 UI의 레거시 선택지는 후속 정합 과제다.

## 3. 집중 검증 근거

외부 증거 디렉터리: `C:\Users\nowone\AppData\Local\Temp\opencode\sns-task237\stage5\`.

| 결과 | 명령·증거 | 종료 |
|---|---|---|
| HR 6 + SNS 13, 실패/오류/skip 0 | `division-final.log`, `division-hr.xml`, `division-sns-domain.xml` | 0 |
| 실제 JPA 5, 실패/오류/skip 0 | `jpa-final.log`, `jpa-final.xml` | 0 |
| 6개 수정 Java만 Palantir·filtered Check | division/jpa-format 및 final 로그 | 0 |
| 생성/minify 미포함 dry-run | division/jpa-dryrun 로그 | 0 |

부모가 보존 XML 3개와 JPA 성공 로그·아래 실제 DB 증거를 직접 확인했다. 정확 전체 명령은 `execution-commands.txt`에 있다.

```powershell
.\gradlew.bat :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.validator.HrUserValidatorTest :now-inter:common-impl:test --tests com.nowone.common.service.impl.DefaultSnsInterServiceTest --offline --console=plain

.\gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.SnsSignupTransactionTest --offline --console=plain -x :now-cm:now-cm-webui:minifyJS -x :now-cm:now-cm-webui:minifyJsBase -x :now-cm:now-cm-webui:minifyJsLocales -x :now-cm:now-cm-webui:minifyJsInfos -x :now-cm:now-cm-webui:minifyJsUI
```

## 4. 실제 DB·롤백·경쟁

테스트는 최소 H2/JPA 컨텍스트에 실제 세 엔티티·Repository/Adapter·서비스·검증기·암호화를 조립한다. 운영 설정·전체 애플리케이션·컴포넌트 스캔은 사용하지 않는다. 대역은 캐시·부수 협력자로 제한했다.

| 시나리오 | 별도 연결 HR/Login/ALK 관측 |
|---|---|
| 신규 일반회원·이메일 암복호화·USER 역할 | 1/1/1, EXTERNAL/ACTIVE |
| 기존 타 소유자 사전 거부 | 2/2/2, 원래 소유자 보존 |
| 신규 HR/Login 실제 flush 후 late 충돌 | 최종 1/1/2, 신규 HR/Login 각각 0 |
| 실제 unique 경쟁 | 최종 2/2/3, 실제 null 조회 2회·승자 1·SQLState 23505 패자 1 |
| 동일 소유자 순차 멱등 | 1/1/1, 원래 OID 유지 |

동기화 proxy는 실제 조회 결과·메서드 반환을 위조하지 않고 원 메서드에 위임한다. 사전 거부만으로 롤백을 주장하지 않는다. Oracle의 분류 수리·JPA 하네스 읽기 리뷰 모두 차단급 문제 없음.

개발 진단 2건은 테스트에서만 수리했다: compileClasspath에 비노출인 Login 엔티티 직접 import를 공식 managed-type 문자열 API로 변경, EntityManager 후보 모호성을 이름+타입 조회로 변경. 초기 실패 로그/XML은 보존했으며 최종 gate는 종료 코드 0이다.

## 5. 최종 정착·승인 경계

최종 정착 회귀는 **210건 / XML 16개 / 8 Test 태스크 실제 실행**, 실패·오류·skip 0, 종료 코드 0이다. 수정 Java **47파일/12모듈** 전체 filtered 포맷도 통과했다(8모듈 실제 검사, 4모듈 동일 입력의 유효 up-to-date 재사용). 부모가 XML을 직접 합산하고 실행 로그를 확인했다. 테스트 실행은 1분52초이며 재실행 횟수를 고유 테스트 수에 중복 합산하지 않았다.

정확한 전체 명령·종료 코드와 태스크 목록은 외부 `sns-task237/final/commands.log` 및 `matrix.log`, 검증 범위/해시는 `java-coverage.txt/json`, 집계는 `summary.json`, 부수효과 검사는 `sideeffect-evidence.log`에 보존했다. dry-run 0, `git diff --check` 0, 소스 해시/상태 전후 변화 0, 생성/minify 태스크 실행 0이다.

Graphify 최종 `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` 종료 코드 **0**, 45,360노드/109,894간선, HTML 없음. ignored 그래프는 로컬 갱신만 하며 커밋하지 않는다. SQL parser 미설치·부분 파싱·무심볼·커뮤니티 라벨·문서 의미 미갱신 경고를 보존한다(`final/graphify-final.log`). 실제 공급자 운영 로그인·Apple HTTPS 쿠키·운영 DB 방언·분산 저장소는 별도 수락 사항이다.

변경 일반 파일은 기준 커밋 대비 64/70, Stage 5를 포함한 로컬 단계 커밋은 5/6 상한 이내다. Stage 5는 사전 일괄 승인 범위에서 검증·리뷰 완료 후 본 보고서와 함께 커밋하며, 최종 결과는 별도 승인 대기로 전환한다.

통합·push·Issue 종료는 수행하지 않는다. 최종 결과 승인은 별도로 요청한다.
