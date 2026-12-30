# [#268](https://github.com/NowOne/now-msa/issues/268) 독립 검증 기록

2026-12-16 · Standard · MEDIUM · Windows · 구현에 참여하지 않은 검증자 `verify268`이 `local/devel`의 `0d5444882` 이후 작업 파일과 검증 증거를 읽기 전용으로 검토했다. 주관자가 실행한 Gradle 로그와 XML을 대조했다.

## 1회차 · FAIL

- 이진 키를 쓰는 두 Share 캐시에서 어댑터와 서비스가 문자열 oid를 참조했다.
- SQL과 파생 DBML에서 원본 타입이 유실되고 지정하지 않은 기본값을 생성했다.
- 두 캐시와 저장 타입의 회귀 사례 3건이 실패했다. 수정 전 근거는 `aiworks/quiality/2026-12-16/issue-268/keys-red.log`에 있다.

## 2회차 · 코드 재검증 PASS

두 캐시의 키 접근자, 원본 컬럼 타입과 기본값 보존, HR·Share 컴파일 결과, 전체 9개 도메인의 생성, JUnit 18건과 충돌 거부를 대조했다. 1회차 결함은 해소됐다. 이 판정은 생성기 변경에 대한 독립 검토다. 별도 품질 도구 오류와 워크플로 단계 상태는 [결과보고서](../../report/2026_12/task_268_report.md)에 기록했다.

## 검증 3회차 · FINAL

### 1. 대상과 독립성

- [GitHub #268](https://github.com/NowOne/now-msa/issues/268) · [계획](../../plans/2026_12/task_268_dbml_generator.md) · Standard MEDIUM · 사용자 요청에 따라 커밋 전 검증
- 기준과 검증 HEAD는 동일하다. `local/devel`의 후보 141개 파일을 고정했다. 2회차 이후 수정한 로컬 품질 검사 두 건과 전체 도메인 증거를 포함한다.
- 검증자 `/root/verify268`은 구현에 참여하지 않았다. 최종 증거 대조는 2026-12-16 01:37:51~01:39:27 KST에 진행했다. Windows 11, JDK 25.0.1, Gradle 9.1.0에서 생성된 결과다. 검증 전후 HEAD와 인덱스, 작업 파일이 일치했다.

### 2. 수락 조건과 설계 검토

| ID | 수락 조건 | 코드와 확인 근거 | 결과 |
|---|---|---|---|
| 1 | DBML 직접 해석 | now-misc/now-cm-gen의 파서와 모델, 9개 DBML 62개 테이블의 키·자료형·필수 여부와 제약 경고 | PASS |
| 2 | Gradle 미리보기와 생성 | previewProject, generateProject, previewSources, generateSources. HR 미리보기와 실제 경로 110개 일치 | PASS |
| 3 | 잘못된 입력·경로·충돌 방지 | 임시 폴더에서 기존 DTO와 신규 SQL을 함께 요청할 때 쓰기 전 차단. 일반 빌드의 실제 생성 태스크 0개 | PASS |
| 4 | JUnit 생성 제거 | 생성용 클래스와 태스크 삭제. Java 744개 격리 컴파일 및 회귀 테스트 18건 | PASS |
| 5 | 사용법과 스킬 | docs/manual/source-generation-workflow.md와 두 dbml-gen 사본, 문서 197개·링크 3,040개 확인 | PASS |

### 3. 검사와 회귀 비교

로컬 기준선과 최신 단계·최종 증거 위치는 `aiworks/quiality/2026-12-16/hyper-waterfall/01-14-47_all/`의 baseline.txt, stage.txt, final.txt가 가리키는 각 evidence.json이다. 생성기 로그는 `aiworks/quiality/2026-12-16/issue-268/`에 보존했다.

| 구분 | 명령 또는 검사 | 종료 코드 | 통과 | 실패 | 생략·누락 |
|---|---|---:|---:|---:|---:|
| 독립 재실행 | python -B -m unittest discover -s scripts/quality | 0 | 85 | 0 | 0 |
| 기준선 | qualityFull, 변경 전 동일 커밋의 로컬 복제본 | 0 | 1,086 | 0 | 0 |
| 단계 | qualityQuick, qualityGate, 도메인 경계 및 AM ArchUnit | 0 | 305 / 552 / 10 / 3 | 0 | 0 |
| 최종 | qualityFull 2회, 37개 모듈의 테스트 ID·소속·상태 대조 | 0 | 각 1,086 | 0 | 0 |
| 최종 | AM 계약·아키텍처와 대표 표본, 도메인 경계, 나머지 도메인 표본 | 0 | 14 / 10 / 52 | 0 | 0 |

### 4. 결함과 재검증

1회차의 이진 키와 타입 보존 결함은 2회차 수정 상태를 유지했다. 삭제된 CI 파일을 읽던 두 테스트는 로컬 명령 구성과 중단 시 날짜별 HOLD 요약·근거 보존을 검증한다. GitHub Actions와 YAML 변경은 없다.

### 5. 추가 테스트와 미검증 항목

검증자가 품질 도구 테스트를 직접 실행하고 주관자가 실행한 Gradle 결과와 변경 범위를 대조했다. 모듈별 JSON 160개, 최종 JUnit XML 159개 및 10개 도메인의 JaCoCo·PIT XML이 기록과 일치했다. 검증 당시 일부 격리 빌드 산출물이 남아 있지 않아 전체 컴파일은 기존 성공 로그를 근거로 확인했다. 운영 DB와 실제 화면은 범위에서 제외했다. 도메인별 대표 클래스의 PIT 변이 189개 중 제거 136개, 생존 15개, 미실행 35개, 시간 초과 3개다. 이 측정은 전체 코드의 테스트 완전성을 보장하지 않는다.

### 6. 회차 판정

- 검증 HEAD 0d54448827e8b8279306981d9aeec6ffb3e83021 · 트리 a0388bcead944063f160d39c923a9eb3f60650e2
- 판정 PASS

등록된 테스트의 누락과 신규 회귀를 발견하지 않았다. 주관자는 검증 후 추가하는 결과 기록만 대조하고 로컬 커밋한다. 구현이 달라지면 다시 검증한다.
