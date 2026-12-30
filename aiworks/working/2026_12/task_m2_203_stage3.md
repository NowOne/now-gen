# #203 Stage 3 — 격리 H2 저장·트리 이동·롤백

- [NowOne/now-msa #203](https://github.com/NowOne/now-msa/issues/203) · `m2` (V1.0.0) · `local/task203` · 수행계획 v1 Batch Stage 3

## 변경과 검증 범위

- Share 서비스 테스트에만 실제 JPA 어댑터, JPA starter, ModelMapper, H2를 연결했다. 기존 버전과 생산 의존성은 바꾸지 않았다.
- `ShareGroupTreeIntegrationTest`는 매 테스트에 고유한 인메모리 H2를 만들고, 실제 Share JPA 어댑터와 Spring 트랜잭션 프록시를 사용한다. 애플리케이션 설정과 운영·공유 DB는 사용하지 않는다.
- 별도 거래에서 조회해 일반 편집 후 기존 트리 구조, 유효한 이동 후 대상·두 단계 자손의 경로와 깊이 및 형제 순서를 확인했다. 롤백 검증은 이벤트 발행기에서 고의로 예외를 던지기 전에 같은 거래에서 실제 변경을 보고, 동일 예외의 전파와 별도 거래에서 대상·자손·밀려났던 형제의 원래 값 복원을 확인했다.

## 검증 증거

다음 명령의 `--dry-run`은 종료 0. 생성 테스트·서버 구동·배포 태스크가 없었다.

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-service:test --tests com.nowone.cm.service.abst.AbstractTreeServiceTest :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupServiceTest --tests com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest :now-share:now-share-service-default:test --tests com.nowone.share.service.impl.DefaultShareGroupServiceTest --tests com.nowone.share.service.impl.ShareGroupTreeIntegrationTest :now-cm:now-cm-service:spotlessCheck :now-hr:now-hr-service-default:spotlessCheck :now-share:now-share-service-default:spotlessCheck
```

실제 실행은 종료 0 (`BUILD SUCCESSFUL`, 60개 태스크 중 8개 실행). 각 모듈의 `build/test-results/test/TEST-*.xml` 기준:

| 선택 클래스 | 통과 | 실패/오류/건너뜀 |
| --- | ---: | --- |
| `AbstractTreeServiceTest` | 7 | 0/0/0 |
| `DefaultHrGroupServiceTest` | 13 | 0/0/0 |
| `DefaultHrGroupLifecyclePolicyTest` | 8 | 0/0/0 |
| `DefaultShareGroupServiceTest` | 7 | 0/0/0 |
| `ShareGroupTreeIntegrationTest` | 3 | 0/0/0 |

공통·HR 테스트와 Spotless는 입력 변경이 없어 기존 검증 결과를 재사용했다(`UP-TO-DATE`). Share 단위 및 H2 통합 테스트 10개와 Share Spotless는 최종 상태에서 실행했다.

- Graphify: `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` 종료 0, 42,228 노드, HTML 없음. 일부 Gradle/SQL 추출 경고가 있었으며 그래프 산출물은 커밋하지 않는다.
- 한계: 하위 경로 갱신은 H2용 테스트 SQL을 사용했다. 운영 DB 방언·잠금 경합, HR 실DB, 전체 권한 배선은 미검증이다.
