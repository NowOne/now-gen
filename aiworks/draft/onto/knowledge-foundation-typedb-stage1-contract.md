# Knowledge Person 모델 — 후속 검증 진입 계약

작성 기준: 2026-11-18. 상태: **문서 개편 승인 범위의 착수 계약 초안 / 새 실행 미승인**.

이 문서의 파일명은 링크 호환을 위해 유지한다. “후속 검증”은 기존 #117의 Stage 1~4가 아니며, 과거 승인·보고서를 소급 변경하지 않는다. 현재 허용된 작업은 설계 문서 정비와 문서 검증뿐이다.

## 1. 계약의 목적과 기준

Person·업무 관계·조직·자원을 혼동하지 않는 문서상 경계와, 실행에 앞서 필요한 결정·승인을 정의한다. 이 문서는 실행 명령서나 TypeQL 구현 완료 선언이 아니다.

- [기반 설계](../../../docs/specs/knowledge/foundation.md)
- [Person + Affiliation](../../../docs/specs/knowledge/person-affiliation.md)
- [Resource 설계](../../../docs/specs/knowledge/resource.md)
- [TypeQL 상세 명세](../../../docs/specs/knowledge/typeql.md)
- [가상 모델](../../../docs/specs/knowledge/virtual-model.md)과 [검증 계획](knowledge-foundation-typedb-validation-plan.md)

## 2. 후속 작업이 지켜야 할 의미 경계

| 영역 | 문서상 계약 |
| --- | --- |
| 주체 | 추상 Principal → Person / Organization, Organization → Company / Group 개념. Person에 Employee 하위 타입을 만들지 않음 |
| 업무 관계 | Person + Affiliation. WorkforceUser는 유효 Employment를 가진 Person의 조회 모델이며 HR 사용자 엔티티가 아님 |
| 외부 경계 | 인증·계정 해석·계정 권한은 외부 책임. 확정 Person 참조의 신뢰 계약을 확인하며 Account·계정 연결·resolve-account는 현행 Knowledge에서 완전 제외 |
| 원천 매핑 | HR 사용자 OID를 Person으로 자동 매핑·병합하지 않으며 SYSTEM을 Person으로 만들지 않음 |
| 재입사 | 새 Employment oid로 표현. 종료된 고용의 배정·관리 지정·권한을 합산하거나 승계하지 않음 |
| 자원 | Resource → Document / Folder / ApplicationResource. KnowledgeBlock·KnowledgeChunk 제외 |
| 식별·기간 | 식별 키는 oid, 기간은 start-time/end-time의 `[start-time, end-time)`. 원천 참조·원천 버전·정책 버전 정보는 별도로 보존 |

종료 없음과 원천 미확인은 다르다. HR 일반 소속의 기간과 대표 소속의 무기간·활성 사용자별 유일성 원천 규칙을 보존하며 임의 시각을 생성하지 않는다. 속성 이름 통일은 oid의 발급·전역 유일성·스키마 제약 확정을 뜻하지 않는다.

### 조직·자원·표시·권한 계층

- Group은 `kind = DEPT | VR` 중 하나다. `organization-hierarchy`는 같은 kind의 단일 부모 트리만 허용하며 혼합 경로·공통 루트 우회·순환을 금지한다.
- `organization-membership(member → Person, affiliation → Affiliation, organization → Group)`은 소속의 업무 관계 근거를 추적한다. Employment 기반 `organization-assignment`와의 물리 통합은 미결이다.
- 동일 Person의 별도 부서 소속과 가상 그룹 참여는 허용한다. 부서 READ는 DEPT만 사용하며 VR 정책은 자동 도입하지 않는다.
- `resource-hierarchy(parent/child → Resource)`는 범위·순서·상태·기간·원천을 갖는 단일 부모 트리다. 자기 참조·순환·동시 복수 부모를 금지한다.
- 자원 배치는 조직 계층이나 권한 계층이 아니다. 부모의 권한을 자식에 자동 전파하지 않으며, 조상 표시도 별도 비공개 정보 노출 정책이 필요하다.

## 3. 후속 질의와 판정의 경계

목표 입력은 신뢰가 확인된 Person 참조·행위·대상·평가 시점·사실 기준이며 필요하면 승인된 Affiliation 문맥을 포함한다. 요청자가 보낸 oid만으로 주체를 신뢰하지 않는다. 자연인 식별과 외부 신뢰 계약은 아직 미결이다.

```text
Person → 유효 Employment → 해당 관계의 대표/일반 배정
       → DEPT 책임 조직 직접/정책상 하위 조직
       → 문서 책임 + 적용 READ access-policy
```

- 대표·일반 배정을 모두 인정하고 정책별 조직 `includeDescendants` 기본값은 false다. 하위 포함 시 전체 조직·관계 경로가 활성·유효해야 한다.
- 복수 책임 조직은 OR로 후보를 만들되 서로 다른 Employment의 배정이나 다른 witness 행을 섞지 않는다.
- access-policy는 정책 정의이며 행위(READ)와 선택적 access-effect(DENY)를 담는다. 정책 적용 사실(policy-application)과 주체 배정 사실(policy-assignment)은 별도 관계로 구분한다.
- 명시적 deny 우선, 필수 평가 불완전 시 비허용이다. 책임 조직 부재는 허용 근거 부재이지 전역 금지가 아니다.
- READ·관리·감사는 별개다. 금지·관리 지정의 Person 전체/특정 Affiliation 범위가 미결이므로 후보를 새 모델의 최종 ALLOW로 표시하지 않는다.

후속 설명 증거에는 Person·Employment·배정·계층 경로·문서 책임·정책 적용·정책 버전 각각의 oid와 원천 참조, 평가 T·스냅샷·완전성·거래 근거를 분리할 필요가 있다. 후보와 근거는 같은 Knowledge read 거래에서 확보한다는 목표이며 외부 인증까지 원자적 스냅샷으로 묶였다고 주장하지 않는다. 실제 출력 형식·함수·오류 계약은 미구현이다.

## 4. 진입 전 미결 결정

| 결정 | 확정해야 할 내용 |
| --- | --- |
| Person 식별 | 자연인 식별 원천·검증 책임·불명확 데이터 격리·중복 및 오매핑 정정 |
| 외부 신뢰 | 확정 Person 참조 전달자·검증·철회·실패 처리 및 Affiliation 문맥 신뢰 |
| 회사·조직 대응 | Company와 HR 조직 원천 대응, DEPT/VG 종류·원천 버전 매핑 |
| 업무 관계 | 인정 Affiliation 종류, 복수 고용·계약 관계 결합 여부와 경계 |
| 소속 | assignment/membership 물리 통합, 대표 무기간 사실의 평가·철회 투영 |
| 금지·관리 | Person 전체 또는 Affiliation 한정 여부, 기간·철회·재입사·동시 사실 충돌 |
| 식별·시간 | oid 발급자·형식·유일성 범위·키 제약, 시간대·원천 미확인 표현 |
| 자원 트리 | 원천별 scope·타입 조합·순서·이동 원자성·삭제/고아·표시 인가 |
| 실행 설계 | 실제 대상 버전·타입 상속·관계 참여·카디널리티·함수·오류 및 증거 형식 |
| 운영 경계 | 최신성·동시 철회·감사 노출·관리자 지정 책임, 검증과 운영 적용의 구분 |

## 5. 필요한 별도 승인과 정지 조건

1. 작업 플랫폼·프로젝트·실제 Issue 및 담당 범위를 확정한다. [후속 이슈 초안](knowledge-foundation-github-issue.md)은 등록된 이슈가 아니다.
2. 작업 브랜치·오늘 할 일·수행계획·구현계획과 단계별 허용 파일·검증·복구 범위를 정식 절차에 따라 준비하고 승인받는다.
3. 위 미결을 해결하거나 실행 범위에서 명시적으로 제외한다. 보안상 필수 미결을 남긴 채 최종 허용 검증에 진입하지 않는다.
4. 독립 TypeQL 산출물과 DBML SSOT·소스 생성 규칙의 경계를 승인받는다. GenTest 실행 면제를 추정하지 않는다.
5. 서버·접속·DB·스키마·픽스처·함수·실행기·보존/복구·실행 검증은 구체적인 별도 승인을 받은 뒤에만 수행한다.

이번 승인으로 설치·버전 변경·서버 조작·네트워크 접속·DB 조회/쓰기·실행 소스 수정·새 픽스처 작성·커밋·push·merge·이슈 등록/변경/종료를 하지 않는다. 충돌·범위 초과·새 설계 결정·비밀 노출이 있으면 멈추고 작업지시자에게 확인한다. 과거 DB·포트·프로세스·실패 자원을 자동 재사용·초기화·삭제하지 않는다.

## 6. 보안과 문서 인수 기준

비밀번호·토큰·환경 변수 값·인증 본문·실개인정보·오류 반사 원문을 문서·명령행·스크립트·보고서에 복사하지 않는다. 일반 사용자에게 비민감 요약만 제공하고 감사 상세는 별도 권한과 승인된 최소 범위로 분리한다. 안전한 입력 수단이 없다는 이유로 비밀을 채팅에 요청하지 않는다.

현재 검증은 다음 문서 점검으로 한정한다.

- 파일 링크 존재·Markdown 코드 블록/표·공백·용어 정합성.
- Person/조회 모델, 소속/계층, 자원/표시/권한, 현행/역사/미결/미실행 구분.
- 재입사·종료 경계·일반/대표 배정·혼합 Group 경로·자원 순환·비전파·불완전성 사례가 후속 인수 기준에 포함되는지 대조.
- 실행 통과 수량을 새 모델의 수량으로 바꾸지 않았는지, 문서 예시를 실제 결과로 표시하지 않았는지 확인.

문서 검증 완료는 TypeQL 컴파일·DB 검증·새 모델 최종 ALLOW 또는 운영 적용 승인이 아니다.

## 7. #117 당시 기준선과 증거 한계

2026-11-16 선행 조사 및 이후 #117 구현의 승인·실행 사실은 [당시 수행계획](../../plans/2026_11/task_m100_117.md), [최종 보고서](../../report/2026_11/task_m100_117_report.md), [기존 실행물 README](typedb-validation/README.md)에서 확인한다. 실행물은 Account→U와 L/M/H/R/AP/B/G의 S1 모델이며 9개 저장 함수·24개 판단 등의 당시 증거를 가진다. 과거 실행 승인이 없었다고 소급 서술하지 않는다.

그러나 U를 Person으로, L을 Employment로 재해석할 수 없다. 과거 증거는 Person 식별·Affiliation 근거·재입사·Group 종류 분리·Resource 트리·새 금지/관리 범위를 검증하지 않았다. 기존 명령·버전·자원명·보안 입력·검증 수량은 README의 **legacy #117 전용 안내**로 보존하며 새 모델용 실행 명령을 이 계약에 제시하지 않는다.
