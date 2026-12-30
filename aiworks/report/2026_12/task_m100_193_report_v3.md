# 최종 결과보고서 v3 — 캐시 ID 계약·서비스 위임 회귀 테스트 (#193)

> **승인된 구현·검증 범위 완료, 최종 승인 대기.** 공통 24건·Share 소비 14건·삭제 어댑터 5건, 합계 **43/43**의 유효한 JUnit 증거를 확인했다. 대상 모듈 build·직접 소비 컴파일·3개 모듈 포맷 검사·Graphify update가 종료 0이었다. 기존 평가의 운영 GraphQL·인가·DB 검증 한계를 해소했다고 주장하거나 74/100 점수를 재평가하지 않는다.

## 1. 작업 식별·승인

- Issue: [github:NowOne/now-msa#193](https://github.com/NowOne/now-msa/issues/193).
- 마일스톤 / 담당자: GitHub `V1.0.0`(번호 2), 문서 `m100` / `NowOne`.
- 브랜치 / Worktree: `local/task193` / `D:/now_works/wt/task193/now-msa`.
- 기준: `local/devel` / `3f91df1f8c37ad052d34952c7612cf55db2714ae`.
- 수행계획 v1 D1~D5·Stage 1~4: 사용자 **“batch 모드 승인”**.
- 별도 구현계획 v1·지정 수정·검증·Stage 로컬 커밋: 후속 사용자 **“승인”**.
- Stage 2 포맷 실패와 Stage 3 테스트 대역 누락은 각각 중단 보고 후 사용자 별도 **“승인”**으로 제한된 보완·재검증·재개를 수행했다.
- 최종 결과 승인·원본 통합·push·Issue 종료는 아직 별도 승인 대상이다.

## 2. 최종 변경 결과

| 평가 항목 | 반영 결과 | 증거 |
| --- | --- | --- |
| GS-01 UUID 입력·오류 | 기존 표준·대문자·축약형과 v4 등 파서 호환 유지. 캐시 get의 null/empty/blank는 `NULL_ERROR(oid)`, 파싱 실패는 `DATA_VALIDATE_ERROR(oid)`로 정규화 | 공통 캐시 테스트 17건의 정상 변환·오류 코드·인자·호출 차단·원문 부재·하위 예외 보존 |
| GS-02 회귀 테스트 | 모듈 자체 테스트 부재를 해소하고 위임·매핑·삭제 ID 선택을 자동화 | 공통 24 + 실제 Share 구현 14 + 실제 어댑터 경로 5 |
| GS-03 계약 설명·전제 | 인터페이스 8개 메서드 한국어 Javadoc, 두 생성자 fail-fast. 기존 protected 필드·제네릭·시그니처 유지 | 생성자 가드·기존 위임·직접 소비 컴파일 |
| GS-04 수정 정규화 책임 | 기반 edit는 DTO 그대로 위임. Share의 기존 OID 우선·cacheId-only 미지원·toBuilder 복사·대표 필드/원본 보존을 테스트로 명시 | Share 실제 구현 대역 테스트 2종 |
| 삭제 계약 보존 | GraphQL remove는 DTO 위임. 실제 JPA 어댑터의 cacheId 우선→OID 폴백→둘 다 없을 때 기존 오류를 유지 | 실제 두 remove를 상속한 DB 없는 경계 테스트 |

운영 Java 수정은 공통 GraphQL 서비스 3개뿐이며 테스트 5개를 추가했다. Share 운영 구현체·UuidUtil·DTO·CmService·JPA 운영 코드·Resolver·SDL·DBML·의존성·생성 템플릿은 변경하지 않았다.

조회 입력의 예외 타입·코드 정규화는 승인된 호환 변경이다. HTTP 상태·GraphQL classification의 새 계약을 도입하지 않았고, 조회 정책을 수정·삭제·공통 UUID 유틸 전체로 확장하지 않았다.

## 3. 단계·커밋·중단 이력

| Stage | 결과 | 커밋·보고 |
| --- | --- | --- |
| 1 | 공통 위임·정상 UUID 기준선 12/12 | `21306b218`, [Stage 1](../../working/2026_12/task_m100_193_stage1.md) |
| 2 | 입력 오류·생성자·설명, 재개 후 24/24·포맷 통과 | `23521bcf1`, [Stage 2](../../working/2026_12/task_m100_193_stage2.md) |
| 3 | Share14/14·삭제5/5·직접 소비 컴파일 통과 | `6463e5bae`, [Stage 3](../../working/2026_12/task_m100_193_stage3.md) |
| 4 | 정착 상태 검사·Graphify·리뷰·최종 보고 정리 | 본 보고서 포함 Stage 4 커밋, [Stage 4](../../working/2026_12/task_m100_193_stage4.md); 해시는 Git/WSM에서 확인 |

완료 Stage는 모두 `사전 일괄 승인(수행계획 v1 §6 승인)` 범위로 처리한다. 각 Stage별 직접 승인은 없으며, **중단 해제·제한된 보완은 사용자 직접 승인 2회**를 별도로 기록했다.

- [중단 v1](task_m100_193_report.md): Stage 2의 LF/CRLF·builder 포맷. 자동 수정하지 않고 승인 후 지정 5개 파일만 정리했다.
- [중단 v2](task_m100_193_report_v2.md): Stage 3 대역의 필수 인터페이스 메서드 6개 누락. 승인 후 해당 테스트 한 파일만 보완했다.
- 실패 Stage는 당시 커밋하지 않았고, 승인된 보완·성공 재검증 후 각 Stage 소스·완료보고와 함께 커밋했다.

## 4. 최종 검증 명령과 증거

상세 dry-run·초기 실행·재개 명령은 각 Stage 보고서에 있다. 아래는 정착 상태의 주장을 뒷받침하는 최소 유효 증거다.

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:build :now-cm:now-cm-graphql-service:spotlessJavaCheck :now-share:now-share-graphql-service-default:spotlessJavaCheck :now-cm:now-cm-data-jpa:spotlessJavaCheck
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data-jpa:test --tests "com.nowone.cm.data.jpa.persistence.abst.AbstractSolidCacheJPAAdapterContractTest"
```

| 검증 | 종료·결과 | 근거 |
| --- | --- | --- |
| 위 대상 build·3개 모듈 포맷 검사 | **0**, 19 tasks(4 executed·15 UP-TO-DATE), 공통 test 실제 실행 | `.scratch/workflow/task193-stage4-build-format.log` |
| 최종 JPA 정확 필터 테스트 | **0**, compileTestJava·test 실제 실행 | `.scratch/workflow/task193-stage4-jpa-final.log` |
| Share 실제 구현의 정확 필터 테스트 2개 | **0**, 관련 소스·테스트가 이후 바뀌지 않아 Stage 3 결과 재사용 | `.scratch/workflow/task193-stage3-share-test.log` |
| 직접 소비 9개 모듈·Share default compileJava | **0**, 관련 운영 코드가 이후 바뀌지 않아 재사용 | `.scratch/workflow/task193-stage3-consumer-compile.log`, 실제 명령은 Stage 3 §3 |
| 템플릿 제네릭·생성자 정적 호환 | 일치, 템플릿 diff 없음 | `gql_service.txt:20`, `gql_service_impl.txt:22–25` |
| `git diff --check` | **0** | 최종 문서·변경 범위 대조 |

Stage 4에서 소스를 쓰지 않는 `spotlessJava` 작업으로 포맷 결과를 준비하고 JPA 테스트의 대입문 줄바꿈 1곳만 반영했다. 그 뒤 JPA 테스트를 다시 실행했다. 모듈 전체 spotlessApply는 실행하지 않았다.

### 실제 XML 집계

최종 원본은 각 모듈 `build/test-results/test/`. 보관본은 `.scratch/workflow/task193-final-xml/{common,share,jpa}/`, 집계는 `.scratch/workflow/task193-final-xml-summary.txt`에 있다.

| testsuite | tests | failures | errors | skipped |
| --- | ---: | ---: | ---: | ---: |
| AbstractGqlServiceTest | 7 | 0 | 0 | 0 |
| AbstractSolidCacheGqlServiceTest | 17 | 0 | 0 | 0 |
| DefaultShareDbCacheGqlServiceTest | 7 | 0 | 0 | 0 |
| DefaultShareSolidCacheGqlServiceTest | 7 | 0 | 0 | 0 |
| AbstractSolidCacheJPAAdapterContractTest | 5 | 0 | 0 | 0 |
| **합계** | **43** | **0** | **0** | **0** |

과거 Stage 1 기준선이나 반복 실행을 중복 합산하지 않았다. UP-TO-DATE를 새 실행으로 집계하지 않고 관련 코드가 유지되는 유효 결과로만 재사용했다. Gradle 네이티브 접근·Gradle 10 호환·Mockito 계측·OpenHFT Unsafe 및 기존 deprecated API 경고는 남지만 성공 명령을 실패로 바꾸지는 않았다.

## 5. 독립 코드 리뷰

### Standards

루트·now-cm AGENTS, 아키텍처·소스 생성 매뉴얼, Java Coding Standards를 기준으로 8개 Java 파일을 검토했다. NPE assertion에 대한 초기 지적은 기존 Share 실패 보존이라는 승인 계약과 실제 표준을 대조해 같은 리뷰어가 철회했다. 최종 대역 보완과 줄바꿈도 추가 확인했고, **남은 actionable finding 0건**이다.

### Spec

수행계획 D1~D5와 구현계획의 8개 파일·검증 경계를 대조했다. UUID catch 경계에 대한 초기 지적은 `UUID.fromString` 이후 고정 ByteBuffer(16) 경로를 확인해 같은 리뷰어가 추정이었다고 철회했다. 대역 보완 후에도 실제 두 remove 및 delete/DTO 변환 경계를 유지함을 재확인했다. **남은 actionable finding 0건**이다.

두 축 모두 0건이다. 정적 리뷰는 실제 컴파일·테스트를 대체하지 않으며 초기 대역 누락은 컴파일 실패와 승인된 보완 이력으로 별도 기록했다.

## 6. Graphify 결과·한계

```powershell
$env:GRAPHIFY_VIZ_NODE_LIMIT = "0"
graphify update .
```

- 종료 **0**, Worktree 코드 그래프 갱신. 3,448개 uncached 코드 파일을 AST로 추출했고 **41,597 nodes / 98,899 edges / 2,180 communities**를 보고했다.
- `graphify-out/graph.json`, `GRAPH_REPORT.md` 생성·갱신을 실제 파일로 확인했다. `graph.html`은 없다.
- 로그: `.scratch/workflow/task193-stage4-graphify.log`.
- 두 출력은 기존 Git ignore 대상이어서 로컬 산출물로 보존하며 강제로 추가하지 않았다.
- 경고: SQL 17개는 선택 의존성 `tree_sitter_sql` 부재로 미기여, 180개 파일은 구문 해석 경고, 236개 코드 파일은 심벌 없음, 305개 미분류 파일은 건너뜀. 코드 그래프에 이 제한이 있으며 완전한 정적 분석 결과로 간주하지 않는다.
- 새 의존성 설치·문서 semantic 추출·HTML 생성은 하지 않았다. 경고는 Java 컴파일 실패나 이번 테스트 실패를 의미하지 않는다.

## 7. 범위·위험·미실행

- 실제 Java 변경은 허용된 8개 파일이다. 문서는 계획 2개·Stage 보고 4개·버전별 결과보고 3개·당일 todo의 #193 항목만이다. WSM·로그·XML·그래프는 로컬 비추적 산출물이다.
- 승인된 30파일·6커밋·120분 예산 내에서 Stage 4 커밋 후 총 4개 Stage 커밋으로 보존한다. 원본 브랜치를 전환하거나 다른 Worktree를 수정하지 않았다.
- DBML·DDL·공유/운영 DB·HTTP 서버·실제 GraphQL SDL 요청·인가·오류 직렬화·트랜잭션·캐시 I/O·부하·전체 스위트는 미실행이다.
- 실제 삭제 테스트는 DB가 아니라 ID 선택·전달/반환 경계 검증이다. GraphQL 서비스 테스트도 운영 인가나 HTTP 오류 응답을 증명하지 않는다.
- 소스 생성·GenTest·전역 오류 정책·의존성 변경·클래스 통합·공통 변환 훅은 수행하지 않았다.
- 이번 범위의 테스트·빌드 성공만으로 최초 평가를 PASS로 바꾸거나 운영 안정성을 보증하지 않는다.

## 8. 요청하는 최종 승인

본 결과보고서 v3와 승인된 #193 구현 결과에 대한 **최종 승인**을 요청한다. 통합(merge)·push·Issue 종료·Worktree 정리는 각각 별도 승인 대상이며 아직 수행하지 않았다.
