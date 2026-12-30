# 롤백 이력의 요청 식별자와 체크섬 재생성

2026-12-13 · now-share · Light · MEDIUM · F-04-019 · 기준 `local/devel` @ `e94252fce`

롤백을 요청한 세션과 요청 순번을 기록하고 바뀐 전후 값과 발생 시각을 사용해 체크섬을 계산한다. H2에서 원본과 새 이력의 요청 키 충돌을 재현한 뒤, 수정 후 같은 조건에서 저장과 재조회가 성공하는 것을 확인했다. 사용자의 진행 요청 범위에서 작업했으며 최종 통합은 대기 중이다. 공식 Issue 번호가 지정되지 않아 평가 발견 ID로 추적한다.

## 수정 범위와 검토

- `DefaultShareHistoryService.rollback`은 현재 요청의 `nextRequestSeq()`를 쓴다. 컨텍스트가 없거나 유효한 요청 ID가 없을 때는 반복되는 합성 요청 키 충돌을 피하도록 새 OID를 붙인다. 요청 정보가 비어 있어도 원본의 요청이나 세션을 상속하지 않는다.
- `ShareHistoryChecksum`으로 필드 순서, null 표기, UTF-8 SHA-256 계산을 공유한다. `AbstractShareEventHistoryInterService`의 기존 메서드와 일반 이벤트의 명시적 체크섬 처리도 유지한다.
- 원본 이력은 변경하지 않는다. 새 행에 원본 OID를 기록하며, 발행·반환 대상은 원본으로 유지한다. 저장 호출이 예외를 던지면 발행하지 않는다. [이벤트 이력 규칙](../../../docs/reference/event-history.md#롤백을-기록할-때)을 갱신했다.

## 검증

수정 전 단위 테스트에서 현재 요청 대신 원본 요청이 전달됐고, H2에서 `uk_share_history_request_seq` 제약 위반을 확인했다. 수정 후 실제 JPA 어댑터로 원본 3행과 롤백 3행을 커밋한 뒤 다시 읽었다. 같은 요청의 네 번째 순번과 컨텍스트 없는 두 행의 구분, 전후 값에 맞는 해시, 원본 불변을 확인했다. 기존 해시 형식은 한글 및 null 입력의 고정 기댓값과 비교했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test --rerun :now-share:now-share-inter-default:test --rerun :now-share:now-share-persistence-jpa:test --rerun --continue :now-share:now-share-graphql-service-default:test :now-share:now-share-cmm:spotlessCheck :now-share:now-share-service-default:spotlessCheck :now-share:now-share-inter-default:spotlessCheck
python -B scripts/test_docs_contracts.py
python -B scripts/check-docs.py
git diff --check
```

- 서비스 18건, 연계 10건, JPA 31건, GraphQL 서비스 14건으로 총 73건 통과. 실패·오류·건너뜀 각 0건. 수정 모듈 3개 Spotless 통과.
- 기존 로컬 `build/docs-tools`를 `PYTHONPATH`로 지정해 문서 계약 테스트 8건 통과, 문서 185개 및 링크 2,661개 검사 오류 0건.

## 남은 범위

운영 DB의 설치된 DDL, 과거 행 보정, 롤백 대상 정책, 동시 대상 버전 채번(F-04-020)은 이번 수정 범위에서 제외했다. 기존 트랜잭션과 이벤트 발행 시점을 유지했다. DB 스키마와 GraphQL 계약은 변경하지 않았다.
