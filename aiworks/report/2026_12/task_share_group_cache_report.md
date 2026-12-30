# 그룹 변경 이력과 캐시 무효화 설명 정리

2026-12-13 · now-share · 평가 F-03-004 · 기준 `local/devel` @ `726ebe3ff`

## 원인과 변경

`ShareGroupEventListener.removeCache`는 DTO에서 그룹 유형과 회사 식별자를 읽어 키만 만들었다. 저장소에서 해당 키로 그룹 목록을 저장하거나 조회하는 코드는 없었다. Graphify 초기 질의가 30초 안에 끝나지 않아 소스 검색으로 키 사용처, 서비스의 이벤트 발행 경로, 관리자 서버의 빈 등록을 확인했다.

- `removeCache`, `toCacheId`와 `ShareConst.CacheKey.SHARE_GROUP_LIST_PREFIX`를 제거했다. 저장소 외부에서 이 공개 상수나 protected 메서드에 의존한다면 소스 수정이 필요하다.
- 등록·수정·삭제는 공통 리스너에서 분기하고 경로·사용 여부 변경은 그룹 리스너에서 분기한다. 기존 콜백과 커밋 후 별도 트랜잭션에서 비동기로 이력을 기록하는 방식은 유지했다.
- SRS의 NFR-106, 아키텍처, DBML 설명에 트리 변경과 이력 기록의 책임을 구분했다. DB 스키마와 다른 캐시는 변경하지 않았다.

## 검증

수정 전 새 테스트 7건 중 5건에서 불필요한 DTO 조회가 확인됐고 1건은 null 이벤트로 예외가 발생했다. 수정 후 7건 모두 통과했다. 다섯 유형 각각 원본 이벤트를 이력 서비스에 한 번 전달하는지, DTO 없는 삭제 이벤트가 전달되는지, 이벤트나 유형이 없거나 미지원 유형이면 무시하는지 확인했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test :now-share:now-share-cmm:spotlessCheck :now-share:now-share-service-default:spotlessCheck :now-share:now-share-persistence-jpa:test :now-share:now-share-inter-default:test :now-share:now-share-graphql-service-default:test :now-mvc-server:now-admin-mvc-server:test --tests '*RegisteredEventListener*Test' -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources --continue
```

- Gradle XML 기준 now-share 97건(JPA 37, 연계 24, 서비스 22, GraphQL 14)과 관리자 서버 13건이 통과했다. 총 110건에서 실패·오류·건너뜀은 없었다. 커밋 후 단일 실행, 롤백 시 이력 미저장, 비동기 실행을 확인했다. 변경 모듈 두 개의 Spotless 검사도 통과했다.
- 관리자 서버의 기존 A2UI 카탈로그 중복으로 `processResources`와 프런트엔드 `minifyJS`를 제외했다. 리소스 패키징은 검증 범위에서 제외했다.
- `scripts/test_docs_contracts.py` 8건 통과. `scripts/check-docs.py`에서 185개 문서 중 기존 `docs/manual/docs-as-code.md` 194행이 삭제된 `.github/workflows/docs.yml`을 참조하는 오류 1건을 확인했다. 변경 문서에서 오류는 없었다.
- Graphify 코드 그래프 갱신 완료. `refactor/share-group-cache`에서 작업했고 `local/devel` 병합은 별도 승인 대기 중이다.
