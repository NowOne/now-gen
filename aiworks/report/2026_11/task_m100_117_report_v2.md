# Knowledge Person 모델 전환 — 최종 결과보고 v2

작성일: 2026-11-19

Issue: GitHub NowOne/now-msa #117 / m100 / `local/task117`

상태: Stage 1~4 완료. 최종 승인·통합·Issue 종료는 아직 하지 않았다.

## 1. 요청과 결과 요약

작업지시자는 “knowledge typedb 스키마 마이그레이션 및 테스트”를 요청했고, 서버는 `http://localhost:8000`, 대상 DB는 `test_db`로 지정했다. 작업지시자가 직접 작성한 스키마 파일을 실행 스키마 SSOT로 삼고, Knowledge 문서 10개와 매뉴얼을 그 계약에 맞춰 정비했으며, 실행 경로는 별도 폴더(`aiworks/draft/onto/typedb-validation/person-affiliation/`)에 격리했다.

| 검증 | 결과 |
|---|---|
| 오프라인 하네스 | **32개 통과·실패 0·종료 코드 0** |
| 기준선 조회 | **53개 전부 기대값 일치** |
| 조건 29건 | **24건 충족·5건 조건부·0건 실패** |
| 스키마·함수·픽스처 | TypeDB CE 3.15.0에서 컴파일·적재 후 oid 49개 확인 |
| 독립 검토 | 결정적 결함 9건 보고 → 전부 반영 후 재검토 |

## 2. 적용된 모델

- 주체: Principal → Person / Organization(Company / Group). Account·계정 연결·인증은 Knowledge에서 제외.
- 업무 관계: Affiliation(Employment / AdvisoryEngagement). WorkforceUser는 유효 고용 관계를 가진 Person의 조회 모델.
- 그룹: kind는 DEPARTMENT(DEPT) / VIRTUAL(VR) 하나. 같은 트리에 두 종류를 섞지 않는다.
- 자원: Document / Folder / ApplicationResource. `resource-hierarchy`는 단일 부모 트리이며 권한을 자동 전파하지 않는다.
- 책임·정책: `resource-responsibility`(responsible → resource), `access-policy`(action READ, 선택 access-effect DENY), `policy-application`, `policy-assignment`.
- 식별·기간: 모든 키는 `oid`, 유효 기간은 `start-time`/`end-time`의 `[start, end)`. 출처 네 속성은 선택값이라 provenance 완전성은 검증 대상이다.

## 3. 실제 실행에서 확인한 제약과 대응

| 제약 | 대응 |
|---|---|
| 하위 타입 `@abstract` 불가(ANN9) | 해당 선언만 조정하고 논리 추상성은 검증 계층이 직접 인스턴스 0개로 확인 |
| `let $x = $obj.attr` 구문 불가 | `has attr $var` + `let` 값 변환으로 통일 |
| `is` 비교의 범주 불일치(REP28) | 동일 타입만 `is`, 다른 타입은 oid 값 비교 |
| 함수 다중 출력(REP2) | 출력 개수를 맞춰 호출 |
| `links (parent:/child:)` 모호(INF11) | 계층 조회를 객체 비교와 역할 지정 패턴으로 정리 |
| 순환 변형에서 재귀 도달 무한 전개 | 1~3단계 전개 구조로 교체해 종료 보장 |
| `redefine`가 신규 함수 생성 불가(FUN1) | 기존 함수 `undefine` 후 전체 `define` 교체 절차 추가(`apply-functions`) |
| 카드리티 위반이 커밋 시점 검출 | 커밋 없이 스키마 선언 단언과 키 중복 거부로 확인(PA13) |

## 4. 조건부로 남긴 5건

| 조건 | 사유 |
|---|---|
| PA18 | 기본 사실의 출처 속성이 미기재 상태다. provenance 완전성 실패를 빈 소속과 구분해 차단했지만 허용 결정을 내지 않는다 |
| PA20 | DENY 정책과 허용 후보 witness를 구분해 확인하고 검증기의 금지 우선 규칙으로 DENY 결합을 기록했다. 최종 인가 함수는 아니다 |
| RH04 | 비중첩 이동과 자원 oid 유지까지 확인했다. 계층 범위 구분은 이 스키마에서 입증 불가다 |
| RH05 | 자식 접근 자동 허용과 비공개 조상 노출 없음은 확인했다. 조상 표시 정책은 UI 영역 미결이다 |
| RH06 | 비활성 부모는 정상 루트로 취급하지 않고 위반으로 검출한다. 존재하지 않는 부모 연결은 스키마상 만들 수 없다 |

## 5. 남은 미결과 한계

- 최종 ALLOW/DENY·관리·감사 판정 기능은 구현하지 않았다. 금지 우선 결합은 검증기 규칙이다.
- 자연인 식별 원천·HR 매핑, Company/HR 그룹 대응, 다중 업무 관계 결합, oid 발급·유일성, 운영 최신성·철회, 자원 종류 조합·고아 처리·표시 정책은 미결이다.
- 계층 범위와 형제 순서는 이 스키마에서 모델링하지 않는다. 정렬은 oid 기준이다.
- 금지 대상은 Person+resource 단정이며 업무관계 단정 금지는 표현되지 않는다(스키마 확장 필요).
- 논리 추상성은 스키마가 아니라 검증 계층의 책임이다.
- 로컬 가상 검증 통과는 실원장 매핑·운영 인가·동시 철회·성능의 입증이 아니다.
- 기존 #117 실행물·승인 계획·보고서는 소급 수정하지 않았다. 통합 온톨로지 설계서와 구 구현계획 v1의 사용자 변경은 스테이징하지 않았다.

## 6. 산출물과 다음 승인

실행 폴더: `aiworks/draft/onto/typedb-validation/person-affiliation/`(스키마·함수·픽스처·쿼리·조건·실행기·테스트·README·정제 보고서). 문서: `aiworks/draft/onto/knowledge-*.md` 10개와 `docs/specs/knowledge/person-affiliation.md`. 단계 보고: `aiworks/working/2026_11/task_m100_117_stage{2,3}_v2.md`, `aiworks/working/2026_11/task_m100_117_stage4_v2.md`.

최종 승인· 통합· Issue 종료는 아직 하지 않았다. 최종 승인 요청과 함께 통합·Issue 종료 허용 범위를 확인받는다.
