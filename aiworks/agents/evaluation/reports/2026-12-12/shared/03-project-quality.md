# Stage 03 · 공통 기반 프로젝트 품질

2026-12-12 (KST) · shared · COMPLETED · `local/devel@e26e1cea5cb3deafe58508c3d45ec4f566e34ecb`

[구조 조사](../01-project-discovery.md) · [아키텍처 평가](../02-architecture-foundation.md) · [now-cm의 같은 단계](../projects/now-cm/03-project-quality.md) · [회차 진행표](../README.md)

공통 기능의 변경이 소비자까지 전달되는 경로를 기준으로 평가했다. now-cm 32개 모듈의 B·F·G·K는 같은 커밋의 개별 보고서를 재사용하고, 공통 계약·기본 구현인 now-inter 6개는 아래에서 추가 평가했다. 관리 서버는 공통 계약의 소비 및 Bean 조립 표본이다. 시작 작업 트리에는 기존 회차 보고서 8개만 미추적이었다.

## 프로젝트별 결과

점수는 0–4이며 순서대로 B 코드 품질, F 문서 일치, G 유지보수성, K 변경 안전성이다. 각 행은 표시된 경로의 표본에 한정한다.

| Gradle 프로젝트 | B / F / G / K | 대표 계약·실제 동작 | 제한 또는 개선 |
|---|---|---|---|
| :now-inter:common | 3 / 3 / 3 / 3 | UserInfoInterService의 공개 HR 타입을 common/build.gradle이 api로 재노출한다. module-structure.md §1의 공개 시그니처 예시와 일치한다. | DTO 이름·타입 변경은 직렬화와 소비자 컴파일을 함께 검증한다. F-02-001 |
| :now-inter:common-impl | 3 / 3 / 3 / 3 | DefaultEventHistoryService는 요청 컨텍스트의 식별자와 이벤트 전후 상태를 ShareHistory DTO로 조립하여 ShareEventHistoryInterService에 위임한다. | 이벤트 생성 트랜잭션과 이력 저장 시점이 다를 수 있어 롤백·비동기 사례를 함께 검증한다. |
| :now-inter:web-common | N/A / 2 / 3 / 2 | build.gradle은 공통 데이터·inter 계약을 api로 노출한다. 추적되는 main 소스가 없는 의존성 조립 모듈이다. | 하위 AGENTS의 HTTP 인터페이스 안내만으로 실제 소스 위치를 찾기 어렵다. F-02-002 |
| :now-inter:web-common-impl | 3 / 3 / 3 / 3 | PersistHttpParamService는 SharePersistCacheInterService에 읽기·쓰기·제거를 위임한다. TTL 설정 단위는 초, 호출 단위는 밀리초다. | 세션·요청 그룹의 우선순위와 삭제 실패 시 이전 값 복구 여부를 함께 검증한다. |
| :now-inter:security-impl | 3 / 3 / 3 / 2 | AbstractSecurityConfig가 프로필·역할별 매처를 조립하고 관리 서버 SecurityConfig가 적용 범위를 지정한다. | 목록 테스트와 실제 요청의 최종 인가를 구분한다. 공통 보안 04에서 추적한다. |
| :now-inter:web-admin-impl | 3 / 2 / 3 / 2 | DefaultChangeCompanyRestHttpAction은 Corp 계약을 통해 회사와 스키마를 조회한 뒤 세션을 갱신한다. | now-inter/AGENTS.md의 STRUCTURE 표에 이 여섯 번째 모듈이 없다. 사용자 소속 판정과 요청 간 전환은 통합 근거가 필요하다. |

## 공통 위험과 변경 시나리오

- **계약 변경.** 회사-스키마 매핑을 바꾸면 `common/SchemaInterService` → `common-impl/DefaultSchemaInterService` → `web-admin-impl/DefaultChangeCompanyRestHttpAction` → 세션 → 다음 요청의 필터·resolver가 영향을 받는다. 회사가 없거나 매핑이 없는 경우, 정상 전환 및 연결 반납을 각각 확인한다. 공개 DTO를 구현 모듈로 이동하면 API 소비자도 영향을 받는다.
- **자체·상속 위험.** F-02-001·002는 계약 집계와 문서 범위에 관한 기존 발견이다. F-03-002는 now-cm-data의 일괄 교체 동작으로, 이를 사용한다는 증거 없이 여섯 inter 모듈의 결함으로 전가하지 않았다. 관리 서버의 기본 스키마 조회는 별도의 자원 수명 문제로 F-04-018을 04에서 재검토한다.
- **개선 순서.** P2로 now-inter/AGENTS.md의 구조 표와 실제 Gradle 모듈을 맞춘다. 구조 표의 각 링크가 현재 모듈이나 실제 클래스에 도달하는지 확인하면 완료다. 새 발견 번호는 발급하지 않았다.
- **대표 구현.** TTL 단위 변환·영속 캐시 위임은 `PersistHttpParamService`, 요청 식별자를 담는 이력 조립은 `DefaultEventHistoryService`를 출발점으로 삼는다. 전자는 소비 저장소의 삭제 계약, 후자는 실제 트랜잭션 등록 여부를 전제로 한다. 05에서 모듈 단위와 서버 조립 테스트를 구분한다.
