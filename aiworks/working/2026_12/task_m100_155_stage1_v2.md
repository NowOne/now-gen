# #155 수정 Stage 1 — 개발자 변경 검증

- `m100` · `local/task155` · 수정 구현계획 v2의 Stage 1.
- 개발자 변경은 추가 편집하지 않았다. `DefaultAmModelInterService.java:65,91,117`의 세 조회 키와 `DefaultAmCacheInvalidationService.java:67,77,87`의 삭제 키 모두 같은 접두사와 사용자 식별자를 결합한다. 다른 사용자 키는 달라진다. 실제 공유 저장소의 삭제는 실행하지 않았다.
- `.\gradlew.bat --offline --console=plain --dry-run :now-am:now-am-inter-default:compileJava`: 종료 0, 생성 테스트·서버 구동 없음. `--dry-run` 제외 재실행: 종료 0, 대상 컴파일 실행. 로그: `.scratch/stage1_compilejava.log`.
- 운영 캐시 배선은 아직 변경하지 않았다. v1의 공유 캐시 실패 테스트는 이 단계의 범위 밖이며 보존한다.
