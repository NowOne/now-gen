# #279 최종 결과 — 회사와 계정 유형별 비밀번호 정책 최소 강도 보장

사용자 비밀번호 변경, 관리자 직접 입력, 자동 초기화는 모두 플랫폼·회사·대상 계정 유형의 정책을 저장 전에 검증한다. 하위 설정이 상위 제약을 완화해도 약한 비밀번호를 저장할 수 없다. 실제 H2 저장 계약과 전체 공통 구현·관리자 회귀 검사, 독립 FINAL 3회차 PASS까지 확인했다. 작업지시자의 최종 승인 후 local/devel 통합 검증까지 완료했다.

- [공식 이슈 #279](https://github.com/NowOne/now-msa/issues/279), V1.1.0(m5), Full/HIGH.
- 작업 브랜치 `local/task279`, Worktree `../wt/task279/now-msa`. 최초 기준 `3ff6a3640428112121d9b14e25cf7c5194951f58`.
- 최종 검증 HEAD `e6d38c5682939d4ea0b5acce9543cf815202fd96`, 트리 `e41932eddf6e60f239edcddb1f092b4286f517b7`.
- [수행계획](../../plans/2026_12/task_m5_279.md) · [구현계획](../../plans/2026_12/task_m5_279_impl.md) · [독립 검증](../../working/2026_12/task_m5_279_verify.md)

## 변경 동작

```text
[사용자 변경 / 관리자 직접 입력·자동 생성]
             ↓
[대상 계정·회사 확인]
             ↓
[플랫폼 최소 정책 + 회사 설정 + 계정 유형별 추가 정책]
             ├─ 거부 → 기존 해시 유지
             └─ 통과 → 인코딩 → 비밀번호 저장
```

플랫폼 기본 로그인 초기 설정을 기준으로 길이 10~30자, 소문자·숫자·특수문자 각 1개 이상, 동일 문자 3회 연속 거부를 적용한다. 회사의 기존 공유 설정과 계정 유형별 키를 동시에 검증한다. 현재 계정 모델의 명시적 HR 미연결은 `.standalone`, 그 외는 `.hr-linked`를 사용한다. [비밀번호 정책 설정](../../../docs/flows/password-management.md)

| 입력 | 변경 전 | 변경 후 |
| --- | --- | --- |
| 회사 최소 길이 6, 길이 9 | 회사 검증 설정만 적용 가능 | 플랫폼 10자 하한으로 거부 |
| 회사 최소 12, HR 연결 계정 최소 14, 길이 13 | 계정별 강화 미적용 | 유형 기준으로 거부 |
| 관리자 자동 생성 또는 고정 초기화 | 검증 생략 가능 | 공통 검증 후 저장 |
| 유효한 문자 집합과 반복 제약 | 기존 영숫자 생성 방식에서 만족하지 못할 수 있음 | 요구 문자군의 교집합과 빈도 상한을 고려해 가능한 구성에서 무작위 생성 |

[검증기](../../../now-inter/common-impl/src/main/java/com/nowone/common/validator/impl/DefaultPasswordValidator.java) · [문자 구성 생성기](../../../now-inter/common-impl/src/main/java/com/nowone/common/validator/impl/PasswordCharacterPool.java) · [저장 경계](../../../now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultPasswordInterService.java) · [GraphQL 초기화](../../../now-login/now-login-graphql-service-default/src/main/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlService.java)

## 수락 조건 및 검증 근거

| 조건 | 관찰 결과 | 판정 |
| --- | --- | --- |
| REQ-022.1 플랫폼 최소와 회사·계정 유형 강화 | 길이 9 거부, 10 및 30 통과, 31 거부, 문자 종류·연속 반복 위반 거부. 두 회사의 실제 H2 설정으로 최소 10·14자 경계와 관리자/사용자 변경, 자동 생성 후 재조회 확인. | PASS |
| REQ-022.2 하위 약화 저장 금지 | 회사 최소 6 또는 계정별 최소 10으로 완화해도 플랫폼·회사 하한 적용. 초기화와 사용자 변경의 거부 후 이전 해시 검증 유지. 타 회사 요청 거부. | PASS |

[정책 단위 시험](../../../now-inter/common-impl/src/test/java/com/nowone/common/service/impl/DefaultPasswordInterServiceValidationTest.java) · [실제 H2 통합 시험](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/PasswordPolicyIntegrationTest.java)

| 검사 | 결과 |
| --- | --- |
| TDD 결함 재현 | 초기화 우회, 하위 완화, 기존 자동 생성, 반복 배치, 문자 집합 교집합 RED 확인 후 GREEN |
| 정책 단위 시험 | 15건 PASS |
| common-impl 전체 | 41건 PASS |
| 관리자 서버 전체 | 230건 중 226 PASS, 실패 0, 기존 조건부 브라우저 4건 건너뜀 |
| 확대 도메인 기준선 | 110건 PASS |
| 최종 도메인 품질 | full1/full2 각 123건, 아키텍처 3건, 표본 23건, Python 85건 PASS |
| 포맷·문서 | Spotless 4모듈, 문서 232페이지·7616링크 오류 0 |
| Graphify | 최종 프로덕션 변경의 증분 갱신 PASS, 52,436노드 |
| 독립 검증 | 3회차 FINAL PASS. 반복 배치 24,900상태 및 문자 구성 10,000상태 참조 대조 불일치 0 |

검사를 실행한 환경은 macOS arm64, JDK 25.0.2, Gradle 9.1.0이다. 문서 검사는 저장소의 고정 버전 Python 의존성을 사용했다. 품질 검사 최초 FINAL의 임시 경로 오류는 정규 경로 지정 후 동일 검사 전체를 재실행하여 해결했다. 독립 검증 1·2회차의 두 차단 결함은 재현 시험, 수정 및 새 후보의 누적 검증을 통해 해소했다. 비밀번호 원문 또는 암호화된 요청 본문을 결과 기록에 포함하지 않았다.

- [1단계](../../working/2026_12/task_m5_279_stage1.md) · [2단계](../../working/2026_12/task_m5_279_stage2.md) · [3단계 및 재검증](../../working/2026_12/task_m5_279_stage3.md)
- 최종 품질 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/17-55-35_now-login_now-inter_now-mvc-server/2026-12-18_18-21-20_final/evidence.json`.
- 품질 대시보드 `aiworks/quiality/2026-12-18/hyper-waterfall/17-55-35_now-login_now-inter_now-mvc-server/index.html`에 독립 FINAL 3회차를 연결했다.

## 승인 상태

최초 작업 범위는 작업지시자의 “승인. 진행해.”로 확인했다. 전체 구현 및 독립 검증 결과는 검증 대상과 일치한다. 작업지시자의 최종 승인과 로컬 통합 지시를 확인했다. [PRD 진행 현황](../../../docs/prd/now-msa/STATUS.md#req-22)은 완료로 갱신한다.

<a id="local-devel-integration"></a>

## 최종 승인 및 local/devel 통합 검증

2026-12-18 작업지시자는 “최종 승인. local/devel에 통합하고 통합 검증까지 진행해.”라고 승인했다. 기존 local/devel `3ff6a3640428112121d9b14e25cf7c5194951f58`에서 작업 브랜치의 승인된 커밋 `2cca3f345fad8a8654578d1a33350ed4b6e4322a`로 fast-forward 통합했다. 통합 검증 후보의 트리는 `62b27dc428b4324e88b48cb5e4b5f59ac661a23b`이다. 독립 FINAL PASS 커밋과 비교한 업무 소스·테스트·정책 문서 차이는 0건이다.

| 통합 검사 | 실제 결과 |
| --- | --- |
| 전체 등록 도메인 qualityFull | 37개 모듈, 1,128건 PASS, 실패·오류·생략 0 |
| 전체 qualityArchitecture | 10건 PASS |
| common-impl 전체 시험 | 41건 PASS(정책 15건 포함) |
| 관리자 서버 전체 시험 | 230건 중 226건 PASS, 실패·오류 0, 기존 환경 조건 브라우저·JAR 4건 생략 |
| 실제 정책 저장 H2 시험 | PasswordPolicyIntegrationTest 1건 PASS |
| 최소·전체 관리자 실행 JAR | 두 JAR 빌드 PASS, 격리 H2 HTTP 검증 각각 PASS |
| 포맷·문서·Graphify | Spotless 4모듈 PASS, 문서 오류 0, Graphify 53,224노드·133,168엣지 갱신 PASS |

- `qualityFull` 근거는 `aiworks/quiality/2026-12-18/gate/18-26-13_all_qualityFull/summary.json`, 모듈별 실제 `build/test-results/qualitySample` XML 합산 결과다.
- `./gradlew --offline :now-cm:qualityArchitecture -Pdomain=all` 종료 0, `now-cm/build/test-results/qualityArchitecture` 10건.
- 통합 관리자 및 공통 구현 재실행, `minimalBootJar`와 `bootJar` 빌드, Spotless 종료 0. 로그 `/private/tmp/task279-integration-gradle.log`, 실제 `build/test-results/test` 확인(공통 정책 시험 09:28:29 UTC, H2 저장 시험 09:29:18 UTC).
- `scripts/check-hr-minimal-server.py`의 minimal 및 admin 기동 결과에서 기본 계정 로그인, HR 조회, 독립 계정 인증, 접근 거부 10종, 현재·전체 로그아웃 및 퇴직 후 접속 차단을 모두 확인했다. 각각 `/private/tmp/task279-integration-minimal-http.log`, `/private/tmp/task279-integration-admin-http.log`.
- 문서 검사·diff 검사 PASS. 통합 검증을 완료했다. 원격 반영은 별도 승인 범위다.

## 공식 이슈 종료

2026-12-18 작업지시자가 #279의 통합 검증 결과 기록과 종료를 명시적으로 승인했다.

- [공식 #279](https://github.com/NowOne/now-msa/issues/279) 본문에 수락 조건 REQ-022.1·022.2 완료 체크 및 실제 통합 검증 근거를 반영했다.
- [최종 통합 검증 코멘트](https://github.com/NowOne/now-msa/issues/279#issuecomment-7836516453)를 남겼다.
- GitHub에서 CLOSED / COMPLETED, 완료 체크 2건, 본문과 코멘트의 작성 내용 일치를 재조회해 확인했다.
- 결과 기록만 변경했으므로 프로덕션 코드와 테스트는 그대로 유지하며 Graphify 갱신은 생략한다.
