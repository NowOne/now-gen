# #102 Stage 3 완료 보고서 — 콘텐츠-게시판 매핑 계층

> Issue: [#102](https://github.com/NowOne/now-msa/issues/102) · 마일스톤 `m100` · 브랜치 `local/task102` · 커밋 `cfe8f8465`
> 승인: 사전 일괄 승인(수행계획서 v1 §4)

## 1. 단계 목표와 결과

| 목표 | 결과 |
|---|---|
| `CmsContentBoardService` SPI 확장 | **완료** — `connect`/`unlink`/`setPrimary`/`reorder`/`listByBoard` (`compOid` 첫 인자) |
| `DefaultCmsContentBoardService` 규칙 구현 | **완료** — 회사 검증·게시판 활성 검증·**콘텐츠 row lock**·중복 이중 방어·해제 시 `DISABLED` 전환·대표 단일성·결정적 정렬 |
| 저장소 SPI·JPA·어댑터 | **완료** — 회사 조건 조회 4종, UNIQUE 예외 → `ALREADY_REGISTERED_VALUE` 변환 |
| 엔티티 제약 | **완료** — `uq_now_cms_cnt_board_comp_cnt_board` UNIQUE 1건 + index 2건 |
| 신규 테스트 2종 | **완료** — `DefaultCmsContentBoardServiceTest` 11건(동일 콘텐츠 동시 대표 지정 포함) · `CmsContentBoardConstraintTest` 2건 |

## 2. 변경 파일

`CmsContentBoardService.java` · `DefaultCmsContentBoardService.java` · `CmsContentBoardRepository.java` · `CmsContentBoardJPARepository.java` · `CmsContentBoardJPAdapterRepository.java` · `CmsContentBoardEntity.java` · `DefaultCmsContentBoardServiceTest.java` · `CmsContentBoardConstraintTest.java` · (Stage 2 보고서 문서)

## 3. 실행한 검증

| 명령 | 종료 코드 | 결과 |
|---|---|---|
| `service-default:test --tests DefaultCmsContentBoardServiceTest` | 0 | 11건 통과 |
| `persistence-jpa:test --tests CmsContentBoardConstraintTest` | 0 | 2건 통과 |
| 회귀 5모듈 | 0 | **243건 통과 / 실패 0 / 오류 0 / 스킵 0** (cmm 21 · persistence-jpa 31 · service-default 145 · graphql-controller 36 · inter-default 10) |
| `spotlessCheck` 3모듈 | 0 | 통과 (`spotlessApply` 미실행) |

- **회귀 기준선**: Stage 2 종료 시점 230건 → **243건**(신규 13건). 초과 실패 0건(AC20 충족). 오케스트레이터 독립 재실행 확인.

## 4. 확정된 계약 해석 — `connect` 중복 처리

| 기존 row 상태 | 처리 | 결과 |
|---|---|---|
| 없음 | 신규 생성 | `primaryYn` 적용(미지정 `'N'`) |
| 활성(`ENABLED`) | **중복으로 거부** | `ALREADY_REGISTERED_VALUE` (사전 검사·DB UNIQUE **동일 코드**) |
| 해제됨(`DISABLED`) | **기존 row 재활성화** | `ENABLED` 전환, `sort_order` 는 요청 값이 있으면 갱신·없으면 유지 |

- 근거: `now-cms/GLOSSARY.md` §5.7.5("중복 시 `ALREADY_REGISTERED_VALUE`" + "해제된 매핑도 조합을 점유하며 재연결은 기존 row 를 재활성화") 및 `aiworks/tech/cms_previous_design_decisions.md` #78 완료 코멘트.
- **설계 미결 0건 원칙에 따라 작업지시자가 위 해석을 명시 확정**했다(Stage 3 착수 중 escalate → 확정 회신).

## 5. 위험·미해결

1. H2 단일 스키마 기준 검증이다. 운영 DB 잠금 동일성·다중 스키마 동작은 미검증(#108 운영 검증 대상).
2. `connect` 의 `sortOrder` 는 connect 인자에 포함되지 않으므로 **명시 정렬은 생성 기본 `add(DTO)` 경로**에서 반영된다. 공개 GraphQL `reorder` operation 이 정렬 갱신 경로다.
3. 대표 게시판 단일성은 콘텐츠 row lock(`getForUpdate`)으로 직렬화되나, 잠금 동작의 운영 DB 동일성은 미검증이다.

## 6. 다음 단계

Stage 4 — 공개 계약(GraphQL SDL·서비스·컨트롤러) + WebUI gql 등록 + 컨트롤러 테스트 2종. 자동 승인 범위에 포함되어 **자동 진행**한다.
