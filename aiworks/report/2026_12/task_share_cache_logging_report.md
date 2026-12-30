# 공유 캐시 미스 로그와 원본 키 노출 정리

2026-12-14 · Light · MEDIUM · `fix/share-cache-logging` · 기준 `local/devel` @ `5055a3b2d`

사용자의 요청에 따라 정상 미스를 서비스의 DEBUG 한 건으로 줄이고 캐시 자체 로그에서 원본 키와 키 해시를 제거했다. 수정 전 실패한 로그 테스트 7건이 수정 후 통과했다. 로컬 통합은 승인 대기 중이다.

## 동작과 영향

- 저장소에서 유효한 행을 찾지 못하면 `ShareSolidCacheJPAdapterRepository`는 로그 없이 null을 반환한다. 다른 키의 행을 받으면 고정된 ERROR 메시지를 남긴다.
- `DefaultShareSolidCacheInterService`는 조회 결과가 null이면 DEBUG를 남긴다. 조회·저장·삭제·직렬화·역직렬화 실패는 ERROR로 작업명과 예외 타입만 기록한다. 원인 메시지에 키나 값이 들어갈 수 있어 예외 객체를 로거에 넘기지 않는다.
- 읽기 실패 시 빈 결과를 유지하고, 저장 및 단건 삭제 예외는 전파하지 않는다. 직렬화 실패는 기존처럼 원인을 포함한 `JSON_SYNTAX_ERROR`로 호출자에게 전달한다. 호출자나 DB 드라이버 자체의 로그는 이번 변경 범위에 포함되지 않는다.
- [캐시 개발 문서](../../../docs/reference/now-share/cache.md)를 갱신했다. 연계 모듈은 로그 이벤트 확인용 Logback을 테스트 의존성에만 추가했다.

## 검증

`ShareSolidCacheLoggingTest` 6건에서 수정 전 로그 메시지에 합성 키가 남았고, `ShareSolidCacheJpaLoggingTest` 1건에서 정상 미스가 오류로 기록됐다. 수정 후 두 클래스가 모두 통과했다. 로그 레벨과 본문, 예외 객체 첨부 여부, 키 불일치 이벤트의 인자, 호출자의 반환값과 오류 전파를 확인했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-inter-default:test --tests "*ShareSolidCacheLoggingTest" --rerun :now-share:now-share-persistence-jpa:test --tests "*ShareSolidCacheJpaLoggingTest" --rerun --continue
.\gradlew.bat --offline --console=plain :now-share:now-share-inter-default:test --rerun :now-share:now-share-persistence-jpa:test --rerun :now-share:now-share-service-default:test --rerun :now-share:now-share-graphql-service-default:test --rerun :now-share:now-share-graphql-service-default-controller:test --rerun :now-share:now-share-inter-default:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck --continue
$env:PYTHONPATH='D:/nowworks/now-msa/build/docs-tools'
python -B scripts/check-docs.py
git diff --check
```

전체 `now-share` 테스트 134건 통과, 실패·오류·건너뜀 0건. 두 모듈의 Spotless와 공백 검사가 통과했다. 문서 188개와 링크 2,825개 검사에서 오류가 없었다. 작업 트리의 코드 그래프도 갱신했다. 실제 운영 서버와 외부 로그 수집기는 사용하지 않았다.
