# AM 이슈 03: 권한 변경 캐시 무효화 1차 안정화

## 1. 이슈 개요

- 대상 도메인: `now-am`
- 우선순위: P0
- 작업 유형: 캐시 일관성 P0 안정화 이슈
- 참조 문서: `aiworks/tech/now_am_authority_permission_gap_refactor_analysis.md`

역할, 역할 대상, 역할 권한, 퍼미션 대상, 리소스, 퍼미션 해시 변경 후 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 캐시가 남지 않도록 1차 무효화 정책을 적용한다.

## 2. 문제 배경

권한 변경 후 캐시가 유지되면 최대 TTL 동안 변경 전 권한이 적용될 수 있다. 본 이슈는 정밀 최적화가 아니라 정확성 확보를 위한 전체 또는 거친 단위 캐시 삭제로 범위를 제한한다.

## 3. 작업 범위

### 3.1 변경 도메인별 1차 무효화 대상

| 변경 도메인 | 1차 무효화 대상 |
| --- | --- |
| 역할 변경 | 전체 역할 관련 캐시 |
| 역할 대상 변경 | 전체 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 후보 |
| 역할 권한 변경 | 전체 `PERM_LIST_`, `MENU_LIST_` 후보 |
| 퍼미션 대상 변경 | 전체 `PERM_LIST_`, `MENU_LIST_` 후보 |
| 리소스 변경 | 전체 `MENU_LIST_` 후보 |
| 퍼미션 해시 변경 | 전체 `MENU_LIST_` 후보 |

### 3.2 구현 후보

- 권한 캐시 무효화 서비스 도입
- 권한 변경 이벤트 또는 서비스 변경 지점에서 무효화 호출
- 커밋 이후 무효화 시점 결정
- 캐시 삭제 실패 시 로깅 정책 검토

## 4. 제외 범위

- 사용자·역할·그룹 단위 정밀 무효화는 `am_issue_08.md`에서 다룬다.
- 리소스·퍼미션 해시·메뉴 기반 정밀 무효화는 `am_issue_09.md`에서 다룬다.

## 5. 확인 대상 소스

| 구분 | 경로 또는 대상 | 확인 내용 |
| --- | --- | --- |
| 캐시 조회 | `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java` | 캐시 키와 TTL |
| 역할 이벤트 | `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmRoleEventListener.java` | 변경 후 무효화 연결 지점 |
| 리소스 이벤트 | `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmResourceEventListener.java` | 메뉴 캐시 영향 |

## 6. 수용 기준

- 변경 도메인별 1차 무효화 대상이 정의되어야 한다.
- `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 파생 관계가 반영되어야 한다.
- 권한 변경 후 이전 캐시가 남지 않는 검증 시나리오가 포함되어야 한다.
- 정밀 최적화는 후속 이슈로 분리되어야 한다.

## 6.1 검증 시나리오

| 시나리오 | 기대 결과 |
| --- | --- |
| 사용자에게 새 역할 부여 후 역할 목록 조회 | 이전 캐시가 재사용되지 않는다. |
| 역할에 새 퍼미션 연결 후 퍼미션 조회 | 이전 퍼미션 캐시가 재사용되지 않는다. |
| 메뉴 권한 변경 후 메뉴 조회 | 이전 메뉴 캐시가 재사용되지 않는다. |

## 7. 의존 관계

- 선행: `am_issue_02.md` 관리 API 변경 권한 정책 확정 권장
- 후속: `am_issue_08.md`, `am_issue_09.md`에서 정밀 무효화 최적화

## 8. 리스크

- 전체 삭제는 운영 부하가 생길 수 있으나 P0 정확성 확보를 우선한다.
- 파생 캐시 삭제 순서를 잘못 잡으면 메뉴와 퍼미션이 불일치할 수 있다.
