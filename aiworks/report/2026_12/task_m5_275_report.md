# [#275](https://github.com/NowOne/now-msa/issues/275) 두 회사의 로그인·조회·캐시 격리

같은 공지 키 `sameNotice`를 조회하면 회사 A는 ‘회사 A 공지’, 회사 B는 ‘회사 B 공지’를 받는다. 상대 회사 전용 OID를 조회하면 두 회사 모두 `null`을 받았다. Chrome에서 관리자 목록까지 대조했고 [독립 검증](../../working/2026_12/task_m5_275_verify.md)을 통과했다. 작업지시자의 최종 승인 후 [로컬 통합 검증](#local-devel-integration)을 통과했다.

## 확인한 동작

```text
[전역 로그인 ID] → [회사 OID] → [회사 스키마] → [CMS 응답과 화면]
                 └ 회사 누락 → 거부          └ [Client별 메뉴]
```

[로그인 테이블](../../../docs/db/dbml/login.dbml)의 전역 ID 유일 제약을 두 JPA 엔티티에 맞췄다. [회사 스키마 조회](../../../now-corp/now-corp-inter-default/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java)는 해당 회사 매핑이 없을 때 활성 설정을 직접 확인한다. 이전 빈 목록 캐시가 남아 있어도 다른 회사가 스키마를 쓰는 동안 기본 연결을 허용하지 않는다.

```java
if (corpSchemaService.count(active) == 0) {
    return null;
}
throw new CmException(CmErrorCode.USER_NOT_FOUND);
```

[메뉴 캐시](../../../now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java)는 전역 사용자 OID별로 마지막 앱과 메뉴를 저장한다. 앱이 다르면 기존 Client 조건 쿼리를 실행하고 권한 변경 시 사용자별 이전 항목까지 제거한다.

| [수락 조건](../../../docs/prd/now-msa/ACCEPTANCE.md#req-7) | 입력과 기대값 | 실제 결과 |
| --- | --- | --- |
| REQ-007.1 | 단일 회사는 기본 스키마, 두 회사는 동일 키로 각자 다른 공지 | 기본 공개 공지와 공개·초안 리비전 일치. 앱 1의 A → B → A 화면과 응답이 각각 A → B → A 값으로 일치 |
| REQ-007.2 | 풀·캐시 재사용 시 비노출, 오류 뒤 복원 | 물리 연결 1개에서 정상·실패 후 PUBLIC 복원. 원본 이름을 변경하고 B를 거쳐 A의 캐시 적중과 무효화 후 새 이름 확인. 타사 전용 onlyA·onlyB는 null |
| REQ-014.1 | 같은 A가 두 앱을 이용해도 스키마 유지, 메뉴는 앱별 구분 | 같은 H2에서 별도 포트의 client0001과 clientExtra를 사용했다. E2E_A의 공지는 같고 메뉴 표식은 각 앱 것만 표시 |
| REQ-014.2 | 같은 앱에서 다른 회사로 전환 | 회사 B 계정은 E2E_Bclient0001 메뉴와 회사 B 공지·E2E_B 전용 항목만 표시 |
| REQ-015.1 | 회사 입력 없이 계정별 OID와 스키마 하나 결정 | bandisso → corpcompany0001 → E2E_A, companyb → corpcompany0002 → E2E_B |
| REQ-015.2 | 다른 회사의 중복 ID, 매핑 누락 거부 | 중복 저장 거부 후 원소유자 유지. 공백 회사 계정은 로그인 화면 유지. 미등록 ID·활성 매핑 누락·예약값·NULL·최초 매핑 직후 누락을 거부 |

## 재현과 결과

2026-12-17 KST · V1.1.0 m5 · Full HIGH · `local/task275` · macOS, JDK 25.0.2, Gradle 9.1.0, H2, Chrome, Playwright. [계획 v1](../../plans/2026_12/task_m5_275_impl.md)과 [단계 1](../../working/2026_12/task_m5_275_stage1.md) · [단계 2](../../working/2026_12/task_m5_275_stage2.md) · [단계 3과 리뷰 보완](../../working/2026_12/task_m5_275_stage3.md)에 수정 전 실패와 명령을 기록했다. 분기점은 `36cfa4b58adc4e0a8887f1cb02bffd761f39d75c`, 검증한 구현은 `85ce368eb929c5f3d394fa915c2b48879d064611`, 트리는 `1e0cbe7617020908a7f36fe3d6dd2793c93ec881`다.

- [시험 환경](../../../docs/manual/testing/README.md)에서 `./now-test e2e cms --offline`과 `./now-test e2e tenant --offline` 각각 1건 통과. 로컬 `build/test-evidence/20261217-105228-8832a13d`와 `20261217-105250-2ae0153c`에 실행 요약이 있다. 후자의 `tenant/`에 trace.json과 네 화면을 남겼다.
- 관련 Java 105건, 실행기 12건, 품질 Python 85건 통과. 문서 검사 오류 0건. Graphify 증분 갱신 성공. 최초 추출의 SQL 파서 누락과 일부 구문 경고는 단계 3에 기록했다.
- all 기준선 1,115건. 보완 후 stage 320·567·10·3건과 final 반복 각 1,115건, 계약 14건, 경계 10건, 측정 68건 통과. 첫 final 임시 경로 문제는 `TMPDIR=/private/tmp`에서 검사 전체를 재실행해 해소했다. [품질 검사 절차](../../agents/hyper-waterfall/quality.md)와 로컬 `aiworks/quiality/2026-12-17/hyper-waterfall/10-25-30_all/index.html`에서 확인한다.

## 승인과 적용 범위

- 최초 승인 원본은 대화의 ‘승인하고 #275 전체 진행’이다. [기능 판정표](../../../docs/prd/now-msa/STATUS.md#features)에는 최종 승인된 REQ-007·014·015와 AC-03 회사 격리 시나리오를 완료로 기록했다.
- 기존 DB에 유일 제약을 배포하지 않았다. 도입 전 중복 ID와 유일 제약을 확인해야 한다. 두 앱은 서버별 기본 Client 설정을 썼다. 동적 도메인 결정과 운영 DB별 물리 스키마 설정, 기존 유효 매핑을 실시간 변경할 때의 캐시 즉시 갱신은 미검증이다.
- 필요하면 구현 커밋을 역순으로 되돌리고 연결·인증·메뉴 회귀를 재실행한다. 운영 데이터 변경, 소스 생성, 원격 반영, 이슈 종료와 작업 공간 정리는 수행하지 않았다.

<a id="local-devel-integration"></a>

## local/devel 통합 검증

2026-12-17 11:07 KST에 작업지시자의 대화 ‘최종 승인하고 local/devel 통합 진행’을 확인했다. `local/devel`을 `36cfa4b58`에서 `b3b0f26b96abc2f0860f0fb39e8579b0c3a94b50`까지 fast-forward했다. 통합 트리는 `5ea5691cd3a46c9ad4f1781c6a6c74856e4f6cc0`이다. [독립 검증](../../working/2026_12/task_m5_275_verify.md)을 통과한 `85ce368eb` 이후에는 결과 보고서와 독립 판정, 할 일 기록만 바뀌었다.

- 관련 Java 회귀 시험 105건을 다시 실행했다. 관리자 16건, 멀티테넌트 20건, 로그인 9건, 권한 조회 44건, 캐시 무효화 10건, 회사 6건이 모두 통과했다. 실패와 생략은 없었다.
- `./now-test e2e cms --offline`과 `./now-test e2e tenant --offline`이 각각 통과했다. 원본 저장소의 `build/test-evidence/20261217-110854-0f293a22`와 `build/test-evidence/20261217-110915-6da11865`에 결과가 있다. 후자의 `tenant/trace.json`에서 A → B → 매핑 누락 거부 → A → 두 번째 앱 A 순서를 확인했다. 네 번의 조회 모두 해당 회사의 공지가 목록에 나타났고 상대 회사 객체는 `null`이었다.
- `python -B scripts/quality/gate.py qualityFull --domain all --offline`로 전체 도메인 1,115건을 검증했다. 모든 시험의 식별자, 모듈, 통과 판정이 통합 전 최종 검사와 일치했다. 로컬 결과는 `aiworks/quiality/2026-12-17/gate/11-09-54_all_qualityFull/summary.json`에 있다.
- 원본 저장소에서 Graphify 갱신을 마쳤다. 일부 파일의 구문 분석과 심벌 추출 경고는 `build/graphify-275-integration.log`에 남겼다.

승인 범위의 **통합 검증 판정은 PASS**다.
