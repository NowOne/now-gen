# Stage 4 완료보고서 — 문서 정합화, 회귀, Graphify 갱신 (#173)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #173 (상위 #165, JPA-02), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task173` / `d8bb18920` (Stage 3 커밋 `cd4d4aa73` 이후)
- **단계:** Stage 4 / 5 (문서 정합화 + 회귀 + Graphify)
- **실행일:** 2026-12-04
- **상태:** 완료.

## 1. 문서 변경

`docs/manual/persistence-jpa-guide.md`에 `## 23. 모듈 의존 계약(공개 타입과 소비자 전제)` 절을 추가하고 `## 문서 이력`에 1.10 행을 기재했다.

추가한 항목:

1. 공개 타입 목록(Spring Data 8종, Jakarta Persistence 13종).
2. `compileOnlyApi` 스코프 — **소비자 컴파일 클래스패스에는 포함, 런타임에는 미포함.**
3. 소비자 전제(컴파일) — `now-cm-data-jpa` 하나만 선언해도 컴파일된다.
4. 소비자 전제(런타임) — 소비자와 실행 환경이 직접 제공해야 하며, 저장소 전 소비자가 이미 선언하고 있다. **Maven 소비자는 POM `compile` 스코프로 런타임에도 받는다**(Gradle 소비자와의 차이).
5. `implementation` 유지 의존과 `jakarta.validation-api`의 런타임 참조 이유.
6. 조정 범위 — 공개 타입을 노출하는 모듈이 늘면 같은 규칙 적용.
7. 검증 절차 — `scripts/consumer-compile-check` 최소 소비 프로젝트.
8. 한계 — 배포 전 계약 검증이며 외부 소비자 환경은 보증 대상이 아니다.

## 2. 회귀 검증

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-cm:now-cm-data-jpa:test` | 0 | **118건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 | 통과 |
| `:now-cm:now-cm-data-jpa:compileJava` | 0 | 통과 |
| `-p scripts/consumer-compile-check compileJava` | 0 | 통과(최소 소비 계약 유지) |

- 기준선 118건과 동일, **신규 실패 0**.

## 3. Graphify 갱신

- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` → **40,467 nodes / 95,956 edges / 2,193 communities**.
- 산출물은 Git 무시 로컬 `graphify-out/` 안에 있고, `git status`의 추적 변경은 매뉴얼 1건뿐이다.
- **HTML 산출물 0건.** Graphify 산출물은 커밋하지 않았다.
- **파일 예산:** 이 작업의 추적·커밋 대상 파일은 13개로 상한 25 이내다.

## 4. 변경 파일

- `docs/manual/persistence-jpa-guide.md` (§23 절 + 이력 1.10 행)

## 5. 위험·미해결 사항

- 매뉴얼 계약은 Hibernate/Spring Data 4.1.2와 Jakarta Persistence 3.2.0 기준이며, 다른 버전 소비자에 대한 검증은 포함하지 않는다.
- Gradle/Maven 소비자의 런타임 제공 차이가 남아 있으므로 §23 항목 4에 명시했다.

## 6. 다음 단계

**Stage 5 착수.** 최종 결과보고서를 작성하고 `aiworks/todos`를 갱신한 뒤 최종 승인을 요청한다.
