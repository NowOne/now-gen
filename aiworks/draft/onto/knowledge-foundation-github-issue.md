# Person + Affiliation 후속 검증 — 이슈 초안

작성 기준: 2026-11-18. **등록 전 초안 / 새 실행 미승인**. 기존 GitHub #117의 본문·상태·담당자·마일스톤을 변경하는 문서가 아니다. 새 Issue 번호·담당자·플랫폼/프로젝트·마일스톤은 작업지시자가 확정해야 하며 추정하지 않는다.

## 목표와 승인 상태

현행 Person + Affiliation·Group·Resource 설계를 후속 구현과 검증으로 옮기기 위한 결정·계획·인수 기준을 준비한다. 승인된 것은 설계 문서 정비뿐이며 구현·DB 검증·이슈 등록은 승인되지 않았다.

- 현재 유형: DOCUMENTATION / ARCHITECTURE. 후속 실행 제안은 DATABASE / SECURITY / TEST를 포함하므로 HIGH 절차가 필요하다.
- 기존 #117 단계 번호를 이어 쓰지 않는다. 단계·브랜치는 실제 Issue 확정과 계획 승인 뒤 정한다.
- 문서 기대값과 실제 결과를 구분한다. 운영 인가 대체·운영 적용을 자동 포함하지 않는다.

## 후속 범위 제안 — 별도 계획·승인 필요

1. 추상 Principal → Person / Organization, Organization → Company / Group 개념을 검토한다. Employee 하위 타입 없이 Person + Affiliation을 사용하며 WorkforceUser는 유효 Employment Person 조회 모델이다.
2. 외부 인증·계정 해석·계정 권한과 확정 Person 참조의 신뢰 경계를 확정한다. Account·계정 연결·resolve-account는 현행 Knowledge에서 완전 제외한다.
3. HR 사용자 OID의 자동 Person 매핑·병합 및 SYSTEM Person 생성을 금지한다. 재입사는 새 Employment이며 과거 고용의 배정·권한을 합산·승계하지 않는다.
4. DEPT/VR 종류별 단일 부모 `organization-hierarchy`와 `organization-membership(member Person, affiliation Affiliation, organization Group)`을 설계한다. 혼합 경로·공통 루트 우회를 금지한다. 같은 Person의 별도 부서/가상 소속은 허용하되 부서 READ는 DEPT만 사용하고 VR 정책은 자동 도입하지 않는다.
5. Resource는 Document·Folder·ApplicationResource로 한정하고 KnowledgeBlock·KnowledgeChunk는 제외한다. `resource-hierarchy(parent/child Resource)`의 scope·순서·기간·원천·순환 금지·단일 부모를 확인하되 권한 자동 전파는 넣지 않는다. 조직·자원·표시·권한 계층을 구분한다.
6. 식별 키 oid 및 start-time/end-time의 반열린 기간, 원천 참조/정책 버전 정보 분리, HR 일반 기간·대표 무기간 원천 규칙을 따른다. 임의 시간을 만들지 않는다.
7. 대표·일반 배정, 정책별 조직 includeDescendants 기본 false, 전체 경로 유효, 복수 책임 OR, deny 우선, 책임 없음의 허용 근거 부재, READ/관리/감사 분리를 검증 대상으로 계획한다.
8. 승인된 경우에만 새 스키마·픽스처·함수·실행기와 동일 Knowledge read 거래의 연결된 증거 검증을 수행한다. 기존 U 실행물을 이름만 바꿔 새 모델로 간주하지 않는다.

## 착수 전 미결과 필요한 승인

- 자연인 식별 원천·매핑/정정 책임·외부 확정 Person 참조의 신뢰·철회 계약.
- Company/HR 조직 대응, 인정 Affiliation 종류·다중 업무 관계 결합, organization-assignment/membership의 물리 통합.
- 금지·관리 지정의 Person 전체/Affiliation 한정, 기간·철회·재입사 처리. 미확정 상태에서 최종 ALLOW를 주장하지 않는다.
- oid 발급·유일성·실제 키/역할 제약, 시간대·원천 미확인 처리, 대표 무기간 사실 투영.
- 자원 scope·부모/자식 타입 조합·정렬·이동 원자성·삭제/고아·표시 인가.
- 실행 버전·격리 환경·허용 파일·부작용·보안 입력·증거 보존/복구·최신성·관리자 지정 책임.

등록·작업 브랜치·수행/구현계획·단계별 실행·최종 승인 게이트를 별도로 거친다. DBML SSOT·소스 생성 매뉴얼과 독립 TypeQL 산출물의 경계를 승인받으며 GenTest 실행을 추정하지 않는다. 세부 조건은 [후속 검증 진입 계약](knowledge-foundation-typedb-stage1-contract.md)을 따른다.

## 인수 기준 초안 — 미실행

- Person 식별 미확정·SYSTEM·재입사 과거 배정 혼합·종료 경계에 대해 자동 허용을 만들지 않는다.
- 별도 부서/가상 참여를 보존하되 혼합 계층·가상 그룹만을 통한 부서 READ는 거부·격리한다.
- 자원 단일 부모·순서·범위·순환·이동·비공개 조상 표시와 권한 비전파를 구분한다.
- 후보와 최종 판정을 구분하고 미결 금지 범위·필수 평가 불완전·쿼리 실패를 ALLOW로 바꾸지 않는다.
- access-policy의 해정 상여을 구분하며 연결된 Person·E·배정·H·R·AP·정책 버전과 원천 증거를 추적한다.
- 새 사례 수·기대값·합격 기준은 승인될 검증 계획에서 정한다. 기존 24개 결과를 새 모델 통과 수량으로 재사용하지 않는다.
- 현재는 문서 링크·형식·용어·현행/역사 경계만 점검한다. 실제 실행은 별도 승인 후 명령·종료 코드·비밀 제거 증거로 보고한다.

## 범위 밖과 보안

현재 서버·DB 접속/생성/쓰기·스키마/함수/실행기 수정·실데이터·운영 인가 연동·원장/DBML/Java API 변경·설치/버전 변경·기존 DB 삭제/초기화·서버 강제 종료는 하지 않는다. 이슈 등록/수정/종료·커밋·push·merge도 별도 승인 대상이다.

비밀번호·토큰·환경 변수 값·인증 본문·실개인정보·오류 반사 원문을 문서나 명령행에 복사하지 않는다. 일반 요약과 감사 상세는 별도 권한으로 분리한다.

## 설계 및 역사 근거

- [기반 설계](../../../docs/specs/knowledge/foundation.md), [Person + Affiliation](../../../docs/specs/knowledge/person-affiliation.md), [Resource](../../../docs/specs/knowledge/resource.md).
- [TypeQL 명세](../../../docs/specs/knowledge/typeql.md), [가상 모델](../../../docs/specs/knowledge/virtual-model.md), [검증 계획](knowledge-foundation-typedb-validation-plan.md).
- 기존 GitHub #117 / m100 / local/task117은 **당시 Account/U 기반 실행 증거**다. [당시 수행계획](../../plans/2026_11/task_m100_117.md), [최종 보고서](../../report/2026_11/task_m100_117_report.md), [legacy 실행 안내](typedb-validation/README.md)를 연결만 하며 본문·상태를 변경하지 않는다.
