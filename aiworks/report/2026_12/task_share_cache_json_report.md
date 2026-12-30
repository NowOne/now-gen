# 공유 캐시 JSON 변환 실패와 재시도 검증

2026-12-14 · Light · LOW · `test/share-cache-json` · 기준 `local/devel` @ `93dddfb5a`

- 변경 전후 — 기존 로그 테스트에 더해 `ShareSolidCacheJsonContractTest`에 실제 JSON 변환을 사용하는 10건을 추가했다. 비정상 숫자 직렬화 시 오류 코드·원인 보존과 저장 차단, 손상된 JSON의 빈 결과와 삭제·덮어쓰기 방지, 같은 키의 정상 재시도, 빈 문자열·공백·JSON null의 타입별 처리를 확인했다. 저장 서비스만 테스트 대역으로 교체했다.
- 검증 — 신규 10건과 로그 테스트 6건, 전체 `now-share` 테스트 144건, 연계 모듈 Spotless와 `git diff --check`가 통과했다. 빌드 사본에 변환 실패 시 삭제와 문자열 공백 제거를 넣자 의도한 8건이 실패했다. 임시 사본은 정리했다. 운영 코드 변경이 없어 Graphify 갱신을 생략했다.
- 승인 상태 — 사용자의 테스트 강화 요청으로 착수했다. `local/devel` 통합 승인 대기 중이다.
