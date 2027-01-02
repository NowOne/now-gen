# 현재 코드 색인

[시작](../guide/README.md) · atlas.py가 생성함

모듈 112 · 직접 의존 선언 369 · Java 파일 1999 · 저장 테이블명 76 · 기능 78 · GraphQL 업무 루트 필드 104 · 화면 58

## 업무별 조회

| 모듈 | 기능·API | 저장 구조 |
|---|---|---|
| [components/authorization](now-am.md) | [am](am.md) | [매핑](db-am.md) |
| [components/approval](now-approval.md) | [approval](approval.md) | [매핑](db-approval.md) |
| [components/chat](now-chat.md) | [chat](chat.md) | [매핑](db-chat.md) |
| [components/content](now-cms.md) | [cms](cms.md) | [매핑](db-cms.md) |
| [components/company](now-corp.md) | [corp](corp.md) | [매핑](db-corp.md) |
| [components/client](now-ct.md) | [ct](ct.md) | [매핑](db-ct.md) |
| [components/file](now-flm.md) | [flm](flm.md) | [매핑](db-flm.md) |
| [components/organization](now-hr.md) | [hr](hr.md) | [매핑](db-hr.md) |
| [components/identity](now-login.md) | [login](login.md) | [매핑](db-login.md) |
| [components/notice](now-notice.md) | [notice](notice.md) | [매핑](db-notice.md) |
| [components/reference](now-share.md) | [share](share.md) | [매핑](db-share.md) |

## 나머지 구성

[화면](ui.md) · [프런트](client.md) · [HTTP](http.md) · [스키마](schema.md) · [platform](now-cm.md) · [adapters](now-inter.md) · [tools](now-misc.md) · [solutions/admin](now-mvc-server.md) · [solutions/chat · solutions/chat-host · solutions/minimal · solutions/sample](solutions.md) · [ui/components](ui-components.md)

## 설계 판단과 회귀 확인

모듈별 요구 링크에서 검증한 조건과 시험을 찾는다. 간접 소비자는 선언된 의존성을 거꾸로 추적한 영향 후보이다. 조건에 연결되지 않은 실행 경로와 배포 구성은 미확인이다.

- **폐기** · 구 도메인별 service-default·inter-default 분리 · 같은 업무의 구현 모듈을 application에 모아 직접 구현 의존과 중복 조립을 제거했다. 외부 호출은 api 계약을 사용한다. [REQ-003](../requirements/coverage.md#req-003) · [REQ-006](../requirements/coverage.md#req-006) · [REQ-016](../requirements/coverage.md#req-016)
