# #83 단계 2 구현 보고서

## 구현

- 실제 매핑 파일 `cfg.template.mappings.xml`에 콘텐츠-분류 template/pagejs 매핑을 추가하고 미리보기 토큰 pagejs 경로를 수정했다.
- 기존 CMS 메뉴 13종은 중복 추가하지 않았다. 접근 검사기 기본값에 맞춰 CMS 메뉴의 `client_oid`를 `client0001`로 정합화했다.
- CMS 화면 권한 `CMS:MANAGE:ANY`, 관리자 역할 연결, 권한 해시·목록을 개발용 H2 시드에 추가하고 기존 CMS 메뉴에 연결했다.
- `CmAccessChecker` 공통 계약과 버튼/API별 권한 정책은 변경하지 않았다.

## 검증 및 한계

- 정적 검사로 13종 URL ↔ template ↔ pagejs 대응 확인.
- `CmsMenuAccessTest`: 실제 AM JPA 엔티티에서 격리 H2 스키마 생성 → 실제 메뉴 시드 실행 → 기존 `DefaultAmAccessChecker` 호출. 관리자 허용·권한 없는 사용자 거부·빈 사용자 거부를 13개 URL 모두 확인했다.
- 조회 서비스만 mock으로 연결한 검사기 통합 테스트다. HTTP 보안 필터·운영 DB 반영·브라우저 URL 접근 전체를 입증하지 않는다.
- 커밋·push·이슈 종료는 수행하지 않았다.
