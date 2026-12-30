# now-hr 분석 결과 (2026-10-12)

이 폴더는 `now-msa/now-hr` 도메인 모듈(13개 모듈, 운영 소스 93개 Java 파일)에 대한 코드 품질 분석 결과를 담고 있다.

## 📑 문서 목록

| # | 문서 | 영역 | 건수 | High |
|---|---|---|---:|---:|
| 1 | [00-summary.md](00-summary.md) | 종합 요약 + 우선순위 매트릭스 | 48 | 12 |
| 2 | [01-code-smells.md](01-code-smells.md) | 코드 스멜 & 가독성 | 18 | 5 |
| 3 | [02-performance.md](02-performance.md) | 성능 & 효율성 | 10 | 2 |
| 4 | [03-spring-best-practices.md](03-spring-best-practices.md) | Modern Java & Spring | 9 | 2 |
| 5 | [04-exception-handling.md](04-exception-handling.md) | 예외 처리 & Null 안전성 | 11 | 4 |

> **합계**: 48 finding (🔴 High 12 / 🟡 Medium 24 / 🔵 Low 12)

---

## 🎯 즉시 처리 (P0)

1. **HR-BUG-01** — `HrUserJPAdapterRepository.updateToEntity` 411-424
   - `personalEmail` 중복 블록 + `dto.getUserEmail()` 오사용 버그
   - `personalEmailEnc/Hash`가 userEmail 값으로 덮어쓰여질 수 있는 명백한 도메인 결함

2. **HR-EX-01** — 4개 REST Controller의 `catch (Exception e) { processError(e); }` 무차별 패턴
   - 로그 누락, 타입 구분 없음, HTTP 200 + error body

3. **HR-EX-02 ~ 04** — `DefaultHrGroupUserService.remove` / `DefaultHrUserStatusService.resign` / `confirmAdmission`의 null NPE

4. **HR-CS-04** — `DefaultHrGroupUserService.invalidateRelation` 의미 반전 (`ENABLED`로 설정)

## 📌 단기 처리 (P1)

- `HrUserJPAdapterRepository` setter 보일러플레이트 165줄 → 30줄로 축소 (HR-CS-01, 02)
- `validateNoPeriodOverlap` N+1 → native query (HR-PF-01)
- 캐시 키 멀티테넌시 안전성 (HR-PF-02)
- `findUserCount` GROUP BY 인덱스 + native query (HR-PF-03)
- `hrDeptCacheListId`/`hrVugroupCacheListId` 중복 상수 → `HrCacheKeys` 추출 (HR-CS-03)

## 🔍 now-cm 분석과 비교

| | now-cm | now-hr |
|---|---:|---:|
| 운영 소스 Java 파일 수 | 372 | 93 |
| 총 finding | 90 | 48 |
| High | 21 (23%) | 12 (25%) |
| Medium | 40 (44%) | 24 (50%) |
| Low | 29 (32%) | 12 (25%) |
| finding 밀도 (per 파일) | 0.24 | **0.52** |

> now-hr는 now-cm 대비 finding 밀도가 2배 이상 높다. 원인: 1) `HrUserJPAdapterRepository`의 setter 보일러플레이트 + 4쌍(원본/마스킹/암호화/해시) 분기, 2) REST Controller의 catch 패턴 4건, 3) `DefaultHrUserStatusService`의 null 가드 누락 3건.

## 🔗 도메인 컨텍스트

`now-hr`은 업무 사용자와 사용자 집합을 관리하는 HR 도메인. 언어는 [now-hr 용어집](../../../docs/specs/now-hr/GLOSSARY.md)를 따른다.

핵심 어휘:
- `HrUser`: 업무 사용자
- `HrGroup`: 부서(DEPT) + 가상그룹(VG)
- `HrGroupUser`: 사용자-그룹 관계 (orgYn="Y"=대표부서, "N"=일반)
- `HrUserMeta` / `HrGroupMeta`: 현재 확장 속성 (planned dept, vg purpose 등)

## 📚 관련 문서

- [now-cm 분석](../now-cm/00-summary.md) - now-hr과 인접 모듈
- [now-share 분석](../now-share/README.md) - inter/event/history 공유 모듈
- [now-hr 용어집](../../../docs/specs/now-hr/GLOSSARY.md) - 도메인 언어 명세
- [AGENTS.md](../../../AGENTS.md) - 프로젝트 워크플로우

---

**분석 일자**: 2026-10-12
**분석 도구**: ast_grep_search / grep / read (line-by-line)
**분석자**: now-msa AI 분석 레인
